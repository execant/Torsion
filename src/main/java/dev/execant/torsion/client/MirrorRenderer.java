/*
 * Solar mirror renderer: the pane on its post, turned the way the mirror
 * faces, cracked once broken
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.solar.MirrorBlockEntity;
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

final class MirrorRenderer implements BlockEntityRenderer<MirrorBlockEntity, MirrorRenderer.State> {
    static final ModelLayerLocation PANE = new ModelLayerLocation(Torsion.id("solar_mirror_pane"), "main");
    private static final Identifier WHOLE = Torsion.id("textures/entity/solar_mirror.png");
    private static final Identifier BROKEN = Torsion.id("textures/entity/solar_mirror_broken.png");
    /* The pane turns about the top of the post */
    private static final double PIVOT = 7 / 16.0;

    static final class State extends BlockEntityRenderState {
        final Quaternionf turn = new Quaternionf();
        boolean broken;
    }

    private final Model.Simple pane;

    MirrorRenderer(BlockEntityRendererProvider.Context ctx) {
        pane = new Model.Simple(ctx.bakeLayer(PANE), RenderTypes::entitySolid);
    }

    /* Glass on the upper face, the frame below and round the edge */
    static LayerDefinition pane() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("pane", CubeListBuilder.create().addBox(-8, -1, -8, 16, 2, 16),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(MirrorBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        Vector3f n = be.normal(partialTick);
        state.turn.rotationTo(0, 1, 0, n.x, n.y, n.z);
        state.broken = be.broken();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, PIVOT, 0.5);
        pose.mulPose(state.turn);
        out.submitModel(pane, Unit.INSTANCE, pose, state.broken ? BROKEN : WHOLE, state.lightCoords,
                OverlayTexture.NO_OVERLAY, 0, state.breakProgress);
        pose.popPose();
    }
}
