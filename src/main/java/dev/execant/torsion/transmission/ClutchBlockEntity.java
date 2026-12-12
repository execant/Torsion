/*
 * Clutch: passes power while its redstone condition holds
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ClutchBlockEntity extends DriveBlockEntity {
    /* False: engaged while powered. True: engaged while unpowered. */
    private boolean inverted;

    public ClutchBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CLUTCH.get(), pos, state);
    }

    private Direction facing() {
        return getBlockState().getValue(ClutchBlock.FACING);
    }

    public boolean inverted() {
        return inverted;
    }

    void invert() {
        inverted = !inverted;
        setChanged();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        boolean engaged = level.hasNeighborSignal(worldPosition) != inverted;
        setInput(in);
        setOutput(engaged ? in : Drive.NONE);
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() && !output().isZero() ? walk.next(level, worldPosition, facing()) : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing() && !output().isZero()) {
            walk.next(level, worldPosition, facing().getOpposite());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("inverted", inverted);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        inverted = in.getBooleanOr("inverted", false);
    }
}
