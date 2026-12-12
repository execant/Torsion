/*
 * Extractor: breaks ore down in four stages, dust, slurry, solution and
 * flakes, each of which may double what it is given
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ExtractorBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider,
        FluidPort, Upgradeable {
    public static final int STAGES = 4;
    /* What each stage needs to run */
    static final int[] MIN_TORQUE = {512, 1, 1, 256};
    static final int[] MIN_SPEED = {1, 2048, 8192, 1};
    static final long[] MIN_POWER = {65536, 16384, 32768, 65536};
    static final Duration[] DURATIONS = {new Duration(900, 60), new Duration(400, 20), new Duration(600, 30),
            new Duration(1200, 80)};
    public static final int CAPACITY = 16_000;
    /* Water the slurry and solution stages each use */
    private static final int WATER_PER_OPERATION = 125;

    /** Slots 0 to 3 feed the stages, 4 to 7 take what they make, 8 the bonus flakes. */
    public static final int OUTPUTS = STAGES;
    public static final int BONUS = 2 * STAGES;
    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    /* Menu data: the progress and length of each stage, then the water */
    public static final int WATER = 2 * STAGES;
    static final int DATA = WATER + 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final int[] ticks = new int[STAGES];
    private int water;
    /* A bedrock drill bit fitted: the drill stage always doubles */
    private boolean bedrock;

    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < STAGES) {
                return ticks[i];
            }
            return i < WATER ? DURATIONS[i - STAGES].ticks(input().omega()) : water;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    private static final Supplier<Item> BEDROCK_DRILL_BIT = () -> TorsionItems.named("bedrock_drill_bit");

    public ExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.EXTRACTOR.get(), pos, state);
    }

    public int water() {
        return water;
    }

    /** The ore {@code stack} belongs to at {@code stage}, or null if that stage cannot take it. */
    public static @Nullable ExtractorOre ore(ItemStack stack, int stage) {
        for (ExtractorOre ore : ExtractorOre.values()) {
            boolean fits = stage == 0 ? stack.is(ore.oreTag())
                    : stack.is(TorsionItems.extract(ore, ExtractorOre.Stage.values()[stage - 1]));
            if (fits) {
                return ore;
            }
        }
        return null;
    }

    /* Water from any side */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return tank;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        passOn(in.omega());
        boolean changed = false;
        for (int i = 0; i < STAGES; i++) {
            int n = DURATIONS[i].operations(in.omega());
            for (int k = 0; k < n; k++) {
                if (!canProcess(i, in)) {
                    ticks[i] = 0;
                    break;
                }
                if (++ticks[i] >= DURATIONS[i].ticks(in.omega())) {
                    ticks[i] = 0;
                    process(i, level.getRandom());
                    changed = true;
                }
            }
        }
        if (changed) {
            setChanged();
        }
    }

    /* What one stage has made moves on to the next, as many a tick as it works through */
    private void passOn(int omega) {
        for (int i = 1; i < STAGES; i++) {
            ItemStack made = items.get(OUTPUTS + i - 1);
            ItemStack next = items.get(i);
            if (made.isEmpty()) {
                continue;
            }
            if (next.isEmpty()) {
                items.set(i, made);
                items.set(OUTPUTS + i - 1, ItemStack.EMPTY);
            } else if (ItemStack.isSameItemSameComponents(next, made)) {
                int n = Math.min(Math.min(made.getCount(), next.getMaxStackSize() - next.getCount()),
                        DURATIONS[i].operations(omega));
                next.grow(n);
                made.shrink(n);
            }
        }
    }

    private boolean canProcess(int i, Drive in) {
        if (in.torque() < MIN_TORQUE[i] || in.omega() < MIN_SPEED[i] || in.power() < MIN_POWER[i]) {
            return false;
        }
        if ((i == 1 || i == 2) && water <= 0) {
            return false;
        }
        ItemStack bonus = items.get(BONUS);
        if (!bonus.isEmpty() && bonus.getCount() + 1 > bonus.getMaxStackSize()) {
            return false;
        }
        ExtractorOre ore = ore(items.get(i), i);
        if (ore == null) {
            return false;
        }
        Item bonusItem = TorsionItems.bonusFlakes(ore);
        if (i == STAGES - 1 && !bonus.isEmpty() && bonusItem != null && !bonus.is(bonusItem)) {
            return false;
        }
        ItemStack out = items.get(OUTPUTS + i);
        return out.isEmpty() || out.is(TorsionItems.extract(ore, ExtractorOre.Stage.values()[i]))
                && out.getCount() + 2 <= out.getMaxStackSize();
    }

    private void process(int i, RandomSource r) {
        ItemStack in = items.get(i);
        ExtractorOre ore = ore(in, i);
        int n = i == 0 && bedrock || r.nextDouble() < ore.doubling ? 2 : 1;
        ItemStack out = items.get(OUTPUTS + i);
        if (out.isEmpty()) {
            items.set(OUTPUTS + i, new ItemStack(TorsionItems.extract(ore, ExtractorOre.Stage.values()[i]), n));
        } else {
            out.grow(n);
        }
        if (i == STAGES - 1) {
            Item bonus = TorsionItems.bonusFlakes(ore);
            if (bonus != null && r.nextDouble() < ore.bonusChance) {
                ItemStack held = items.get(BONUS);
                if (held.isEmpty()) {
                    items.set(BONUS, new ItemStack(bonus));
                } else {
                    held.grow(1);
                }
            }
        }
        if (i == 1 || i == 2) {
            water = Math.max(0, water - WATER_PER_OPERATION);
        }
        in.shrink(1);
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
        return SLOTS;
    }

    /* Ore goes in at the first stage; the rest moves along inside */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 && ore(stack, 0) != null;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUTS + STAGES - 1 || slot == BONUS;
    }

    public boolean bedrock() {
        return bedrock;
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (bedrock || !upgrade.is(BEDROCK_DRILL_BIT.get())) {
            return false;
        }
        bedrock = true;
        setChanged();
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
        if (bedrock) {
            Upgradeable.drop(level, pos, BEDROCK_DRILL_BIT.get());
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ExtractorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putIntArray("ticks", ticks);
        out.putInt("water", water);
        out.putBoolean("bedrock", bedrock);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        int[] saved = in.getIntArray("ticks").orElse(new int[STAGES]);
        System.arraycopy(saved, 0, ticks, 0, Math.min(saved.length, STAGES));
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        bedrock = in.getBooleanOr("bedrock", false);
    }
}
