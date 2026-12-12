/*
 * Anti-aircraft gun screen: its store of scrap above the player's inventory
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.AntiAircraftGunMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class AntiAircraftGunScreen extends MachineScreen<AntiAircraftGunMenu> {
    public AntiAircraftGunScreen(AntiAircraftGunMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
    }
}
