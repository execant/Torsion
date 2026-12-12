/*
 * Straight shaft: copies its input to its output until it fails, and
 * carries it through a portal into the shaft on the far side
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ShaftBlockEntity extends DriveBlockEntity {
    private boolean failed;
    private boolean anchored;
    /* The far portal block this shaft drives into */
    private PortalShafts.@Nullable Side driving;
    /* The portal block the shaft feeding this one through a portal drives into */
    private PortalShafts.@Nullable Side feeder;
    private Drive fed = Drive.NONE;
    private int fedAt;

    public ShaftBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SHAFT.get(), pos, state);
    }

    public ShaftMaterial material() {
        return ((ShaftBlock) getBlockState().getBlock()).material();
    }

    private Direction facing() {
        return getBlockState().getValue(ShaftBlock.FACING);
    }

    public boolean failed() {
        return failed;
    }

    void repair() {
        failed = false;
        setChanged();
        sync();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = failed ? Drive.NONE : input(level);
        setInput(in);
        setOutput(in);
        if (!failed) {
            ShaftMaterial m = material();
            if (m.failsBySpeed(in.omega())) {
                fail(level, true);
            } else if (m.failsByTorque(in.torque())) {
                fail(level, false);
            }
        }
        BlockPos ahead = worldPosition.relative(facing());
        boolean portal = !failed && PortalShafts.isPortal(level.getBlockState(ahead));
        driving = portal ? drive(level, ahead) : null;
        anchor(level, portal || feeder != null);
    }

    /* Levels tick one after another, so a feed from the server's last tick is still current */
    private Drive input(ServerLevel level) {
        if (feeder != null && level.getServer().getTickCount() - fedAt <= 1) {
            return fed;
        }
        feeder = null;
        return DriveSource.read(level, worldPosition, facing().getOpposite());
    }

    /* Feeds the shaft past the far portal block, if it reads from that block */
    private PortalShafts.@Nullable Side drive(ServerLevel level, BlockPos portal) {
        PortalShafts.Side far = PortalShafts.far(level, portal);
        if (far == null) {
            return null;
        }
        BlockPos next = far.portal().relative(facing());
        if (!far.level().isLoaded(next) || !(far.level().getBlockEntity(next) instanceof ShaftBlockEntity s)
                || s.facing() != facing() || s.failed) {
            return null;
        }
        s.feed(output(), new PortalShafts.Side(level, portal));
        return far;
    }

    /* Shown at once, as the far side's chunk may be loaded but not yet ticking */
    private void feed(Drive drive, PortalShafts.Side from) {
        setInput(drive);
        setOutput(drive);
        fed = drive;
        fedAt = ((ServerLevel) level).getServer().getTickCount();
        feeder = from;
        anchor((ServerLevel) level, true);
    }

    private void anchor(ServerLevel level, boolean add) {
        if (add != anchored) {
            anchored = add;
            PortalShafts.anchor(level, worldPosition, add);
            setChanged();
        }
    }

    public boolean anchored() {
        return anchored;
    }

    private void fail(ServerLevel level, boolean overspeed) {
        failed = true;
        setInput(Drive.NONE);
        setOutput(Drive.NONE);
        sync();
        Failure.shaft(level, worldPosition, material(), overspeed);
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != facing().getOpposite() || failed) {
            return 0;
        }
        if (driving != null) {
            return walk.next(driving.level(), driving.portal(), facing());
        }
        return walk.next(level, worldPosition, facing());
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face != facing() || failed) {
            return;
        }
        if (feeder != null) {
            walk.next(feeder.level(), feeder.portal(), facing().getOpposite());
        } else {
            walk.next(level, worldPosition, facing().getOpposite());
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (anchored && level instanceof ServerLevel server) {
            PortalShafts.anchor(server, pos, false);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("failed", failed);
        out.putBoolean("anchored", anchored);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        failed = in.getBooleanOr("failed", false);
        anchored = in.getBooleanOr("anchored", false);
    }
}
