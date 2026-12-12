/*
 * High-ratio gearbox: 256:1, turning only while it has lubricant and
 * drawing it faster the harder it runs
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
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class HighRatioGearboxBlockEntity extends DriveBlockEntity implements FluidPort {
    public static final int RATIO = 256;
    public static final int CAPACITY = 20000;

    private int lubricant;
    private final IntTank lubricantTank = new IntTank(TorsionFluids.LUBRICANT.source(), () -> CAPACITY, () -> lubricant,
            this::setLubricant, () -> { });
    private boolean torqueMode = true;

    public HighRatioGearboxBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.HIGH_RATIO_GEARBOX.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(HighRatioGearboxBlock.FACING);
    }

    public boolean torqueMode() {
        return torqueMode;
    }

    public int lubricant() {
        return lubricant;
    }

    /* Hoses fill it from any side */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return lubricantTank;
    }

    void toggleMode() {
        torqueMode = !torqueMode;
        setChanged();
    }

    public boolean addLubricant(int amount) {
        if (lubricant + amount > CAPACITY) {
            return false;
        }
        setLubricant(lubricant + amount);
        return true;
    }

    private void setLubricant(int amount) {
        int before = signal();
        lubricant = amount;
        setChanged();
        if (signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public int signal() {
        return 15 * lubricant / CAPACITY;
    }

    /* Lubricant use scales with difficulty: a quarter on easy, two and a half times on hard */
    static double usage(Difficulty d) {
        return switch (d) {
            case PEACEFUL, EASY -> 0.25;
            case NORMAL -> 1;
            case HARD -> 2.5;
        };
    }

    /** Lubricant drawn on a drawing tick by an output of {@code out}. */
    static int draw(Drive out, Difficulty d) {
        int m = Math.max(out.omega(), out.torque());
        return m > 0 ? (int) (usage(d) * Math.log(m) / Math.log(2)) : 0;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (lubricant <= 0) {
            setOutput(Drive.NONE);
            return;
        }
        Drive out = torqueMode ? in.reduced(RATIO) : in.overdriven(RATIO);
        setOutput(out);
        if (in.saturates(RATIO, torqueMode)) {
            Failure.grind(level, worldPosition, SoundEvents.BLAZE_HURT);
        }
        /* Four ticks in every eight */
        if (out.omega() > 0 && (level.getGameTime() & 4) == 4) {
            setLubricant(Math.max(0, lubricant - draw(out, level.getDifficulty())));
        }
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != facing().getOpposite() || output().isZero()) {
            return 0;
        }
        double after = walk.next(level, worldPosition, facing());
        return torqueMode ? after / RATIO : after * RATIO;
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
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        lubricant = Math.clamp(components.getOrDefault(TorsionComponents.LUBRICANT, 0), 0, CAPACITY);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (lubricant > 0) {
            components.set(TorsionComponents.LUBRICANT, lubricant);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("lubricant");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("lubricant", lubricant);
        out.putBoolean("torque_mode", torqueMode);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lubricant = Math.clamp(in.getIntOr("lubricant", 0), 0, CAPACITY);
        torqueMode = in.getBooleanOr("torque_mode", true);
    }
}
