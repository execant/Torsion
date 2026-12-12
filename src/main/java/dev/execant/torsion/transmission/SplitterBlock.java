/*
 * Splitter: shares one input between two outputs, or merges two inputs
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import com.mojang.serialization.MapCodec;
import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public final class SplitterBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<SplitterBlock> CODEC = simpleCodec(SplitterBlock::new);

    /** The in-line output; the in-line input is opposite. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The side branch, at a right angle to FACING: an output when splitting, an input when merging. */
    public static final EnumProperty<Direction> BEND =
            EnumProperty.create("bend", Direction.class, Direction.Plane.HORIZONTAL);
    public static final BooleanProperty SPLIT = BooleanProperty.create("split");

    public SplitterBlock(Properties props) {
        super(props, TorsionBlockEntities.SPLITTER);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(BEND, Direction.EAST).setValue(SPLIT, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BEND, SPLIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction out = outputToward(ctx, false);
        return defaultBlockState().setValue(FACING, out).setValue(BEND, out.getClockWise());
    }

    /* Eight orientations: each output with the branch on its right, then on its left */
    @Override
    public BlockState turned(BlockState state) {
        Direction out = state.getValue(FACING);
        if (state.getValue(BEND) == out.getClockWise()) {
            return state.setValue(BEND, out.getCounterClockWise());
        }
        Direction next = out.getClockWise();
        return state.setValue(FACING, next).setValue(BEND, next.getClockWise());
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        boolean split = !state.getValue(SPLIT);
        level.setBlockAndUpdate(pos, state.setValue(SPLIT, split));
        return Component.translatable(split ? "message.torsion.splitter.split" : "message.torsion.splitter.merge");
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(TorsionItems.part(GearPart.UNIT_2, ShaftMaterial.BEDROCK))
                || !(level.getBlockEntity(pos) instanceof SplitterBlockEntity be) || be.bedrock()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            be.fitBedrockGears();
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof SplitterBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)))
                .setValue(BEND, rot.rotate(state.getValue(BEND)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(BEND, mirror.mirror(state.getValue(BEND)));
    }
}
