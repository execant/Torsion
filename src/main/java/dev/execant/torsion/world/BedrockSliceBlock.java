/*
 * Bedrock slice: bedrock a breaker has started on, worn away a sixteenth
 * at a time from the side the breaker works from
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class BedrockSliceBlock extends Block {
    public static final MapCodec<BedrockSliceBlock> CODEC = simpleCodec(BedrockSliceBlock::new);

    /** The side it is worn from. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Sixteenths worn away. */
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 15);

    public BedrockSliceBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(STAGE, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        int s = state.getValue(STAGE);
        int t = 16 - s;
        return switch (state.getValue(FACING)) {
            case DOWN -> box(0, s, 0, 16, 16, 16);
            case UP -> box(0, 0, 0, 16, t, 16);
            case NORTH -> box(0, 0, s, 16, 16, 16);
            case SOUTH -> box(0, 0, 0, 16, 16, t);
            case WEST -> box(s, 0, 0, 16, 16, 16);
            case EAST -> box(0, 0, 0, t, 16, 16);
        };
    }
}
