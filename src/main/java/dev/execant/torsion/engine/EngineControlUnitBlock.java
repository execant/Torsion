/*
 * Engine control unit block: sits under the engine it controls
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

public final class EngineControlUnitBlock extends BaseEntityBlock {
    public static final MapCodec<EngineControlUnitBlock> CODEC = simpleCodec(EngineControlUnitBlock::new);

    public EngineControlUnitBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<EngineControlUnitBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof EngineControlUnitBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    /* Which fuel its pipes carry depends on the engine above; let them look again */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour,
            @Nullable Orientation orientation, boolean moved) {
        level.updateNeighborsAt(pos, this);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EngineControlUnitBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != TorsionBlockEntities.ENGINE_CONTROL_UNIT.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<EngineControlUnitBlockEntity>)
                        EngineControlUnitBlockEntity::serverTick;
    }
}
