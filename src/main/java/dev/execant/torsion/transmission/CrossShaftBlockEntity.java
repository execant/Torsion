/*
 * Cross shaft: two independent straight paths at right angles
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.power.Spin;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CrossShaftBlockEntity extends DriveBlockEntity {
    public static final ShaftMaterial MATERIAL = ShaftMaterial.STEEL;

    public final Spin secondSpin = new Spin();
    private Drive second = Drive.NONE;
    private boolean failed;

    public CrossShaftBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CROSS_SHAFT.get(), pos, state);
    }

    public Direction first() {
        return getBlockState().getValue(CrossShaftBlock.FACING);
    }

    public Direction secondFacing() {
        return first().getClockWise();
    }

    public Drive second() {
        return second;
    }

    public boolean failed() {
        return failed;
    }

    void repair() {
        failed = false;
        setChanged();
        sync();
    }

    private void setSecond(Drive next) {
        Drive prev = second;
        second = next;
        changed(prev, next);
    }

    @Override
    protected void tick(ServerLevel level) {
        if (failed) {
            setOutput(Drive.NONE);
            setSecond(Drive.NONE);
            return;
        }
        Drive a = DriveSource.read(level, worldPosition, first().getOpposite());
        Drive b = DriveSource.read(level, worldPosition, secondFacing().getOpposite());
        setOutput(a);
        setSecond(b);
        if (MATERIAL.failsBySpeed(Math.max(a.omega(), b.omega()))) {
            fail(level, true);
        } else if (MATERIAL.failsByTorque(Math.max(a.torque(), b.torque()))) {
            fail(level, false);
        }
    }

    private void fail(ServerLevel level, boolean overspeed) {
        failed = true;
        setOutput(Drive.NONE);
        setSecond(Drive.NONE);
        sync();
        Failure.shaft(level, worldPosition, MATERIAL, overspeed);
    }

    @Override
    protected void animate() {
        super.animate();
        secondSpin.advance(second.omega());
    }

    @Override
    public double load(Direction face, Load walk) {
        if (failed) {
            return 0;
        }
        if (face == first().getOpposite()) {
            return walk.next(level, worldPosition, first());
        }
        return face == secondFacing().getOpposite() ? walk.next(level, worldPosition, secondFacing()) : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (!failed && (face == first() || face == secondFacing())) {
            walk.next(level, worldPosition, face.getOpposite());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        if (face == first()) {
            return output();
        }
        return face == secondFacing() ? second : Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        saveDrive(out, "second", second);
        out.putBoolean("failed", failed);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        second = loadDrive(in, "second");
        failed = in.getBooleanOr("failed", false);
    }
}
