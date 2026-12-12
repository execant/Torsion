/*
 * Obsidian maker: quenches lava in water into obsidian, or cobblestone when
 * the mix runs too hot or too cold
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ObsidianMakerBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort, Heated {
    static final int MIN_SPEED = 2048;
    static final long MIN_POWER = 32768;
    static final Duration DURATION = new Duration(800, 60);
    public static final int CAPACITY = 320_000;
    /** It melts down past this. */
    public static final int MAX_TEMPERATURE = 1000;
    /* Water keeps it at or below this */
    private static final int COOLED = 600;
    /* Obsidian for certain between the inner pair, by chance out to the outer pair */
    private static final int COLDEST = 500;
    private static final int COOL = 550;
    private static final int WARM = 750;
    private static final int HOTTEST = 900;
    private static final int UPDATE_TICKS = 20;

    public static final int SLOTS = 9;
    private static final int[] ALL = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    /* Menu data; tanks in tens of mB to fit */
    public static final int LAVA = 0;
    public static final int WATER = 1;
    public static final int TEMPERATURE = 2;
    static final int DATA = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int lava;
    private int water;
    private int temperature;
    private int ticks;
    private int age;

    private final IntTank lavaTank = new IntTank(() -> Fluids.LAVA, () -> CAPACITY, () -> lava, n -> lava = n,
            this::setChanged);
    private final IntTank waterTank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water,
            n -> water = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case LAVA -> lava / 10;
                case WATER -> water / 10;
                case TEMPERATURE -> temperature;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public ObsidianMakerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.OBSIDIAN_MAKER.get(), pos, state);
    }

    /** Chance a quench at {@code t} °C sets into obsidian rather than cobblestone. */
    static double obsidianChance(int t) {
        if (t >= COOL && t <= WARM) {
            return 1;
        }
        if (t > WARM) {
            return t > HOTTEST ? 0 : 1 - (double) (t - WARM) / (HOTTEST - WARM);
        }
        return t < COLDEST ? 0 : 1 - (double) (COOL - t) / (COOL - COLDEST);
    }

    @Override
    public int temperature() {
        return temperature;
    }

    @Override
    public void addTemperature(int degrees) {
        temperature += degrees;
        setChanged();
    }

    public int lava() {
        return lava;
    }

    public int water() {
        return water;
    }

    /* Lava and water come in at the sides */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return null;
    }

    @Override
    public List<IntTank> tanks(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? List.of(lavaTank, waterTank) : List.of();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (++age % UPDATE_TICKS == 0) {
            updateTemperature(level);
            if (isRemoved()) {
                return;
            }
        }
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER || water <= 0 || lava <= 0) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            quench(level, level.getRandom());
        }
    }

    /* Toward the surroundings by a degree; lava heats it by three, up to 600 while it has water */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        if (temperature > ambient) {
            temperature--;
        } else if (temperature < ambient) {
            temperature++;
        }
        int max = MAX_TEMPERATURE;
        if (water > 0) {
            max = COOLED;
            if (lava <= 0) {
                temperature = Math.max(temperature - 2, ambient);
            }
        }
        if (lava > 0) {
            temperature = Math.min(temperature + 3, max);
        }
        if (temperature >= MAX_TEMPERATURE) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 3, 1);
            level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
            return;
        }
        setChanged();
    }

    /* Obsidian takes a bucket of lava and two and a half of water; cobblestone only a bucket of water */
    private void quench(ServerLevel level, RandomSource r) {
        boolean obsidian = r.nextDouble() < obsidianChance(temperature);
        ItemStack made = new ItemStack(obsidian ? Items.OBSIDIAN : Items.COBBLESTONE);
        if (lava < (obsidian ? 1000 : 50) || water < 1000 || !insert(made)) {
            return;
        }
        if (obsidian) {
            lava -= 1000;
        }
        water -= obsidian ? 2500 : 1000;
        water = Math.max(0, water);
        level.playSound(null, worldPosition, SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS,
                0.5F + 0.5F * r.nextFloat(), 0.7F + 0.3F * r.nextFloat());
        setChanged();
    }

    private boolean insert(ItemStack stack) {
        for (int i = 0; i < SLOTS; i++) {
            ItemStack held = items.get(i);
            if (held.isEmpty()) {
                items.set(i, stack);
                return true;
            }
            if (ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < held.getMaxStackSize()) {
                held.grow(1);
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
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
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
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ObsidianMakerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("lava", lava);
        out.putInt("water", water);
        out.putInt("temperature", temperature);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        lava = Math.clamp(in.getIntOr("lava", 0), 0, CAPACITY);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        temperature = in.getIntOr("temperature", 0);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }
}
