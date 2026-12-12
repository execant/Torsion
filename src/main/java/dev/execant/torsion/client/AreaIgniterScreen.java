/*
 * Area igniter screen: a thermometer over its fuel
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.world.AreaIgniterBlockEntity;
import dev.execant.torsion.world.AreaIgniterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class AreaIgniterScreen extends MachineScreen<AreaIgniterMenu> {
    public AreaIgniterScreen(AreaIgniterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int t = Math.max(menu.temperature(), 0);
        bevel(g, x + 8, y + 18, 160, 10, SHADOW, LIGHT);
        g.fill(x + 9, y + 19, x + 9 + 158 * t / AreaIgniterBlockEntity.MAX_TEMPERATURE, y + 27, 0xFFE0602A);
        g.text(font, Component.translatable("gui.torsion.area_igniter.temperature", menu.temperature()),
                x + 100, y + 6, INK, false);
    }
}
