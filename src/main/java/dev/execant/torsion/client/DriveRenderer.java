/*
 * Draws the rods and shaft ends of power blocks at their current angle
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.execant.torsion.client.DriveRenderState.Part;
import dev.execant.torsion.client.DriveRenderState.Shape;
import dev.execant.torsion.power.DriveBlockEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class DriveRenderer<T extends DriveBlockEntity> implements BlockEntityRenderer<T, DriveRenderState> {
    /** Lists the spinning parts of a block entity at a partial tick. */
    @FunctionalInterface
    interface Parts<T> {
        void collect(T be, float partialTick, List<Part> out);
    }

    private final Map<Shape, Model.Simple> models = new EnumMap<>(Shape.class);
    private final Parts<T> parts;

    DriveRenderer(BlockEntityRendererProvider.Context ctx, Parts<T> parts) {
        this.parts = parts;
        models.put(Shape.ROD, model(ctx, ShaftModels.ROD));
        models.put(Shape.THIN_ROD, model(ctx, ShaftModels.THIN_ROD));
        models.put(Shape.STUB, model(ctx, ShaftModels.STUB));
        models.put(Shape.DISC, model(ctx, ShaftModels.DISC));
        models.put(Shape.ROTOR, model(ctx, ShaftModels.ROTOR));
        models.put(Shape.PADDLES, model(ctx, ShaftModels.PADDLES));
    }

    private static Model.Simple model(BlockEntityRendererProvider.Context ctx, ModelLayerLocation layer) {
        return new Model.Simple(ctx.bakeLayer(layer), RenderTypes::entitySolid);
    }

    /* Wind rotors reach a block past their engine */
    @Override
    public AABB getRenderBoundingBox(T be) {
        return new AABB(be.getBlockPos()).inflate(1);
    }

    @Override
    public DriveRenderState createRenderState() {
        return new DriveRenderState();
    }

    @Override
    public void extractRenderState(T be, DriveRenderState state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.parts.clear();
        parts.collect(be, partialTick, state.parts);
    }

    @Override
    public void submit(DriveRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        for (Part p : state.parts) {
            Direction axis = Direction.get(Direction.AxisDirection.POSITIVE, p.face().getAxis());
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(axis.getRotation());
            pose.mulPose(Axis.YP.rotationDegrees(p.degrees()));
            if ((p.shape() == Shape.STUB || p.shape() == Shape.ROTOR) && p.face() != axis) {
                pose.mulPose(Axis.XP.rotationDegrees(180));
            }
            out.submitModel(models.get(p.shape()), Unit.INSTANCE, pose, p.texture(), state.lightCoords,
                    OverlayTexture.NO_OVERLAY, 0, state.breakProgress);
            pose.popPose();
        }
    }
}
