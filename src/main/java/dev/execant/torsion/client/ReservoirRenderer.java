/*
 * Draws the surface of whatever a reservoir holds, at its level
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.execant.torsion.piping.ReservoirBlock;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;

final class ReservoirRenderer implements BlockEntityRenderer<ReservoirBlockEntity, ReservoirRenderer.State> {
    private static final float WALL = 1F / 16;

    static final class State extends BlockEntityRenderState {
        @Nullable TextureAtlasSprite sprite;
        int color;
        int light;
        float height;
        float x0;
        float x1;
        float z0;
        float z1;
    }

    ReservoirRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ReservoirBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.sprite = null;
        Minecraft mc = Minecraft.getInstance();
        if (be.amount() == 0 || mc.level == null) {
            return;
        }
        FluidState fluid = be.fluid().defaultFluidState();
        FluidModel model = mc.getModelManager().getFluidStateModelSet().get(fluid);
        BlockState block = be.getBlockState();
        state.sprite = model.stillMaterial().sprite();
        state.color = model.fluidTintSource() == null ? -1
                : ARGB.opaque(model.fluidTintSource().colorInWorld(fluid, block, mc.level, be.getBlockPos()));
        state.light = be.fluid().getFluidType().getLightLevel() > 0 ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
        state.height = WALL + 13 * WALL * be.amount() / ReservoirBlockEntity.CAPACITY;
        state.x0 = joined(block, Direction.WEST) ? 0 : WALL;
        state.x1 = joined(block, Direction.EAST) ? 1 : 1 - WALL;
        state.z0 = joined(block, Direction.NORTH) ? 0 : WALL;
        state.z1 = joined(block, Direction.SOUTH) ? 1 : 1 - WALL;
    }

    private static boolean joined(BlockState block, Direction side) {
        return block.getValue(ReservoirBlock.JOINED.get(side));
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        TextureAtlasSprite sprite = state.sprite;
        if (sprite == null) {
            return;
        }
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(sprite.atlasLocation()), (p, buf) -> {
            corner(buf, p, state, sprite, state.x0, state.z0);
            corner(buf, p, state, sprite, state.x0, state.z1);
            corner(buf, p, state, sprite, state.x1, state.z1);
            corner(buf, p, state, sprite, state.x1, state.z0);
        });
    }

    private static void corner(VertexConsumer buf, PoseStack.Pose p, State state, TextureAtlasSprite sprite, float x,
            float z) {
        buf.addVertex(p, x, state.height, z).setColor(state.color).setUv(sprite.getU(x), sprite.getV(z))
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(state.light).setNormal(p, 0, 1, 0);
    }
}
