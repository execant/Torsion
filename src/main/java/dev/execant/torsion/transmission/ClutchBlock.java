/*
 * Redstone-controlled clutch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public final class ClutchBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<ClutchBlock> CODEC = simpleCodec(ClutchBlock::new);

    /** Output face; the input is opposite. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public ClutchBlock(Properties props) {
        super(props, TorsionBlockEntities.CLUTCH);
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

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, outputToward(ctx, true));
    }

    @Override
    public BlockState turned(BlockState state) {
        Direction[] all = Direction.values();
        return state.setValue(FACING, all[(state.getValue(FACING).ordinal() + 1) % all.length]);
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof ClutchBlockEntity clutch)) {
            return null;
        }
        clutch.invert();
        return Component.translatable(clutch.inverted()
                ? "message.torsion.clutch.engaged_unpowered" : "message.torsion.clutch.engaged_powered");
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
