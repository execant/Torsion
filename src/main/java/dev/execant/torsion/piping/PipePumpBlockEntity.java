/*
 * Pipe pump: drives liquid from the pipe behind it into the pipe ahead,
 * a quarter of its speed in mB a tick, on power from any other side
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

public final class PipePumpBlockEntity extends DriveBlockEntity implements FluidPort {
    static final int MIN_TORQUE = 1;
    static final int MIN_SPEED = 4096;
    static final long MIN_POWER = 4096;

    public PipePumpBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PIPE_PUMP.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(PipePumpBlock.FACING);
    }

    private boolean onAxis(Direction side) {
        return side.getAxis() == facing().getAxis();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[4];
        int i = 0;
        for (Direction d : Direction.values()) {
            if (!onAxis(d)) {
                sides[i++] = DriveSource.read(level, worldPosition, d);
            }
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.torque() < MIN_TORQUE || in.omega() < MIN_SPEED || in.power() < MIN_POWER) {
            return;
        }
        if (level.getBlockEntity(worldPosition.relative(facing().getOpposite())) instanceof FluidPipeBlockEntity from
                && level.getBlockEntity(worldPosition.relative(facing())) instanceof FluidPipeBlockEntity to
                && from.kind().joins(to.kind()) && from.amount() > 0 && to.canTake(from.fluid())) {
            int n = Math.min(from.amount(), in.omega() / 4);
            to.fill(from.fluid(), n);
            from.take(n);
        }
    }

    /* Pipes join it at both ends of its axis, though it holds nothing itself */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return null;
    }

    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return onAxis(side);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return onAxis(face) ? 0 : MIN_TORQUE;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, MIN_SPEED, MIN_POWER);
    }
}
