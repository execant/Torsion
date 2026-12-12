/*
 * Light path: the cells a lamp lights ahead of it, kept lit while it runs
 * and taken up when it goes out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

final class LightPath {
    static final BlockState LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, LightBlock.MAX_LEVEL);

    private final List<BlockPos> cells = new ArrayList<>();

    /* Light a lamp may have laid, which it may take up again */
    private static boolean laid(BlockState s) {
        return s.getBlock() instanceof LightBeamBlock || s.is(Blocks.LIGHT)
                && s.getValue(LightBlock.LEVEL) == LightBlock.MAX_LEVEL;
    }

    /** Takes in {@code p} if it is open to light now. */
    void offer(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || laid(s)) {
            cells.add(p.immutable());
        }
    }

    /** Lights the cells still open; those built over since are left alone. */
    void lay(Level level, BlockState light) {
        for (BlockPos p : cells) {
            if (level.getBlockState(p).isAir()) {
                level.setBlock(p, light, Block.UPDATE_ALL);
            }
        }
    }

    void clear(Level level) {
        for (BlockPos p : cells) {
            if (laid(level.getBlockState(p))) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        cells.clear();
    }

    void save(ValueOutput out) {
        out.store("lit", BlockPos.CODEC.listOf(), cells);
    }

    void load(ValueInput in) {
        cells.clear();
        in.read("lit", BlockPos.CODEC.listOf()).ifPresent(cells::addAll);
    }
}
