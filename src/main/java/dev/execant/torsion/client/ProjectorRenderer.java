/*
 * Projector renderer: faint beams from the lens to the corners of the
 * picture, and the picture on the face of the wall: a slide, a clock
 * showing the time of day, the hidden picture an eye of ender gives, or
 * colour bars when there is nothing to show
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.decor.ProjectorBlock;
import dev.execant.torsion.decor.ProjectorBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ProjectorRenderer implements BlockEntityRenderer<ProjectorBlockEntity, ProjectorRenderer.State> {
    private static final float HALF = ProjectorBlockEntity.WIDE / 2F;
    private static final float TALL = ProjectorBlockEntity.TALL;
    /* Off the wall, so the picture does not fight its face */
    private static final float LIFT = 0.004F;
    private static final int BEAM = 0x30FFFFFF;
    private static final float BEAM_WIDTH = 0.02F;
    private static final float RADIUS = 2.5F;
    private static final int FRAME = 0xFF007FFF;
    private static final int HANDS = 0xFFFFFFFF;
    private static final int NUMERALS = 0xFF96D4FF;
    private static final float NUMERAL_SIZE = 1 / 16F;
    private static final int VIEW = 96;
    private static final Identifier SECRET = Torsion.id("textures/slide/slide_secret.png");
    private static final Identifier NONE = Torsion.id("textures/slide/slide_none.png");

    static final class State extends BlockEntityRenderState {
        boolean shown;
        float facing;
        int wall;
        int picture;
        long time;
    }

    private final Font font;

    ProjectorRenderer(BlockEntityRendererProvider.Context ctx) {
        font = ctx.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ProjectorBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.shown = be.on() && be.wall() > 0;
        state.facing = be.getBlockState().getValue(ProjectorBlock.FACING).toYRot();
        state.wall = be.wall();
        state.picture = be.shown();
        state.time = be.getLevel().getDefaultClockTime();
    }

    /* Drawn with the projector's front along +z, so the picture lies across x, facing back at the lens */
    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (!state.shown) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.facing));
        float z = state.wall - 0.5F - LIFT;
        out.submitCustomGeometry(pose, RenderTypes.textBackground(), (p, buf) -> beams(p, buf, z));
        if (state.picture == ProjectorBlockEntity.CLOCK) {
            clock(state, pose, out, z);
        } else {
            Identifier texture = state.picture >= 0
                    ? Torsion.id("textures/slide/slide_" + state.picture + ".png")
                    : state.picture == ProjectorBlockEntity.SECRET ? SECRET : NONE;
            out.submitCustomGeometry(pose, RenderTypes.text(texture), (p, buf) -> picture(p, buf, z));
        }
        pose.popPose();
    }

    /* Seen from the lens, the picture's left is +x */
    private static void picture(PoseStack.Pose p, VertexConsumer buf, float z) {
        int light = LightCoordsUtil.FULL_BRIGHT;
        buf.addVertex(p, HALF, 0, z).setColor(-1).setUv(0, 1).setLight(light);
        buf.addVertex(p, -HALF, 0, z).setColor(-1).setUv(1, 1).setLight(light);
        buf.addVertex(p, -HALF, TALL, z).setColor(-1).setUv(1, 0).setLight(light);
        buf.addVertex(p, HALF, TALL, z).setColor(-1).setUv(0, 0).setLight(light);
    }

    private static void beams(PoseStack.Pose p, VertexConsumer buf, float z) {
        Vec3 lens = new Vec3(0, 0.5, 0.5);
        for (float x : new float[] {-HALF, HALF}) {
            for (float y : new float[] {0, TALL}) {
                beam(p, buf, lens, new Vec3(x, y, z));
            }
        }
    }

    /* A thin strip seen edge on from no side: two crossed quads along the line */
    private static void beam(PoseStack.Pose p, VertexConsumer buf, Vec3 a, Vec3 b) {
        Vec3 along = b.subtract(a).normalize();
        Vec3 side = along.cross(new Vec3(0, 1, 0)).normalize().scale(BEAM_WIDTH / 2);
        Vec3 up = along.cross(side).normalize().scale(BEAM_WIDTH / 2);
        strip(p, buf, a, b, side);
        strip(p, buf, a, b, up);
    }

    private static void strip(PoseStack.Pose p, VertexConsumer buf, Vec3 a, Vec3 b, Vec3 w) {
        quad(p, buf, a.add(w), a.subtract(w), b.subtract(w), b.add(w), BEAM);
        quad(p, buf, b.add(w), b.subtract(w), a.subtract(w), a.add(w), BEAM);
    }

    private static void quad(PoseStack.Pose p, VertexConsumer buf, Vec3 v0, Vec3 v1, Vec3 v2, Vec3 v3, int c) {
        int light = LightCoordsUtil.FULL_BRIGHT;
        for (Vec3 v : new Vec3[] {v0, v1, v2, v3}) {
            buf.addVertex(p, (float) v.x, (float) v.y, (float) v.z).setColor(c).setLight(light);
        }
    }

    /*
     * A dial the height of the picture. The day is taken to start at 6 in the morning, and the hour hand
     * goes round twice in it; seen from the lens, clockwise runs from +y towards -x.
     */
    private void clock(State state, PoseStack pose, SubmitNodeCollector out, float z) {
        long day = Math.floorMod(state.time + 6000, 24000L);
        float hour = day / 1000F;
        float minute = (day % 1000) * 60 / 1000F;
        out.submitCustomGeometry(pose, RenderTypes.textBackground(), (p, buf) -> {
            int n = 72;
            for (int i = 0; i < n; i++) {
                float a0 = Mth.TWO_PI * i / n;
                float a1 = Mth.TWO_PI * (i + 1) / n;
                Vec3 o0 = dial(a0, RADIUS, z);
                Vec3 o1 = dial(a1, RADIUS, z);
                Vec3 i0 = dial(a0, RADIUS - 0.08F, z);
                Vec3 i1 = dial(a1, RADIUS - 0.08F, z);
                quad(p, buf, o0, o1, i1, i0, FRAME);
                quad(p, buf, i0, i1, o1, o0, FRAME);
            }
            hand(p, buf, hour * Mth.TWO_PI / 12, RADIUS * 0.6F, 0.08F, z - 0.001F);
            hand(p, buf, minute * Mth.TWO_PI / 60, RADIUS * 0.9F, 0.05F, z - 0.002F);
        });
        for (int h = 1; h <= 12; h++) {
            Vec3 at = dial(h * Mth.TWO_PI / 12, RADIUS * 0.8F, z - 0.003F);
            String s = String.valueOf(h);
            pose.pushPose();
            pose.translate(at.x, at.y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(NUMERAL_SIZE, -NUMERAL_SIZE, NUMERAL_SIZE);
            out.submitText(pose, -font.width(s) / 2F, -font.lineHeight / 2F, Component.literal(s).getVisualOrderText(),
                    false, Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, NUMERALS, 0, 0);
            pose.popPose();
        }
    }

    private static Vec3 dial(float angle, float r, float z) {
        return new Vec3(-Mth.sin(angle) * r, TALL / 2 + Mth.cos(angle) * r, z);
    }

    private static void hand(PoseStack.Pose p, VertexConsumer buf, float angle, float length, float width, float z) {
        Vec3 tip = dial(angle, length, z);
        Vec3 base = dial(angle, 0, z);
        Vec3 w = new Vec3(Mth.cos(angle), Mth.sin(angle), 0).scale(width / 2);
        quad(p, buf, base.add(w), base.subtract(w), tip.subtract(w), tip.add(w), HANDS);
        quad(p, buf, tip.add(w), tip.subtract(w), base.subtract(w), base.add(w), HANDS);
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
    public AABB getRenderBoundingBox(ProjectorBlockEntity be) {
        int r = ProjectorBlockEntity.REACH + 1;
        return new AABB(be.getBlockPos()).inflate(r, 0, r).expandTowards(0, ProjectorBlockEntity.TALL, 0);
    }
}
