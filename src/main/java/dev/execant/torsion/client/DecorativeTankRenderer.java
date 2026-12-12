/*
 * Fills a decorative tank with its fluid, running on into the tanks
 * beside it that hold the same
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.execant.torsion.decor.DecorativeTankBlock;
import dev.execant.torsion.decor.DecorativeTankBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

final class DecorativeTankRenderer
        implements BlockEntityRenderer<DecorativeTankBlockEntity, DecorativeTankRenderer.State> {
    /* Half a pixel inside the glass */
    private static final float INSET = 0.5F / 16;

    static final class State extends BlockEntityRenderState {
        @Nullable TextureAtlasSprite sprite;
        int color;
        int light;
        /* Faces running on into a tank of the same fluid, as direction bits */
        int open;
    }

    DecorativeTankRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(DecorativeTankBlockEntity be, State state, float partialTick, Vec3 camera,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(be, state, partialTick, camera, breakProgress);
        state.sprite = null;
        Minecraft mc = Minecraft.getInstance();
        if (be.fluid() == Fluids.EMPTY || mc.level == null) {
            return;
        }
        FluidState fluid = be.fluid().defaultFluidState();
        FluidModel model = mc.getModelManager().getFluidStateModelSet().get(fluid);
        BlockState block = be.getBlockState();
        state.sprite = model.stillMaterial().sprite();
        state.color = block.getValue(DecorativeTankBlock.UNTINTED) || model.fluidTintSource() == null ? -1
                : ARGB.opaque(model.fluidTintSource().colorInWorld(fluid, block, mc.level, be.getBlockPos()));
        state.light = block.getValue(DecorativeTankBlock.GLOWING) || be.fluid().getFluidType().getLightLevel() > 0
                ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
        state.open = 0;
        for (Direction d : Direction.values()) {
            if (block.getValue(DecorativeTankBlock.JOINED.get(d))
                    && mc.level.getBlockEntity(be.getBlockPos().relative(d)) instanceof DecorativeTankBlockEntity n
                    && n.fluid().isSame(be.fluid())) {
                state.open |= 1 << d.get3DDataValue();
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        TextureAtlasSprite sprite = state.sprite;
        if (sprite == null) {
            return;
        }
        float[] lo = new float[3];
        float[] hi = new float[3];
        for (Direction.Axis axis : Direction.Axis.values()) {
            int k = axis.ordinal();
            lo[k] = open(state, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE)) ? 0 : INSET;
            hi[k] = open(state, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)) ? 1 : 1 - INSET;
        }
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(sprite.atlasLocation()), (p, buf) -> {
            for (Direction d : Direction.values()) {
                if (!open(state, d)) {
                    FluidBox.face(buf, p, sprite, state.color, state.light, lo, hi, d);
                }
            }
        });
    }

    private static boolean open(State state, Direction d) {
        return (state.open & 1 << d.get3DDataValue()) != 0;
    }
}
