/*
 * Hydrator block: a tub sunk among the farmland it waters
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public final class HydratorBlock extends BaseEntityBlock {
    public static final MapCodec<HydratorBlock> CODEC = simpleCodec(HydratorBlock::new);

    public HydratorBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<HydratorBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new HydratorBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != TorsionBlockEntities.HYDRATOR.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<HydratorBlockEntity>) HydratorBlockEntity::serverTick;
    }
}
