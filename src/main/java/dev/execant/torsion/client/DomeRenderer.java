/*
 * Dome renderer: the field as a faint glowing shell about the block
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.execant.torsion.defence.DomeBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class DomeRenderer<T extends DomeBlockEntity> implements BlockEntityRenderer<T, DomeRenderer.State> {
    private static final int BANDS = 16;
    private static final int SEGMENTS = 32;
    private static final int ALPHA = 48;
    private static final int VIEW = 128;

    static final class State extends BlockEntityRenderState {
        int radius;
        int colour;
    }

    DomeRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.radius = be.radius();
        state.colour = ARGB.color(ALPHA, be.colour());
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.radius == 0) {
            return;
        }
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buf) -> {
            for (int i = 0; i < BANDS; i++) {
                for (int j = 0; j < SEGMENTS; j++) {
                    quad(buf, p, state, i, j);
                }
            }
        });
    }

    /* Each patch both ways round, so the shell shows from inside too */
    private static void quad(VertexConsumer buf, PoseStack.Pose p, State state, int i, int j) {
        vertex(buf, p, state, i, j);
        vertex(buf, p, state, i + 1, j);
        vertex(buf, p, state, i + 1, j + 1);
        vertex(buf, p, state, i, j + 1);
        vertex(buf, p, state, i, j + 1);
        vertex(buf, p, state, i + 1, j + 1);
        vertex(buf, p, state, i + 1, j);
        vertex(buf, p, state, i, j);
    }

    private static void vertex(VertexConsumer buf, PoseStack.Pose p, State state, int band, int segment) {
        float lat = Mth.PI * band / BANDS;
        float lon = Mth.TWO_PI * segment / SEGMENTS;
        float r = state.radius;
        buf.addVertex(p, 0.5F + r * Mth.sin(lat) * Mth.cos(lon), 0.5F + r * Mth.cos(lat),
                0.5F + r * Mth.sin(lat) * Mth.sin(lon)).setColor(state.colour);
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
    public AABB getRenderBoundingBox(T be) {
        return new AABB(be.getBlockPos()).inflate(be.radius());
    }
}
