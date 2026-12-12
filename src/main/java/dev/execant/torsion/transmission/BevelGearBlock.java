/*
 * Bevel gears: a 1:1 right-angle turn between any two adjacent faces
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
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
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

public final class BevelGearBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<BevelGearBlock> CODEC = simpleCodec(BevelGearBlock::new);

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Direction> INPUT = EnumProperty.create("input", Direction.class);

    public BevelGearBlock(Properties props) {
        super(props, TorsionBlockEntities.BEVEL_GEARS);
        registerDefaultState(stateDefinition.any().setValue(INPUT, Direction.SOUTH).setValue(FACING, Direction.EAST));
    }

    /** Whether power can turn from {@code in} to {@code out}: they lie on different axes. */
    public static boolean turns(Direction in, Direction out) {
        return in.getAxis() != out.getAxis();
    }

    private static Direction firstOutput(Direction in, Direction preferred) {
        if (turns(in, preferred)) {
            return preferred;
        }
        return in.getAxis().isVertical() ? Direction.NORTH : Direction.UP;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, INPUT);
    }

    /* Input faces the block that was clicked; output goes toward the player when it can */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction in = ctx.getClickedFace().getOpposite();
        return defaultBlockState().setValue(INPUT, in).setValue(FACING, firstOutput(in, outputToward(ctx, true)));
    }

    /* Steps through the four outputs of the current input */
    @Override
    public BlockState turned(BlockState state) {
        Direction in = state.getValue(INPUT);
        Direction out = state.getValue(FACING);
        Direction[] all = Direction.values();
        do {
            out = all[(out.ordinal() + 1) % all.length];
        } while (!turns(in, out));
        return state.setValue(FACING, out);
    }

    /** Taking power in on {@code in}, keeping its output where it still turns from there. */
    public static BlockState withInput(BlockState state, Direction in) {
        return state.setValue(INPUT, in).setValue(FACING, firstOutput(in, state.getValue(FACING)));
    }

    /** Giving power out on {@code out}, if it turns from the input; else unchanged. */
    public static BlockState withOutput(BlockState state, Direction out) {
        return turns(state.getValue(INPUT), out) ? state.setValue(FACING, out) : state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BevelGearBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        Direction[] all = Direction.values();
        Direction in = all[(state.getValue(INPUT).ordinal() + 1) % all.length];
        Direction out = firstOutput(in, state.getValue(FACING));
        level.setBlockAndUpdate(pos, state.setValue(INPUT, in).setValue(FACING, out));
        return Component.translatable("message.torsion.bevel_gears.input", in.getName(), out.getName());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)))
                .setValue(INPUT, rot.rotate(state.getValue(INPUT)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
                .setValue(INPUT, mirror.mirror(state.getValue(INPUT)));
    }
}
