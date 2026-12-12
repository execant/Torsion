/*
 * Magnetizer screen: the core, its charge and what the machine waits for
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.MagnetizerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class MagnetizerScreen extends MachineScreen<MagnetizerMenu> {
    public MagnetizerScreen(MagnetizerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + MagnetizerMenu.SLOT_X - 1, y + MagnetizerMenu.SLOT_Y - 1);
        gauge(g, x + 104, y + 18, 6, 26, menu.progress(), Math.max(1, menu.needed()), 0xFF8A2020, 0xFFE06060);
        g.text(font, Component.translatable("gui.torsion.magnetizer.core", menu.core()), x + 8, y + 46, INK, false);
        g.text(font, Component.translatable("gui.torsion.magnetizer." + menu.state()), x + 8, y + 58, INK, false);
    }
}
