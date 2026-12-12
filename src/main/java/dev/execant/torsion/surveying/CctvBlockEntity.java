/*
 * CCTV camera: a screen calling it shows the player the world through
 * its lens, which the screwdriver turns and tilts five degrees at a time
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import dev.execant.torsion.network.CameraViewPayload;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class CctvBlockEntity extends CameraBlockEntity {
    public static final int STEP = 5;
    public static final int MAX_TILT = 60;
    /* The lens sits this far out from the middle of the block, where the view is taken from */
    private static final double LENS = 0.5;

    private float yaw;
    private float pitch;

    public CctvBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CCTV.get(), pos, state);
    }

    /** Which way it looks, in degrees as an entity's yaw: 0 south, 90 west. */
    public float yaw() {
        return yaw;
    }

    /** How far it looks down, in degrees, up being negative. */
    public float pitch() {
        return pitch;
    }

    void aim(float yaw) {
        this.yaw = Mth.positiveModulo(Math.round(yaw / STEP) * STEP, 360);
        sync();
    }

    void turn() {
        yaw = Mth.positiveModulo(yaw - STEP, 360);
        sync();
    }

    /* Past the highest it swings round to the lowest, as the original's did */
    void tilt() {
        pitch -= STEP;
        if (pitch < -MAX_TILT) {
            pitch = MAX_TILT;
        }
        sync();
    }

    /** Where the view is taken from. */
    public Vec3 eye() {
        return Vec3.atCenterOf(worldPosition).add(Vec3.directionFromRotation(pitch, yaw).scale(LENS));
    }

    @Override
    public void activate(ServerPlayer player, BlockPos screen) {
        PacketDistributor.sendToPlayer(player, new CameraViewPayload(worldPosition));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putFloat("yaw", yaw);
        out.putFloat("pitch", pitch);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        yaw = in.getFloatOr("yaw", 0);
        pitch = Mth.clamp(in.getFloatOr("pitch", 0), -MAX_TILT, MAX_TILT);
    }
}
