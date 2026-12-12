/*
 * IO goggles overlay: while they are worn, every power block within two
 * chunks shows a box in each block beside it that it gives power to, in
 * red, or reads power from, in green; a block between two shafts holds
 * both, the green one inside. Without them, a block a screwdriver or
 * gauge was just used on shows its boxes for a few seconds, fading out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

public final class IoOverlay {
    private static final ContextKey<List<Box>> BOXES = new ContextKey<>(Torsion.id("io_boxes"));
    private static final int CHUNKS = 2;
    private static final int IN = 0x6000E040;
    private static final int OUT = 0x60F02020;
    private static final int FLASH_TICKS = 64;
    /* Blocks flashed, with the game time each was */
    private static final Map<BlockPos, Long> FLASHED = new HashMap<>();

    private record Box(BlockPos pos, int colour, float inset) {
    }

    private IoOverlay() {
    }

    /** Shows the sides of the block at {@code pos} for a few seconds. */
    public static void flash(BlockPos pos) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            FLASHED.put(pos.immutable(), level.getGameTime());
        }
    }

    static void extract(ExtractLevelRenderStateEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        ClientLevel level = event.getLevel();
        long now = level.getGameTime();
        FLASHED.values().removeIf(t -> now - t >= FLASH_TICKS || now < t);
        List<Box> boxes = new ArrayList<>();
        if (!player.getItemBySlot(EquipmentSlot.HEAD).is(TorsionItems.IO_GOGGLES)) {
            FLASHED.forEach((pos, t) -> {
                if (level.getBlockEntity(pos) instanceof DriveBlockEntity d) {
                    faces(d, boxes, (float) (FLASH_TICKS - (now - t)) / FLASH_TICKS);
                }
            });
            event.getRenderState().setRenderData(BOXES, boxes);
            return;
        }
        ChunkPos c = player.chunkPosition();
        for (int x = c.x() - CHUNKS; x <= c.x() + CHUNKS; x++) {
            for (int z = c.z() - CHUNKS; z <= c.z() + CHUNKS; z++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof DriveBlockEntity d) {
                        faces(d, boxes, 1);
                    }
                }
            }
        }
        event.getRenderState().setRenderData(BOXES, boxes);
    }

    /* Its boxes, their usual alpha scaled by {@code fade} */
    private static void faces(DriveBlockEntity d, List<Box> out, float fade) {
        for (Direction f : Direction.values()) {
            if (d.driveAt(f).power() > 0) {
                out.add(new Box(d.getBlockPos().relative(f), ARGB.multiplyAlpha(OUT, fade), 0.25F));
            } else if (d.reads(f)) {
                out.add(new Box(d.getBlockPos().relative(f), ARGB.multiplyAlpha(IN, fade), 0.35F));
            }
        }
    }

    static void submit(SubmitCustomGeometryEvent event) {
        List<Box> boxes = event.getLevelRenderState().getRenderData(BOXES);
        if (boxes == null || boxes.isEmpty()) {
            return;
        }
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.debugFilledBox(),
                (p, buf) -> {
                    for (Box b : boxes) {
                        cube(buf, p, Vec3.atLowerCornerOf(b.pos()).subtract(camera), b.inset(), b.colour());
                    }
                });
    }

    /* The block at {@code at}, camera-relative, drawn a little inside its edges */
    private static void cube(VertexConsumer buf, PoseStack.Pose p, Vec3 at, float inset, int colour) {
        float[] lo = {(float) at.x + inset, (float) at.y + inset, (float) at.z + inset};
        float[] hi = {(float) at.x + 1 - inset, (float) at.y + 1 - inset, (float) at.z + 1 - inset};
        float[] q = new float[3];
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3;
            int v = (axis + 2) % 3;
            for (int side = 0; side < 2; side++) {
                q[axis] = side == 0 ? lo[axis] : hi[axis];
                for (int corner = 0; corner < 4; corner++) {
                    q[u] = corner == 1 || corner == 2 ? hi[u] : lo[u];
                    q[v] = corner >= 2 ? hi[v] : lo[v];
                    buf.addVertex(p, q[0], q[1], q[2]).setColor(colour);
                }
            }
        }
    }
}
