/*
 * Draws a dynamometer's shaft ends and its reading on the four faces
 * around the shaft
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.transmission.DynamometerBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.Vec3;

final class DynamometerRenderer implements BlockEntityRenderer<DynamometerBlockEntity, DynamometerRenderer.State> {
    private static final Identifier STEEL = ShaftModels.texture(ShaftMaterial.STEEL);
    /* Font pixels per block: a 16 px face holds about 96 */
    private static final float TEXT_SCALE = 1.0F / 96;
    private static final int GREEN = 0xFF4CF06A;

    static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        float degrees;
        Drive drive = Drive.NONE;
    }

    private final Model.Simple stub;
    private final Font font;

    DynamometerRenderer(BlockEntityRendererProvider.Context ctx) {
        stub = new Model.Simple(ctx.bakeLayer(ShaftModels.STUB), RenderTypes::entitySolid);
        font = ctx.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DynamometerBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.facing = be.facing();
        state.degrees = be.outputSpin.degrees(partialTick);
        state.drive = be.output();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        Direction axis = Direction.get(Direction.AxisDirection.POSITIVE, state.facing.getAxis());
        for (Direction face : new Direction[] {axis, axis.getOpposite()}) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(axis.getRotation());
            pose.mulPose(Axis.YP.rotationDegrees(state.degrees));
            if (face != axis) {
                pose.mulPose(Axis.XP.rotationDegrees(180));
            }
            out.submitModel(stub, Unit.INSTANCE, pose, STEEL, state.lightCoords, OverlayTexture.NO_OVERLAY, 0,
                    state.breakProgress);
            pose.popPose();
        }
        FormattedCharSequence[] lines = {
            line(state.drive.torque() + " N·m"),
            line(state.drive.omega() + " rad/s"),
            line(Units.si(state.drive.power(), "W")),
        };
        for (Direction face : Direction.values()) {
            if (face.getAxis() != axis.getAxis()) {
                text(face, lines, pose, out);
            }
        }
    }

    private static FormattedCharSequence line(String s) {
        return Component.literal(s).getVisualOrderText();
    }

    /* Three lines centred on {@code face}, read from outside the block */
    private void text(Direction face, FormattedCharSequence[] lines, PoseStack pose, SubmitNodeCollector out) {
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        if (face.getAxis().isHorizontal()) {
            pose.mulPose(Axis.YP.rotationDegrees(-face.toYRot()));
        } else {
            pose.mulPose(Axis.XP.rotationDegrees(face == Direction.UP ? -90 : 90));
        }
        pose.translate(0, 0, 0.5 - 1.0 / 16 + 0.002);
        pose.scale(TEXT_SCALE, -TEXT_SCALE, TEXT_SCALE);
        float top = -lines.length * font.lineHeight / 2.0F;
        for (int i = 0; i < lines.length; i++) {
            out.submitText(pose, -font.width(lines[i]) / 2.0F, top + i * font.lineHeight, lines[i], false,
                    Font.DisplayMode.POLYGON_OFFSET, LightCoordsUtil.FULL_BRIGHT, GREEN, 0, 0);
        }
        pose.popPose();
    }
}
