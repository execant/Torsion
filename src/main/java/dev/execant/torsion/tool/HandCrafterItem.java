/*
 * Hand crafter: a crafting table carried in the hand
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public final class HandCrafterItem extends Item {
    public HandCrafterItem(Properties p) {
        super(p.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (!level.isClientSide()) {
            p.openMenu(new SimpleMenuProvider((id, inv, who) -> new Menu(id, inv,
                    ContainerLevelAccess.create(level, who.blockPosition())), getName(p.getItemInHand(hand))));
        }
        return InteractionResult.SUCCESS;
    }

    /*
     * A crafting table's menu bound to where its holder stood, which works the grid and empties it back
     * into the inventory on close as a table's does, but needs no table there to stay open
     */
    private static final class Menu extends CraftingMenu {
        Menu(int id, Inventory inv, ContainerLevelAccess access) {
            super(id, inv, access);
        }

        @Override
        public boolean stillValid(Player p) {
            return p.isAlive();
        }
    }
}
