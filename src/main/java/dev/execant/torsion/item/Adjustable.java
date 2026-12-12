/*
 * Blocks the screwdriver can turn or switch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public interface Adjustable {
    /** The next orientation in this block's cycle. */
    BlockState turned(BlockState state);

    /** Turn the block where it stands and name its new aim; by default sets {@link #turned}. */
    default @Nullable Component turn(Level level, BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, turned(state));
        return null;
    }

    /** Switch the block's mode and name the new one; null if it has none. */
    default @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        return null;
    }
}
