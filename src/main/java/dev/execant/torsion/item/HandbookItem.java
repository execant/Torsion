/*
 * Handbook: opens the book of chapters on Torsion's blocks and items
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import dev.execant.torsion.client.HandbookScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class HandbookItem extends Item {
    public HandbookItem(Properties props) {
        super(props);
    }

    /* The screen class loads only on the client, where this branch runs */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) {
            HandbookScreen.open();
        }
        return InteractionResult.SUCCESS;
    }
}
