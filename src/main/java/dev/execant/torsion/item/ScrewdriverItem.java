/*
 * Screwdriver: turns machines, or switches their mode when sneaking
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import dev.execant.torsion.client.IoOverlay;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public final class ScrewdriverItem extends Item {
    public ScrewdriverItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof Adjustable target)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            IoOverlay.flash(pos);
            return InteractionResult.SUCCESS;
        }
        Player player = ctx.getPlayer();
        Component said = player != null && player.isSecondaryUseActive() ? target.switchMode(level, pos, state)
                : target.turn(level, pos, state);
        if (said != null && player != null) {
            player.sendOverlayMessage(said);
        }
        return InteractionResult.SUCCESS;
    }
}
