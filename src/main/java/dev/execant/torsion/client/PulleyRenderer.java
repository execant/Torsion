/*
 * Draws a pulley's wheel and axle, and from the driving end the two runs
 * of belt or chain over to the driven end
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.transmission.PulleyBlockEntity;
import dev.execant.torsion.transmission.PulleyKind;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class PulleyRenderer implements BlockEntityRenderer<PulleyBlockEntity, PulleyRenderer.State> {
    /* The runs sit just outside the wheel, which is 12 px across */
    private static final float RUN_OFFSET = 6.5F / 16;
    private static final Identifier AXLE = ShaftModels.texture(ShaftMaterial.STEEL);

    static final class State extends BlockEntityRenderState {
        Direction axle = Direction.NORTH;
        boolean back;
        float degrees;
        PulleyKind kind = PulleyKind.BELT;
        @Nullable Quaternionf run;
        float length;
    }

    private final Model.Simple wheel;
    private final Model.Simple hub;
    private final Model.Simple strap;

    PulleyRenderer(BlockEntityRendererProvider.Context ctx) {
        wheel = model(ctx, ShaftModels.DISC);
        hub = model(ctx, ShaftModels.HUB);
        strap = model(ctx, ShaftModels.STRAP);
    }

    private static Model.Simple model(BlockEntityRendererProvider.Context ctx, ModelLayerLocation layer) {
        return new Model.Simple(ctx.bakeLayer(layer), RenderTypes::entitySolid);
    }

    static Identifier wheelTexture(PulleyKind kind) {
        return Torsion.id("textures/entity/pulley/" + kind.getSerializedName() + ".png");
    }

    static Identifier strapTexture(PulleyKind kind) {
        return Torsion.id("textures/entity/strap/" + kind.getSerializedName() + ".png");
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(PulleyBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.axle = be.facing();
        state.back = be.split();
        state.kind = be.kind();
        state.degrees = (be.driven() ? be.outputSpin : be.inputSpin).degrees(partialTick);
        state.run = null;
        BlockPos link = be.link();
        if (link != null && !be.driven()) {
            BlockPos d = link.subtract(be.getBlockPos());
            Direction dir = Direction.getNearest(d, null);
            if (dir != null && dir.getAxis() != state.axle.getAxis()) {
                Vector3f a = Direction.get(Direction.AxisDirection.POSITIVE, state.axle.getAxis()).step();
                Vector3f along = dir.step();
                Vector3f across = new Vector3f(a).cross(along);
                state.run = new Quaternionf().setFromNormalized(new Matrix3f(a, along, across));
                state.length = d.distManhattan(BlockPos.ZERO);
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        Direction axis = Direction.get(Direction.AxisDirection.POSITIVE, state.axle.getAxis());
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(axis.getRotation());
        pose.mulPose(Axis.YP.rotationDegrees(state.degrees));
        draw(wheel, wheelTexture(state.kind), pose, out, state);
        for (Direction face : new Direction[] {state.axle, state.back ? state.axle.getOpposite() : null}) {
            if (face == null) {
                continue;
            }
            pose.pushPose();
            if (face != axis) {
                pose.mulPose(Axis.XP.rotationDegrees(180));
            }
            draw(hub, AXLE, pose, out, state);
            pose.popPose();
        }
        pose.popPose();
        if (state.run == null) {
            return;
        }
        for (float side : new float[] {-RUN_OFFSET, RUN_OFFSET}) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(state.run);
            pose.translate(0, 0, side);
            pose.scale(1, state.length, 1);
            draw(strap, strapTexture(state.kind), pose, out, state);
            pose.popPose();
        }
    }

    private static void draw(Model.Simple model, Identifier texture, PoseStack pose, SubmitNodeCollector out,
            State state) {
        out.submitModel(model, Unit.INSTANCE, pose, texture, state.lightCoords, OverlayTexture.NO_OVERLAY, 0,
                state.breakProgress);
    }

    @Override
    public AABB getRenderBoundingBox(PulleyBlockEntity be) {
        BlockPos link = be.link();
        return link == null ? new AABB(be.getBlockPos()) : AABB.encapsulatingFullBlocks(be.getBlockPos(), link);
    }
}
