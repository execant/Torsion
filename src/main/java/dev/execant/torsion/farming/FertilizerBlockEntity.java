/*
 * Fertilizer: spends water and bone meal or compost to give the blocks
 * round it extra random ticks, so that plants grow faster. Efficiency
 * on it picks 3 more blocks a tick a level, Fortune gives each a tick
 * more a level, Power reaches a block further a level, Aqua Affinity
 * spends 1 mB less water every second level and Unbreaking makes
 * its items last longer.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import java.util.Set;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.RedStoneWireBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FertilizerBlockEntity extends DriveBlockEntity
        implements Ranged, MachineContainer, MenuProvider, FluidPort {
    public static final int SIZE = 18;
    public static final int CAPACITY = 6000;
    static final long MIN_POWER = 1024;
    static final int MAX_RANGE = 32;
    private static final double MAX_TORQUE = 1 << 30;
    /* Past this speed each block it picks gets a tick more for every doubling */
    static final double FAST = 1048576;
    /* Water each spend takes; one spend in SPEND_CHANCE plant ticks, and one item in ITEM_CHANCE spends */
    static final int WATER_PER_SPEND = 5;
    static final int SPEND_CHANCE = 20;
    static final int ITEM_CHANCE = 4;
    static final int EFFICIENCY_PICKS = 3;

    public static final int DATA = 2;
    public static final int WATER = 0;
    public static final int RANGE = 1;

    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.EFFICIENCY,
            Enchantments.AQUA_AFFINITY, Enchantments.FORTUNE, Enchantments.UNBREAKING, Enchantments.POWER));
    private int water;
    private int range;
    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == WATER ? water : range;
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public FertilizerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FERTILIZER.get(), pos, state);
    }

    public static boolean feeds(ItemStack stack) {
        return stack.is(Items.BONE_MEAL) || stack.is(TorsionItems.COMPOST.get());
    }

    public int water() {
        return water;
    }

    /** Sets the water held, as if piped in. */
    public void water(int mb) {
        water = Math.clamp(mb, 0, CAPACITY);
        setChanged();
    }

    @Override
    public int range() {
        return range;
    }

    public boolean fertilized() {
        return water > 0 && items.stream().anyMatch(FertilizerBlockEntity::feeds);
    }

    /* Two blocks of reach for each doubling of torque */
    static int range(Drive in) {
        return in.torque() < 1 ? 0 : Math.min(2 * Mth.log2((int) Math.min(in.torque(), MAX_TORQUE)), MAX_RANGE);
    }

    static int picks(Drive in) {
        return in.power() < MIN_POWER ? 0 : 4 * Mth.log2((int) Math.min(in.omega(), MAX_TORQUE));
    }

    static int ticks(Drive in) {
        return in.omega() < FAST ? 1 : 1 + Mth.log2((int) (in.omega() / FAST));
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        range = in.torque() < 1 ? 0 : Math.min(range(in) + enchantments.level(Enchantments.POWER), MAX_RANGE);
        int n = picks(in);
        if (n > 0) {
            n += EFFICIENCY_PICKS * enchantments.level(Enchantments.EFFICIENCY);
        }
        int ticks = ticks(in) + enchantments.level(Enchantments.FORTUNE);
        RandomSource r = level.getRandom();
        for (int i = 0; i < n && range > 0 && fertilized(); i++) {
            pick(level, r, ticks);
        }
    }

    /*
     * A random block in a ball of its range, no higher than a block over its own top: everything there but
     * redstone gets random ticks, and when that is a plant some water and now and then an item are spent
     */
    private void pick(ServerLevel level, RandomSource r, int ticks) {
        int dx = r.nextInt(2 * range + 1) - range;
        int dy = r.nextInt(range + 2) - range;
        int dz = r.nextInt(2 * range + 1) - range;
        if (dx * dx + dy * dy + dz * dz > range * range) {
            return;
        }
        BlockPos p = worldPosition.offset(dx, dy, dz);
        BlockState s = level.getBlockState(p);
        if (s.isAir() || s.getBlock() instanceof RedStoneWireBlock || s.getBlock() instanceof RepeaterBlock
                || s.getBlock() instanceof ComparatorBlock) {
            return;
        }
        for (int i = 0; i < ticks; i++) {
            s.randomTick(level, p, r);
            s = level.getBlockState(p);
            if (s.isAir()) {
                break;
            }
        }
        boolean plant = plant(level.getBlockState(p));
        if (plant || s.is(Blocks.GRASS_BLOCK)) {
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, 1,
                    0.3, 0.2, 0.3, 0);
        }
        if (plant && r.nextInt(SPEND_CHANCE) == 0) {
            spend(r);
        }
    }

    static boolean plant(BlockState s) {
        return s.is(BlockTags.CROPS) || s.is(BlockItemTags.SAPLINGS.block()) || s.getBlock() instanceof StemBlock
                || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.MYCELIUM) || s.is(Blocks.VINE)
                || s.is(Blocks.NETHER_WART) || s.is(Blocks.COCOA) || s.is(Blocks.SWEET_BERRY_BUSH)
                || s.is(TorsionBlocks.CANOLA.get());
    }

    private void spend(RandomSource r) {
        int drink = Math.max(1, WATER_PER_SPEND - enchantments.level(Enchantments.AQUA_AFFINITY) / 2);
        water = Math.max(0, water - drink);
        if (r.nextInt(ITEM_CHANCE + enchantments.level(Enchantments.UNBREAKING)) == 0) {
            for (ItemStack stack : items) {
                if (feeds(stack)) {
                    stack.shrink(1);
                    break;
                }
            }
        }
        setChanged();
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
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
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == Direction.DOWN ? null : tank;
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
        return feeds(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return feeds(stack);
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
        return new FertilizerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("water", water);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
