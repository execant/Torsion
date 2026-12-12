/*
 * Faces of a box of fluid, for renderers that fill blocks with one
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

final class FluidBox {
    private FluidBox() {
    }

    /** The face toward {@code side} of the box from {@code lo} to {@code hi}, each as x, y, z in the block. */
    static void face(VertexConsumer buf, PoseStack.Pose p, TextureAtlasSprite sprite, int color, int light,
            float[] lo, float[] hi, Direction side) {
        int k = side.getAxis().ordinal();
        int u = (k + 1) % 3;
        int v = (k + 2) % 3;
        float[] at = new float[3];
        at[k] = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? hi[k] : lo[k];
        float[][] corners = {{lo[u], lo[v]}, {hi[u], lo[v]}, {hi[u], hi[v]}, {lo[u], hi[v]}};
        for (float[] c : corners) {
            at[u] = c[0];
            at[v] = c[1];
            buf.addVertex(p, at[0], at[1], at[2]).setColor(color).setUv(sprite.getU(c[0]), sprite.getV(c[1]))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                    .setNormal(p, side.getStepX(), side.getStepY(), side.getStepZ());
        }
    }
}
