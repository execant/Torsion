/*
 * Cave scanner block: each use moves the scan four blocks the way the
 * user looks, or back the other way when sneaking
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class CaveScannerBlock extends DriveBlock {
    public static final MapCodec<CaveScannerBlock> CODEC = simpleCodec(CaveScannerBlock::new);

    public CaveScannerBlock(Properties props) {
        super(props, TorsionBlockEntities.CAVE_SCANNER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof CaveScannerBlockEntity be) {
            Direction look = Direction.orderedByNearest(player)[0];
            be.move(player.isShiftKeyDown() ? look.getOpposite() : look);
            player.sendOverlayMessage(Component.translatable("message.torsion.cave_scanner.source",
                    be.source().toShortString()));
        }
        return InteractionResult.SUCCESS;
    }
}
