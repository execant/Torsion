/*
 * A machine that takes an upgrade item used on it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

public interface Upgradeable {
    /** Fits {@code upgrade}; false if it takes no such upgrade or has it already. */
    boolean upgrade(ServerLevel level, ItemStack upgrade);

    /** Drops a fitted upgrade where its machine was broken. */
    static void drop(Level level, BlockPos pos, ItemLike upgrade) {
        Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, new ItemStack(upgrade));
    }
}
