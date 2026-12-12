/*
 * Draws what a pipe holds, seen through the windows in its walls
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.execant.torsion.piping.FluidPipeBlockEntity;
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
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

final class PipeRenderer implements BlockEntityRenderer<FluidPipeBlockEntity, PipeRenderer.State> {
    /* Just inside the walls, which run from 5 to 11 pixels */
    private static final float LO = 5.25F / 16;
    private static final float HI = 10.75F / 16;

    static final class State extends BlockEntityRenderState {
        @Nullable TextureAtlasSprite sprite;
        int color;
        int light;
        int joined;
    }

    PipeRenderer(BlockEntityRendererProvider.Context ctx) {
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FluidPipeBlockEntity be, State state, float partialTick, Vec3 camera,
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
        state.color = model.fluidTintSource() == null ? -1
                : ARGB.opaque(model.fluidTintSource().colorInWorld(fluid, block, mc.level, be.getBlockPos()));
        state.light = be.fluid().getFluidType().getLightLevel() > 0 ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
        state.joined = 0;
        for (Direction d : Direction.values()) {
            if (block.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d))) {
                state.joined |= 1 << d.get3DDataValue();
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        TextureAtlasSprite sprite = state.sprite;
        if (sprite == null) {
            return;
        }
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucent(sprite.atlasLocation()), (p, buf) -> {
            float[] lo = {LO, LO, LO};
            float[] hi = {HI, HI, HI};
            for (Direction d : Direction.values()) {
                if (!joined(state, d)) {
                    FluidBox.face(buf, p, sprite, state.color, state.light, lo, hi, d);
                    continue;
                }
                int k = d.getAxis().ordinal();
                float[] from = lo.clone();
                float[] to = hi.clone();
                from[k] = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? HI : 0;
                to[k] = d.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : LO;
                for (Direction side : Direction.values()) {
                    if (side.getAxis() != d.getAxis()) {
                        FluidBox.face(buf, p, sprite, state.color, state.light, from, to, side);
                    }
                }
            }
        });
    }

    private static boolean joined(State state, Direction d) {
        return (state.joined & 1 << d.get3DDataValue()) != 0;
    }
}
