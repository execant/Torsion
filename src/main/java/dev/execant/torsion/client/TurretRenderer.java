/*
 * Turret renderer: the gun's head and barrel turned the way it aims,
 * with the laser gun's beam out of its barrel while lit, the gatling
 * gun's ring of barrels turning as fast as they spin, the
 * anti-aircraft gun's long twin barrels, the railgun's two rails and
 * the flame turret's wide nozzle
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.defence.AntiAircraftGunBlockEntity;
import dev.execant.torsion.defence.FlameTurretBlockEntity;
import dev.execant.torsion.defence.GatlingGunBlockEntity;
import dev.execant.torsion.defence.LaserGunBlockEntity;
import dev.execant.torsion.defence.RailgunBlockEntity;
import dev.execant.torsion.defence.TurretBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class TurretRenderer<T extends TurretBlockEntity> implements BlockEntityRenderer<T, TurretRenderer.State> {
    static final ModelLayerLocation HEAD = new ModelLayerLocation(Torsion.id("turret_head"), "main");
    static final ModelLayerLocation GATLING_HEAD = new ModelLayerLocation(Torsion.id("gatling_head"), "main");
    static final ModelLayerLocation GATLING_BARRELS = new ModelLayerLocation(Torsion.id("gatling_barrels"), "main");
    static final ModelLayerLocation TWIN_HEAD = new ModelLayerLocation(Torsion.id("twin_head"), "main");
    static final ModelLayerLocation RAIL_HEAD = new ModelLayerLocation(Torsion.id("rail_head"), "main");
    static final ModelLayerLocation NOZZLE_HEAD = new ModelLayerLocation(Torsion.id("nozzle_head"), "main");
    private static final int BARRELS = 6;
    private static final Identifier TEXTURE = ShaftModels.texture(ShaftMaterial.STEEL);
    private static final int VIEW = 256;

    static final class State extends BlockEntityRenderState {
        float yaw;
        float pitch;
        boolean hanging;
        int beam;
        boolean gatling;
        boolean twin;
        boolean rail;
        boolean nozzle;
        float turned;
    }

    private final Model.Simple head;
    private final Model.Simple gatlingHead;
    private final Model.Simple barrels;
    private final Model.Simple twinHead;
    private final Model.Simple railHead;
    private final Model.Simple nozzleHead;

    TurretRenderer(BlockEntityRendererProvider.Context ctx) {
        head = new Model.Simple(ctx.bakeLayer(HEAD), RenderTypes::entitySolid);
        gatlingHead = new Model.Simple(ctx.bakeLayer(GATLING_HEAD), RenderTypes::entitySolid);
        barrels = new Model.Simple(ctx.bakeLayer(GATLING_BARRELS), RenderTypes::entitySolid);
        twinHead = new Model.Simple(ctx.bakeLayer(TWIN_HEAD), RenderTypes::entitySolid);
        railHead = new Model.Simple(ctx.bakeLayer(RAIL_HEAD), RenderTypes::entitySolid);
        nozzleHead = new Model.Simple(ctx.bakeLayer(NOZZLE_HEAD), RenderTypes::entitySolid);
    }

    /* A head six pixels across, its barrel running ten pixels out along its front */
    static LayerDefinition head() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .addBox(-3, -3, -3, 6, 6, 6)
                .texOffs(0, 16).addBox(-1, -1, 3, 2, 2, 7), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /* The same head with a collar in front for the barrels to turn in */
    static LayerDefinition gatlingHead() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .addBox(-3, -3, -3, 6, 6, 6)
                .texOffs(0, 16).addBox(-2, -2, 3, 4, 4, 1), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /* Six thin barrels round the aim, held by a band halfway out */
    static LayerDefinition gatlingBarrels() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder parts = CubeListBuilder.create().texOffs(0, 16).addBox(-2, -2, 7, 4, 4, 1);
        for (int i = 0; i < BARRELS; i++) {
            double a = Math.toRadians(360.0 * i / BARRELS);
            parts.texOffs(20, 16).addBox((float) (1.5 * Math.cos(a)) - 0.5F, (float) (1.5 * Math.sin(a)) - 0.5F, 4,
                    1, 1, 8);
        }
        mesh.getRoot().addOrReplaceChild("part", parts, PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /* The head with two barrels side by side, fourteen pixels long */
    static LayerDefinition twinHead() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .addBox(-3, -3, -3, 6, 6, 6)
                .texOffs(0, 16).addBox(-2.5F, -1, 3, 2, 2, 11)
                .texOffs(0, 16).addBox(0.5F, -1, 3, 2, 2, 11), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /* The head with two flat rails, one above the other, a pixel apart and sixteen long */
    static LayerDefinition railHead() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .addBox(-3, -3, -3, 6, 6, 6)
                .texOffs(0, 16).addBox(-1.5F, 0.5F, 3, 3, 1, 13)
                .texOffs(0, 16).addBox(-1.5F, -1.5F, 3, 3, 1, 13), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    /* The head with a short barrel flaring into a wide nozzle */
    static LayerDefinition nozzleHead() {
        MeshDefinition mesh = new MeshDefinition();
        mesh.getRoot().addOrReplaceChild("part", CubeListBuilder.create()
                .addBox(-3, -3, -3, 6, 6, 6)
                .texOffs(0, 16).addBox(-1, -1, 3, 2, 2, 4)
                .texOffs(0, 16).addBox(-2, -2, 7, 4, 4, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.yaw = be.yaw();
        state.pitch = be.pitch();
        state.hanging = be.hanging();
        state.beam = be instanceof LaserGunBlockEntity laser ? laser.beam() : 0;
        state.gatling = be instanceof GatlingGunBlockEntity;
        state.twin = be instanceof AntiAircraftGunBlockEntity;
        state.rail = be instanceof RailgunBlockEntity;
        state.nozzle = be instanceof FlameTurretBlockEntity;
        state.turned = be instanceof GatlingGunBlockEntity gun ? gun.turned(partialTick) : 0;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        pose.pushPose();
        pose.translate(0.5, state.hanging ? 0.25 : 0.75, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(state.yaw));
        pose.mulPose(Axis.XP.rotationDegrees(-state.pitch));
        Model.Simple model = state.gatling ? gatlingHead : state.twin ? twinHead : state.rail ? railHead
                : state.nozzle ? nozzleHead : head;
        out.submitModel(model, Unit.INSTANCE, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0,
                state.breakProgress);
        if (state.gatling) {
            pose.pushPose();
            pose.mulPose(Axis.ZP.rotationDegrees(state.turned));
            out.submitModel(barrels, Unit.INSTANCE, pose, TEXTURE, state.lightCoords, OverlayTexture.NO_OVERLAY, 0,
                    state.breakProgress);
            pose.popPose();
        }
        if (state.beam > 0) {
            BeamRenderer.submitBeam(pose, out, new Vec3(0, 0, 10 / 16.0), new Vec3(0, 0, state.beam));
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
    public AABB getRenderBoundingBox(T be) {
        return new AABB(be.getBlockPos()).inflate(be instanceof LaserGunBlockEntity laser ? laser.beam() : 1);
    }
}
