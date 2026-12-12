/*
 * Continuously variable transmission: drive belts set the widest ratio,
 * lubricant and a last belt let it turn
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class CvtBlockEntity extends DriveBlockEntity implements MenuProvider, FluidPort {
    /** 31 belts that widen the ratio, then the one it needs to turn at all. */
    public static final int BELTS = 32;
    public static final int CAPACITY = 20000;
    /** Ratios the redstone states step through: positive for speed, negative for torque. */
    public static final int[] STATES = {1, 2, 4, 8, 16, 32, -1, -2, -4, -8, -16, -32};

    public enum Mode { MANUAL, REDSTONE, AUTO }

    /* Menu data, each value one short but the target torque, which takes two */
    static final int RATIO = 0;
    static final int MODE = 1;
    static final int MAX = 2;
    static final int OFF_STATE = 3;
    static final int ON_STATE = 4;
    static final int LUBRICANT = 5;
    static final int TARGET = 6;
    static final int DATA = 8;

    private final SimpleContainer belts = new SimpleContainer(BELTS) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.is(TorsionItems.DRIVE_BELT.get());
        }

        @Override
        public void setChanged() {
            super.setChanged();
            CvtBlockEntity.this.setChanged();
        }
    };
    private int lubricant;
    private final IntTank lubricantTank = new IntTank(TorsionFluids.LUBRICANT.source(), () -> CAPACITY, () -> lubricant,
            n -> lubricant = n, this::setChanged);
    private int ratio = 1;
    private Mode mode = Mode.MANUAL;
    private final int[] states = {0, 0};
    private int target = 1;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case RATIO -> ratio();
                case MODE -> mode.ordinal();
                case MAX -> maxRatio();
                case OFF_STATE -> states[0];
                case ON_STATE -> states[1];
                case LUBRICANT -> lubricant;
                case TARGET -> target & 0xFFFF;
                case TARGET + 1 -> target >>> 16;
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

    public CvtBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CVT.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(CvtBlock.FACING);
    }

    public SimpleContainer belts() {
        return belts;
    }

    public Mode mode() {
        return mode;
    }

    public int lubricant() {
        return lubricant;
    }

    /* Hoses fill it from any side */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return lubricantTank;
    }

    /** The widest ratio the belts allow: the largest power of two not above one more than the belts in a row. */
    public int maxRatio() {
        int n = 0;
        while (n < BELTS - 1 && belts.getItem(n).is(TorsionItems.DRIVE_BELT.get())) {
            n++;
        }
        return Integer.highestOneBit(n + 1);
    }

    private boolean hasLastBelt() {
        return belts.getItem(BELTS - 1).is(TorsionItems.DRIVE_BELT.get());
    }

    private int clamp(int r) {
        int n = Math.min(Math.max(1, Math.abs(r)), maxRatio());
        return r < 0 ? -n : n;
    }

    /** The ratio in use: positive multiplies speed, negative multiplies torque. */
    public int ratio() {
        if (mode == Mode.REDSTONE) {
            return clamp(STATES[states[level != null && level.hasNeighborSignal(worldPosition) ? 1 : 0]]);
        }
        return clamp(ratio);
    }

    public boolean addLubricant(int amount) {
        if (lubricant + amount > CAPACITY) {
            return false;
        }
        lubricant += amount;
        setChanged();
        return true;
    }

    public void setRatio(int r) {
        ratio = r == 0 ? 1 : clamp(r);
        setChanged();
    }

    public void setTarget(int torque) {
        target = Math.max(1, torque);
        setChanged();
    }

    public void flipRatio() {
        ratio = -ratio;
        setChanged();
    }

    public void cycleMode() {
        mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        setChanged();
    }

    /** Steps the unpowered (false) or powered (true) state to the next ratio the belts allow. */
    public void cycleState(boolean on) {
        int i = on ? 1 : 0;
        do {
            states[i] = (states[i] + 1) % STATES.length;
        } while (Math.abs(STATES[states[i]]) > maxRatio());
        setChanged();
    }

    /**
     * The ratio that brings {@code torque} closest to {@code target} from
     * above: 1 when it is already within a factor of two, speed when there
     * is torque to spare, torque when there is too little.
     */
    static int autoRatio(int torque, int target, int max) {
        if (torque >= target && torque < target * 2L) {
            return 1;
        }
        int val = 1;
        if (torque > target) {
            int has = torque;
            while (has >= target && val <= max) {
                val++;
                has = torque / val;
            }
            return val - 1;
        }
        long has = torque;
        while (has < target && val < max) {
            val++;
            has = (long) torque * val;
        }
        return -val;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (mode == Mode.AUTO) {
            ratio = autoRatio(in.torque(), target, maxRatio());
        }
        if (lubricant <= 0 || !hasLastBelt()) {
            setOutput(Drive.NONE);
            return;
        }
        int r = ratio();
        boolean speed = r > 0;
        setOutput(speed ? in.overdriven(r) : in.reduced(-r));
        if (in.saturates(Math.abs(r), !speed)) {
            Failure.grind(level, worldPosition, SoundEvents.BLAZE_HURT);
        }
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != facing().getOpposite() || output().isZero()) {
            return 0;
        }
        int r = ratio();
        double after = walk.next(level, worldPosition, facing());
        return r > 0 ? after * r : after / -r;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing()) {
            walk.next(level, worldPosition, facing().getOpposite());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.torsion.cvt");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CvtMenu(id, inv, this, data);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, belts);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, belts.getItems());
        out.putInt("lubricant", lubricant);
        out.putInt("ratio", ratio);
        out.putInt("mode", mode.ordinal());
        out.putIntArray("states", states);
        out.putInt("target", target);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        NonNullList<ItemStack> items = NonNullList.withSize(BELTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        for (int i = 0; i < BELTS; i++) {
            belts.setItem(i, items.get(i));
        }
        lubricant = Math.clamp(in.getIntOr("lubricant", 0), 0, CAPACITY);
        ratio = in.getIntOr("ratio", 1);
        Mode[] modes = Mode.values();
        mode = modes[Math.clamp(in.getIntOr("mode", 0), 0, modes.length - 1)];
        int[] saved = in.getIntArray("states").orElse(new int[0]);
        for (int i = 0; i < 2; i++) {
            states[i] = i < saved.length ? Math.clamp(saved[i], 0, STATES.length - 1) : 0;
        }
        target = Math.max(1, in.getIntOr("target", 1));
    }
}
