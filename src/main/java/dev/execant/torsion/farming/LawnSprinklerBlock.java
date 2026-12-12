/*
 * Lawn sprinkler block: a turning head on a stand over a water pipe
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class LawnSprinklerBlock extends BaseEntityBlock {
    public static final MapCodec<LawnSprinklerBlock> CODEC = simpleCodec(LawnSprinklerBlock::new);

    /* A base plate on the pipe, a stand, and the head with its arms on top */
    private static final VoxelShape SHAPE = Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(7, 2, 7, 9, 10, 9),
            Block.box(2, 10, 7, 14, 12, 9), Block.box(7, 10, 2, 9, 12, 14));

    public LawnSprinklerBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<LawnSprinklerBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LawnSprinklerBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != TorsionBlockEntities.LAWN_SPRINKLER.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<LawnSprinklerBlockEntity>)
                        LawnSprinklerBlockEntity::serverTick;
    }
}
