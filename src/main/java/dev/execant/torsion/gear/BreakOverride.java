/*
 * Tools that break some blocks their own way, in place of the usual break
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public interface BreakOverride {
    /** Breaks {@code state} its own way and returns true, or returns false for the usual break. */
    boolean breakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool);

    static void onBreak(BreakBlockEvent event) {
        ItemStack tool = event.getPlayer().getMainHandItem();
        if (tool.getItem() instanceof BreakOverride o && event.getLevel() instanceof ServerLevel level
                && o.breakBlock(level, event.getPos(), event.getState(), event.getPlayer(), tool)) {
            event.setCanceled(true);
            /* The block has changed already, and that change reaches the client on its own */
            event.setNotifyClient(false);
        }
    }
}
