/*
 * Display renderer: the screen over a running display, a tinted pane
 * with a ruled grid and a bright border, and its text scrolling up a
 * line every 45 ticks when there is more than will fit
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import dev.execant.torsion.decor.DisplayBlock;
import dev.execant.torsion.decor.DisplayBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class DisplayRenderer implements BlockEntityRenderer<DisplayBlockEntity, DisplayRenderer.State> {
    private static final int ARGON = 0x0080FF;
    private static final int ARGON_BORDER = 0x00FFFF;
    private static final int FILL_ALPHA = 96;
    private static final int GRID_ALPHA = 32;
    private static final float BORDER = 1 / 32F;
    private static final float RULE = 1 / 128F;
    /* Blocks per pixel of text, and pixels per line */
    private static final float TEXT = 0.02F;
    private static final int LINE = 12;
    private static final int LINES = 12;
    private static final int WRAP = 243;
    private static final int TICKS_PER_LINE = 45;
    private static final float LEFT = -DisplayBlockEntity.WIDTH / 2;
    private static final float RIGHT = LEFT + DisplayBlockEntity.WIDTH;
    private static final float BOTTOM = 1;
    private static final float TOP = BOTTOM + DisplayBlockEntity.HEIGHT;
    private static final int VIEW = 96;

    static final class State extends BlockEntityRenderState {
        boolean shown;
        float facing;
        int fill;
        int border;
        List<FormattedCharSequence> lines = List.of();
        float scroll;
    }

    private final Font font;

    DisplayRenderer(BlockEntityRendererProvider.Context ctx) {
        font = ctx.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DisplayBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.shown = be.on() && be.hasSpace();
        if (!state.shown) {
            return;
        }
        state.facing = be.getBlockState().getValue(DisplayBlock.FACING).toYRot();
        DyeColor dye = be.colour();
        state.fill = dye == null ? ARGON : dye.getTextureDiffuseColor() & 0xFFFFFF;
        state.border = dye == null ? ARGON_BORDER : state.fill;
        state.lines = font.split(Component.literal(be.message()), WRAP);
        float t = be.getLevel().getGameTime() % ((long) TICKS_PER_LINE * Math.max(1, state.lines.size()))
                + partialTick;
        state.scroll = state.lines.size() > LINES ? t / TICKS_PER_LINE : 0;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        if (!state.shown) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.facing));
        out.submitCustomGeometry(pose, RenderTypes.textBackground(), (p, buf) -> screen(p, buf, state));
        text(state, pose, out);
        pose.popPose();
    }

    /* Drawn from both sides: a wall of glass seen from behind still shows its colour */
    private static void screen(PoseStack.Pose p, VertexConsumer buf, State state) {
        rect(p, buf, LEFT, BOTTOM, RIGHT, TOP, ARGB.color(FILL_ALPHA, state.fill));
        int grid = ARGB.color(GRID_ALPHA, state.border);
        for (float y = BOTTOM + 1 / 16F; y < TOP; y += 1 / 16F) {
            rect(p, buf, LEFT, y - RULE / 2, RIGHT, y + RULE / 2, grid);
        }
        for (float x = LEFT + 0.25F; x < RIGHT; x += 0.25F) {
            rect(p, buf, x - RULE / 2, BOTTOM, x + RULE / 2, TOP, grid);
        }
        int edge = ARGB.opaque(state.border);
        rect(p, buf, LEFT, TOP - BORDER, RIGHT, TOP, edge);
        rect(p, buf, LEFT, BOTTOM, RIGHT, BOTTOM + BORDER, edge);
        rect(p, buf, LEFT, BOTTOM, LEFT + BORDER, TOP, edge);
        rect(p, buf, RIGHT - BORDER, BOTTOM, RIGHT, TOP, edge);
    }

    private static void rect(PoseStack.Pose p, VertexConsumer buf, float x0, float y0, float x1, float y1, int c) {
        int light = LightCoordsUtil.FULL_BRIGHT;
        buf.addVertex(p, x0, y0, 0).setColor(c).setLight(light);
        buf.addVertex(p, x1, y0, 0).setColor(c).setLight(light);
        buf.addVertex(p, x1, y1, 0).setColor(c).setLight(light);
        buf.addVertex(p, x0, y1, 0).setColor(c).setLight(light);
        buf.addVertex(p, x0, y1, 0).setColor(c).setLight(light);
        buf.addVertex(p, x1, y1, 0).setColor(c).setLight(light);
        buf.addVertex(p, x1, y0, 0).setColor(c).setLight(light);
        buf.addVertex(p, x0, y0, 0).setColor(c).setLight(light);
    }

    /* Text faces the way the display does, a hair in front of the pane, its first line under the top */
    private void text(State state, PoseStack pose, SubmitNodeCollector out) {
        int first = Math.round(state.scroll);
        int last = Math.min(state.lines.size(), first + LINES);
        pose.pushPose();
        pose.translate(LEFT + 0.05, TOP - 0.06, 0.01);
        pose.scale(TEXT, -TEXT, TEXT);
        for (int i = first; i < last; i++) {
            out.submitText(pose, 0, (i - state.scroll) * LINE, state.lines.get(i), false,
                    Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, 0xFFFFFFFF, 0, 0);
        }
        pose.popPose();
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
    public AABB getRenderBoundingBox(DisplayBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(DisplayBlockEntity.WIDTH / 2, 0, DisplayBlockEntity.WIDTH / 2)
                .expandTowards(0, DisplayBlockEntity.HEIGHT, 0);
    }
}
