/*
 * Railgun screen: its store of rounds above the player's inventory
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.RailgunMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class RailgunScreen extends MachineScreen<RailgunMenu> {
    public RailgunScreen(RailgunMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 222);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
    }
}
