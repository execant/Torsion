/*
 * Area igniter: burns fuel to heat itself, and its heat thaws, boils and
 * sets alight the land round it, and anything living in it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class AreaIgniterBlockEntity extends DriveBlockEntity implements Ranged, MachineContainer, MenuProvider {
    public static final int SIZE = 18;
    static final long MIN_POWER = 32768;
    static final double MIN_SPEED = 1024;
    public static final int MAX_TEMPERATURE = 2500;
    /* Heat drifts to the air round it, and fuel is fed, once every PERIOD ticks */
    static final int PERIOD = 40;
    /* What thaws, boils away and catches fire, in degrees Celsius */
    static final int THAW = 0;
    static final int BOIL = 100;
    static final int KINDLE = 300;
    /* Living things in reach catch fire from this, the burning point of fat */
    static final int SCORCH = 280;

    public static final int DATA = 1;

    /* The hottest fuel it holds all the parts of is the one it burns */
    private enum Fuel {
        WOOD(400, List.of(s -> s.is(ItemTags.PLANKS) || s.is(ItemTags.LOGS))),
        COAL(600, List.of(s -> s.is(ItemTags.COALS))),
        BLAZE(800, List.of(s -> s.is(Items.BLAZE_POWDER))),
        LAVA(1200, List.of(s -> s.is(Items.LAVA_BUCKET))),
        THERMITE(2500, List.of(s -> s.is(TorsionItems.ALUMINUM_POWDER.get()), s -> s.is(Items.IRON_INGOT)));

        final int celsius;
        final List<Predicate<ItemStack>> parts;

        Fuel(int celsius, List<Predicate<ItemStack>> parts) {
            this.celsius = celsius;
            this.parts = parts;
        }
    }

    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int temperature;
    private int age;
    private @Nullable Fuel fuel;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return temperature;
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public AreaIgniterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AREA_IGNITER.get(), pos, state);
    }

    public int temperature() {
        return temperature;
    }

    public static boolean burns(ItemStack stack) {
        for (Fuel f : Fuel.values()) {
            if (f.parts.stream().anyMatch(p -> p.test(stack))) {
                return true;
            }
        }
        return false;
    }

    /* 16 blocks, and more as it heats, in steps of 8 */
    static int range(int celsius) {
        return 16 + (int) Math.ceil(Math.sqrt(2.0 * Math.max(celsius, 0)) / 8) * 8;
    }

    public int signal() {
        return fuel() == null ? 15 : 0;
    }

    private @Nullable Fuel fuel() {
        Fuel[] all = Fuel.values();
        for (int i = all.length - 1; i >= 0; i--) {
            if (all[i].parts.stream().allMatch(p -> slot(p) >= 0)) {
                return all[i];
            }
        }
        return null;
    }

    private int slot(Predicate<ItemStack> part) {
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty() && part.test(items.get(i))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER || in.omega() < MIN_SPEED) {
            return;
        }
        if (++age >= PERIOD) {
            age = 0;
            drift(level);
            fuel = fuel();
            if (fuel != null && temperature < fuel.celsius) {
                burn(level, fuel);
            }
        }
        if (fuel == null) {
            return;
        }
        RandomSource r = level.getRandom();
        int range = range(temperature);
        for (int i = 1 + temperature / 50; i > 0; i--) {
            heat(level, worldPosition.offset(r.nextInt(2 * range + 1) - range, r.nextInt(range + 1) - range / 2,
                    r.nextInt(2 * range + 1) - range));
        }
        if (temperature >= SCORCH) {
            AABB box = new AABB(worldPosition).inflate(range, range / 2.0, range);
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
                e.igniteForSeconds(1);
            }
        }
    }

    /* Toward the air round it: down by the log of the difference, up by a 24th of it */
    private void drift(ServerLevel level) {
        int air = Ambient.celsius(level, worldPosition);
        if (temperature > air) {
            temperature -= (int) Math.log(temperature - air);
        } else if (temperature < air) {
            temperature += (air - temperature) / 24;
        }
        temperature = Math.min(temperature, MAX_TEMPERATURE);
        setChanged();
    }

    /* One of each part, a quarter of the way to the fuel's heat; a lava bucket's bucket is kept */
    private void burn(ServerLevel level, Fuel f) {
        for (Predicate<ItemStack> part : f.parts) {
            int i = slot(part);
            ItemStack used = items.get(i);
            ItemStack left = used.is(Items.LAVA_BUCKET) ? new ItemStack(Items.BUCKET) : ItemStack.EMPTY;
            used.shrink(1);
            if (!left.isEmpty()) {
                if (used.isEmpty()) {
                    items.set(i, left);
                } else {
                    Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
                            worldPosition.getZ() + 0.5, left);
                }
            }
        }
        temperature += (f.celsius - temperature) / 4;
        setChanged();
    }

    private void heat(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (temperature > THAW && (s.is(Blocks.ICE) || s.is(Blocks.FROSTED_ICE))) {
            level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
        } else if (temperature > THAW && (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW))) {
            level.removeBlock(p, false);
        } else if (temperature > BOIL && s.is(Blocks.WATER)) {
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
            level.levelEvent(LevelEvent.LAVA_FIZZ, p, 0);
        } else if (temperature >= KINDLE && s.isAir() && kindling(level, p)) {
            BlockState fire = BaseFireBlock.getState(level, p);
            if (fire.canSurvive(level, p)) {
                level.setBlock(p, fire, Block.UPDATE_ALL);
            }
        }
    }

    private static boolean kindling(ServerLevel level, BlockPos p) {
        for (Direction d : Direction.values()) {
            BlockPos n = p.relative(d);
            if (level.getBlockState(n).isFlammable(level, n, d.getOpposite())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Floor floor() {
        return new Floor(0, (int) MIN_SPEED, MIN_POWER);
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return burns(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AreaIgniterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("temperature", temperature);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        temperature = Math.clamp(in.getIntOr("temperature", 0), -273, MAX_TEMPERATURE);
    }

    @Override
    public int range() {
        return range(temperature);
    }

    @Override
    public int maxRange() {
        return range(temperature);
    }
}
