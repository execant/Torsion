/*
 * CCTV renderer: the camera head on its mount, turned and tilted the way
 * the camera looks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.surveying.CctvBlockEntity;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.phys.Vec3;

final class CctvRenderer implements BlockEntityRenderer<CctvBlockEntity, CctvRenderer.State> {
    static final ModelLayerLocation HEAD = new ModelLayerLocation(Torsion.id("cctv_head"), "main");
    private static final Identifier TEXTURE = ShaftModels.texture(ShaftMaterial.STEEL);
    /* Height of the head's pivot, at the top of the mount's post */
    private static final double PIVOT = 9 / 16.0;

    static final class State extends BlockEntityRenderState {
        float yaw;
        float pitch;
    }

    private final Model.Simple head;

    CctvRenderer(BlockEntityRendererProvider.Context ctx) {
        head = new Model.Simple(ctx.bakeLayer(HEAD), RenderTypes::entitySolid);
    }

    /* A body five pixels square and eight long, its lens a pixel proud of the front */
    static LayerDefinition head() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .addBox(-2.5F, -2.5F, -4, 5, 5, 8)
                .texOffs(0, 16).addBox(-1.5F, -1.5F, 4, 3, 3, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(CctvBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.yaw = be.yaw();
        state.pitch = be.pitch();
    }

    /* Entity yaw turns south towards west; the model's front is south */
    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, PIVOT, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-state.yaw));
        pose.mulPose(Axis.XP.rotationDegrees(state.pitch));
        out.submitModel(head, Unit.INSTANCE, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0,
                state.breakProgress);
        pose.popPose();
    }
}
