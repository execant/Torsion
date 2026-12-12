/*
 * Looking through a CCTV camera: the game's view is taken from a marker
 * kept at the camera's lens, which also holds the player still, and is
 * handed back when they sneak again, are pushed or hurt, or the camera
 * runs down or is gone
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.surveying.CctvBlockEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;

final class CameraView {
    /* How far the player may be pushed before the view comes back to them */
    private static final double DRIFT = 0.5;

    private static @Nullable BlockPos camera;
    private static @Nullable Marker eye;
    private static Vec3 standing = Vec3.ZERO;
    private static CameraType before = CameraType.FIRST_PERSON;
    /* The sneak that called the camera up must be let go before another sends the view back */
    private static boolean letGo;

    private CameraView() {
    }

    static void start(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !(mc.level.getBlockEntity(pos) instanceof CctvBlockEntity be)) {
            return;
        }
        if (camera == null) {
            before = mc.options.getCameraType();
        }
        camera = pos;
        eye = new Marker(EntityTypes.MARKER, mc.level);
        place(eye, be);
        standing = mc.player.position();
        letGo = false;
        mc.options.setCameraType(CameraType.FIRST_PERSON);
        mc.setCameraEntity(eye);
        mc.player.sendOverlayMessage(Component.translatable("message.torsion.cctv.leave"));
    }

    private static void place(Marker eye, CctvBlockEntity be) {
        Vec3 at = be.eye();
        eye.snapTo(at.x, at.y, at.z, be.yaw(), be.pitch());
        eye.yRotO = be.yaw();
        eye.xRotO = be.pitch();
    }

    static void tick() {
        if (camera == null || eye == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            stop();
            return;
        }
        boolean sneaking = mc.options.keyShift.isDown();
        letGo |= !sneaking;
        if (!(mc.level.getBlockEntity(camera) instanceof CctvBlockEntity be) || !be.on() || sneaking && letGo
                || mc.player.hurtTime > 0 || mc.player.position().distanceTo(standing) > DRIFT) {
            stop();
            return;
        }
        place(eye, be);
    }

    static void stop() {
        Minecraft mc = Minecraft.getInstance();
        camera = null;
        eye = null;
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
        mc.options.setCameraType(before);
    }
}
