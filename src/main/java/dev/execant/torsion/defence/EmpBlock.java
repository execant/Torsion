/*
 * EMP block: driven from below; used, it looks for its marks again
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import com.mojang.serialization.MapCodec;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class EmpBlock extends DriveBlock {
    public static final MapCodec<EmpBlock> CODEC = simpleCodec(EmpBlock::new);
    private static final VoxelShape SHAPE = Block.column(16, 0, 8);

    public EmpBlock(Properties props) {
        super(props, TorsionBlockEntities.EMP);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof EmpBlockEntity be) {
            be.relist();
            player.sendOverlayMessage(be.spent() ? Component.translatable("message.torsion.emp.spent")
                    : Component.translatable("message.torsion.emp.charge",
                            Math.min(100, be.energy() * 100 / EmpBlockEntity.FIRES_AT)));
        }
        return InteractionResult.SUCCESS;
    }
}
