/*
 * Dynamometer: passes power on unchanged and shows it on its sides
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class DynamometerBlockEntity extends DriveBlockEntity {
    /* Power that reads as a full comparator signal */
    private static final long FULL_SCALE = 1L << 20;

    public DynamometerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DYNAMOMETER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(DynamometerBlock.FACING);
    }

    /** 1 for any power at all, rising to 15 at 1 MW and above. */
    static int signal(long power) {
        return power > 0 ? Math.clamp(15 * power / FULL_SCALE, 1, 15) : 0;
    }

    public int signal() {
        return signal(output().power());
    }

    /* The display shows torque as well as speed, so every change goes to the client */
    @Override
    protected void changed(Drive prev, Drive next) {
        super.changed(prev, next);
        if (prev.torque() != next.torque() && prev.omega() == next.omega()) {
            sync();
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        int before = signal();
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        setOutput(in);
        if (signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? walk.next(level, worldPosition, facing()) : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing()) {
            walk.next(level, worldPosition, facing().getOpposite());
        }
    }
}
