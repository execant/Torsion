/*
 * Beam renderer: a glowing square rod from a machine's front out as far
 * as its beam reaches, a hot core inside a wider glow; turrets draw
 * their beams the same way
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.execant.torsion.defence.HeatRayBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class BeamRenderer implements BlockEntityRenderer<HeatRayBlockEntity, BeamRenderer.State> {
    private static final float GLOW = 0.14F;
    private static final float CORE = 0.05F;
    private static final int GLOW_COLOUR = 0x80FF3010;
    private static final int CORE_COLOUR = 0xE0FFD060;
    private static final int VIEW = 160;
    /* The corners of the rod's cross-section, in order round it */
    private static final int[][] CORNERS = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};

    static final class State extends BlockEntityRenderState {
        int length;
        Direction facing = Direction.NORTH;
    }

    BeamRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(HeatRayBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.length = be.beam();
        state.facing = be.facing();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (state.length == 0) {
            return;
        }
        Vec3 along = Vec3.atLowerCornerOf(state.facing.getUnitVec3i());
        Vec3 centre = new Vec3(0.5, 0.5, 0.5);
        submitBeam(pose, out, centre.add(along.scale(0.5)), centre.add(along.scale(state.length + 0.5)));
    }

    /** A beam between two points in the block's own space. */
    static void submitBeam(PoseStack pose, SubmitNodeCollector out, Vec3 start, Vec3 end) {
        out.submitCustomGeometry(pose, RenderTypes.lightning(), (p, buf) -> {
            rod(buf, p, start, end, GLOW, GLOW_COLOUR);
            rod(buf, p, start, end, CORE, CORE_COLOUR);
        });
    }

    /* Four sides, each both ways round so it shows from inside the glow too */
    static void rod(VertexConsumer buf, PoseStack.Pose p, Vec3 start, Vec3 end, float w, int colour) {
        Vec3 along = end.subtract(start).normalize();
        Vec3 u = along.cross(Math.abs(along.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 v = along.cross(u);
        for (int k = 0; k < CORNERS.length; k++) {
            int[] a = CORNERS[k];
            int[] b = CORNERS[(k + 1) % CORNERS.length];
            Vec3 ca = u.scale(a[0] * w).add(v.scale(a[1] * w));
            Vec3 cb = u.scale(b[0] * w).add(v.scale(b[1] * w));
            Vec3[] quad = {start.add(ca), start.add(cb), end.add(cb), end.add(ca)};
            for (int i = 0; i < 4; i++) {
                vertex(buf, p, quad[i], colour);
            }
            for (int i = 3; i >= 0; i--) {
                vertex(buf, p, quad[i], colour);
            }
        }
    }

    private static void vertex(VertexConsumer buf, PoseStack.Pose p, Vec3 at, int colour) {
        buf.addVertex(p, (float) at.x, (float) at.y, (float) at.z).setColor(colour);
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
    public AABB getRenderBoundingBox(HeatRayBlockEntity be) {
        AABB block = new AABB(be.getBlockPos());
        return block.minmax(block.move(Vec3.atLowerCornerOf(be.facing().getUnitVec3i()).scale(be.beam())));
    }
}
