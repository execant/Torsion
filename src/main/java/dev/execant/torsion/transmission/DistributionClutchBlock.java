/*
 * Distribution clutch: hands set torques to its side outputs, the rest in line
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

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
import org.jspecify.annotations.Nullable;

public final class DistributionClutchBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<DistributionClutchBlock> CODEC = simpleCodec(DistributionClutchBlock::new);

    /** The input face; the in-line output is opposite. */
    public static final EnumProperty<Direction> INPUT = BlockStateProperties.HORIZONTAL_FACING;

    public DistributionClutchBlock(Properties props) {
        super(props, TorsionBlockEntities.DISTRIBUTION_CLUTCH);
        registerDefaultState(stateDefinition.any().setValue(INPUT, Direction.SOUTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INPUT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(INPUT, outputToward(ctx, false).getOpposite());
    }

    @Override
    public BlockState turned(BlockState state) {
        return state.setValue(INPUT, state.getValue(INPUT).getClockWise());
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof DistributionClutchBlockEntity be)) {
            return null;
        }
        be.toggleRedstone();
        return Component.translatable(be.redstone()
                ? "message.torsion.distribution_clutch.redstone" : "message.torsion.distribution_clutch.screen");
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DistributionClutchBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(INPUT, rot.rotate(state.getValue(INPUT)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(INPUT, mirror.mirror(state.getValue(INPUT)));
    }
}
