/*
 * Cave scanner renderer: a small dot on every block the scanner marked,
 * coloured by its height and seen through the ground, and the edges of
 * the cube it scans
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.execant.torsion.surveying.CaveScannerBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class CaveScannerRenderer implements BlockEntityRenderer<CaveScannerBlockEntity, CaveScannerRenderer.State> {
    private static final float DOT = 0.1F;
    private static final float EDGE = 0.05F;
    private static final int EDGE_COLOUR = 0xFFFFFFFF;
    private static final int VIEW = 256;
    /* Height colours run through the hues once every 64 blocks */
    private static final int HUE_SPAN = 64;
    private static final int HUE_START = 12;

    static final class State extends BlockEntityRenderState {
        List<BlockPos> points = List.of();
        BlockPos source = BlockPos.ZERO;
        boolean on;
    }

    CaveScannerRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CaveScannerBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.on = be.on();
        state.points = be.points();
        state.source = be.scannedAt();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (!state.on) {
            return;
        }
        BlockPos at = state.blockPos;
        out.submitCustomGeometry(pose, RenderTypes.textBackgroundSeeThrough(), (p, buf) -> {
            for (BlockPos point : state.points) {
                dot(buf, p, point.getX() - at.getX() + 0.5F, point.getY() - at.getY() + 0.5F,
                        point.getZ() - at.getZ() + 0.5F, colour(point.getY()));
            }
            edges(buf, p, Vec3.atLowerCornerOf(state.source.subtract(at)));
        });
    }

    private static int colour(int y) {
        return 0xFF000000 | Mth.hsvToRgb(Math.floorMod(Math.abs(y) - HUE_START, HUE_SPAN) / (float) HUE_SPAN, 1, 1);
    }

    /* A small cube, its faces wound to face out */
    private static void dot(VertexConsumer buf, PoseStack.Pose p, float x, float y, float z, int colour) {
        float[] lo = {x - DOT, y - DOT, z - DOT};
        float[] hi = {x + DOT, y + DOT, z + DOT};
        float[] q = new float[3];
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3;
            int v = (axis + 2) % 3;
            for (int side = 0; side < 2; side++) {
                q[axis] = side == 0 ? lo[axis] : hi[axis];
                for (int c = 0; c < 4; c++) {
                    int corner = side == 0 ? 3 - c : c;
                    q[u] = corner == 1 || corner == 2 ? hi[u] : lo[u];
                    q[v] = corner >= 2 ? hi[v] : lo[v];
                    buf.addVertex(p, q[0], q[1], q[2]).setColor(colour);
                }
            }
        }
    }

    /* The twelve edges of the scanned cube */
    private static void edges(VertexConsumer buf, PoseStack.Pose p, Vec3 source) {
        double r = CaveScannerBlockEntity.RANGE;
        double[] lo = {source.x - r, source.y - r, source.z - r};
        double[] hi = {source.x + r + 1, source.y + r + 1, source.z + r + 1};
        for (int axis = 0; axis < 3; axis++) {
            int u = (axis + 1) % 3;
            int v = (axis + 2) % 3;
            for (int corner = 0; corner < 4; corner++) {
                double[] a = new double[3];
                double[] b = new double[3];
                a[axis] = lo[axis];
                b[axis] = hi[axis];
                a[u] = (corner & 1) == 0 ? lo[u] : hi[u];
                b[u] = a[u];
                a[v] = (corner & 2) == 0 ? lo[v] : hi[v];
                b[v] = a[v];
                BeamRenderer.rod(buf, p, new Vec3(a[0], a[1], a[2]), new Vec3(b[0], b[1], b[2]), EDGE, EDGE_COLOUR);
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW;
    }

    @Override
    public AABB getRenderBoundingBox(CaveScannerBlockEntity be) {
        int r = CaveScannerBlockEntity.RANGE + 1;
        return new AABB(be.getBlockPos()).minmax(new AABB(be.source()).inflate(r));
    }
}
