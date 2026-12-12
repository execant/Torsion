/*
 * Dynamo block: shaft power in at the back, Forge Energy out of the face
 * it was set against
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.convert;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class DynamoBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<DynamoBlock> CODEC = simpleCodec(DynamoBlock::new);
    /** The face energy goes out of; the shaft comes in opposite it. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public DynamoBlock(Properties props) {
        super(props, TorsionBlockEntities.DYNAMO);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /* Set against the end of a shaft, it takes the shaft at its back */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace());
    }

    @Override
    public BlockState turned(BlockState state) {
        Direction[] all = Direction.values();
        return state.setValue(FACING, all[(state.getValue(FACING).ordinal() + 1) % all.length]);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
