/*
 * Wind engine: a rotor behind the engine that turns as fast as the air
 * behind it is open
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class WindEngineBlockEntity extends EngineBlockEntity {
    /* Rows of air checked behind the rotor, one a tick */
    static final int REACH = 32;
    /* Row n is 1 + (n - 1)/WIDEN blocks to each side of the line */
    private static final int WIDEN = 3;

    private final double[] blocked = new double[REACH];
    /* Facing the rows were scanned for; null until the first full scan */
    private @Nullable Direction scanned;
    private int row;
    private float penalty;
    private boolean dirty;

    public WindEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.WIND_ENGINE.get(), pos, state);
    }

    private static boolean soft(Level level, BlockPos pos) {
        return level.getBlockState(pos).canBeReplaced();
    }

    /** Whether the 3x3 sweep of the blades behind an engine facing {@code out} at {@code pos} is clear. */
    static boolean bladesClear(Level level, BlockPos pos, Direction out) {
        BlockPos hub = pos.relative(out.getOpposite());
        Direction side = out.getClockWise();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (!soft(level, hub.relative(side, i).above(j))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Whether a wind engine facing {@code out} may go at {@code pos}: blades clear, no other beside it. */
    static boolean fits(Level level, BlockPos pos, Direction out) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(pos.relative(d)).getBlock() instanceof EngineBlock e
                    && e.type() == EngineType.WIND) {
                return false;
            }
        }
        return bladesClear(level, pos, out);
    }

    /**
     * Speed lost to obstruction, from the blocked fraction of each row: near rows
     * weigh far more. Past 1 the rotor cannot turn at all.
     */
    static float penalty(double[] blocked) {
        double sum = 0;
        double max = 0;
        for (int i = 0; i < blocked.length; i++) {
            double w = Math.pow(1.2 - (double) i / blocked.length, 12);
            sum += w * blocked[i];
            max += w;
        }
        return (float) Math.sqrt(sum / Math.sqrt(max));
    }

    private void scan(Level level, int n) {
        Direction back = facing().getOpposite();
        Direction side = back.getClockWise();
        BlockPos centre = worldPosition.relative(back, n);
        int r = 1 + (n - 1) / WIDEN;
        int hit = 0;
        for (int i = -r; i <= r; i++) {
            if (!soft(level, centre.relative(side, i))) {
                hit++;
            }
        }
        double f = hit / (2.0 * r + 1);
        if (blocked[n - 1] != f) {
            blocked[n - 1] = f;
            dirty = true;
        }
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        if (!bladesClear(level, worldPosition, facing())) {
            /* Jammed blades stop the rotor dead */
            setOutput(Drive.NONE);
            return false;
        }
        return true;
    }

    @Override
    protected int maxSpeed(ServerLevel level) {
        if (scanned != facing()) {
            scanned = facing();
            for (int n = 1; n <= REACH; n++) {
                scan(level, n);
            }
        } else {
            scan(level, row + 1);
            row = (row + 1) % REACH;
        }
        if (dirty) {
            penalty = penalty(blocked);
            dirty = false;
        }
        return Math.max(0, (int) (type().omega() * Math.min(1, 1 - penalty)));
    }

    @Override
    protected void affect(ServerLevel level) {
        Direction out = facing();
        BlockPos hub = worldPosition.relative(out.getOpposite());
        AABB sweep = new AABB(hub).inflate(out.getAxis() == Direction.Axis.X ? 0 : 1, 1,
                out.getAxis() == Direction.Axis.Z ? 0 : 1);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, sweep)) {
            e.hurtServer(level, level.damageSources().generic(), 1);
        }
    }
}
