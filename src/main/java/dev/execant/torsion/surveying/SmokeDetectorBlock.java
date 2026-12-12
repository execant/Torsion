/*
 * Smoke detector block: a flat disc hung from the top of its space, run
 * off a tension coil, that gives a redstone signal while it sounds
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.machine.SpringBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SmokeDetectorBlock extends SpringBlock {
    public static final MapCodec<SmokeDetectorBlock> CODEC = simpleCodec(SmokeDetectorBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 14, 3, 13, 16, 13);

    public SmokeDetectorBlock(Properties props) {
        super(props, TorsionBlockEntities.SMOKE_DETECTOR);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof SmokeDetectorBlockEntity be && be.alarm() ? 15 : 0;
    }
}
