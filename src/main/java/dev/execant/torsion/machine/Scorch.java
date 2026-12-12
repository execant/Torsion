/*
 * What great heat does to the blocks it reaches
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class Scorch {
    private static final int BOILING = 100;
    /* Wood, wool and the like catch fire */
    private static final int KINDLING = 300;

    private Scorch() {
    }

    /** Heats the block at {@code pos} to {@code celsius}: ice and snow melt, water boils, fuel burns. */
    public static void heat(ServerLevel level, BlockPos pos, int celsius) {
        if (celsius <= 0) {
            return;
        }
        BlockState s = level.getBlockState(pos);
        if (s.is(BlockTags.ICE)) {
            level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
        } else if (s.is(BlockTags.SNOW)) {
            level.removeBlock(pos, false);
        } else if (celsius >= BOILING && s.getBlock() instanceof LiquidBlock && s.getFluidState().is(FluidTags.WATER)) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2.6F);
        } else if (celsius >= KINDLING && s.isFlammable(level, pos, Direction.UP)) {
            ignite(level, pos);
        }
    }

    /** Cools the block at {@code pos} to {@code celsius}: still water freezes below 0. */
    public static void chill(ServerLevel level, BlockPos pos, int celsius) {
        if (celsius < 0 && level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos).isSource()) {
            level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
        }
    }

    private static void ignite(ServerLevel level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            if (level.getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(level, p, d.getOpposite())) {
                level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
                return;
            }
        }
    }
}
