/*
 * Aerosolizer block: nine potion chambers and a blower, driven from any
 * side
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class AerosolizerBlock extends DriveBlock {
    public static final MapCodec<AerosolizerBlock> CODEC = simpleCodec(AerosolizerBlock::new);

    public AerosolizerBlock(Properties props) {
        super(props, TorsionBlockEntities.AEROSOLIZER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AerosolizerBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof AerosolizerBlockEntity be ? be.signal() : 0;
    }
}
