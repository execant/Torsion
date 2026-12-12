/*
 * Mirror block: breaks when something heavy lands on it, and is mended
 * with a mirror
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.solar;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MirrorBlock extends BaseEntityBlock {
    public static final MapCodec<MirrorBlock> CODEC = simpleCodec(MirrorBlock::new);
    private static final VoxelShape SHAPE = Block.column(16, 0, 8);
    /* A fall from this high breaks it, under anything as big as a person */
    private static final double BREAKING_FALL = 0.5;
    private static final float BREAKING_SIZE = 0.5F;

    public MirrorBlock(Properties props) {
        super(props);
    }

    @Override
    protected MapCodec<MirrorBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, double fallDistance) {
        if (level instanceof ServerLevel server && fallDistance > BREAKING_FALL && entity instanceof LivingEntity
                && entity.getBbWidth() * entity.getBbHeight() >= BREAKING_SIZE
                && level.getBlockEntity(pos) instanceof MirrorBlockEntity be && !be.broken()) {
            be.setBroken(true);
            level.playSound(null, pos, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1, 1);
            entity.hurtServer(server, level.damageSources().cactus(), 1);
        }
        super.fallOn(level, state, pos, entity, fallDistance);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(TorsionItems.MIRROR.get()) || !(level.getBlockEntity(pos) instanceof MirrorBlockEntity be)
                || !be.broken()) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            be.setBroken(false);
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MirrorBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() ? createTickerHelper(type, TorsionBlockEntities.MIRROR.get(),
                MirrorBlockEntity::clientTick) : null;
    }
}
