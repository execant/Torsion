/*
 * Fan block: an impeller in a wooden housing, blowing toward the face it
 * points to
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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
import net.minecraft.world.phys.BlockHitResult;

public final class FanBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<FanBlock> CODEC = simpleCodec(FanBlock::new);

    /** Where it blows; its shaft is on the face opposite. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    public FanBlock(Properties props) {
        super(props, TorsionBlockEntities.FAN);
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
        return defaultBlockState().setValue(FACING, ctx.getNearestLookingDirection());
    }

    @Override
    public BlockState turned(BlockState state) {
        Direction d = state.getValue(FACING);
        return state.setValue(FACING, Direction.from3DDataValue(d.get3DDataValue() + 1));
    }

    /* A diffuser fitted to its mouth spreads the blast three blocks wide */
    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(TorsionItems.DIFFUSER.get()) || !(level.getBlockEntity(pos) instanceof FanBlockEntity be)
                || be.wide()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            be.fitDiffuser();
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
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
