/*
 * Vacuum screen: its slots, the experience it keeps and a button to let
 * that out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.logistics.VacuumMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class VacuumScreen extends MachineScreen<VacuumMenu> {
    public VacuumScreen(VacuumMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, VacuumMenu.INVENTORY_Y + 82);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.torsion.vacuum.release"),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, VacuumMenu.RELEASE_BUTTON))
                .bounds(leftPos + imageWidth - 1, topPos + 32, 43, 20).build());
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        Component xp = Component.translatable("gui.torsion.vacuum.experience", menu.experience());
        g.text(font, xp, x + imageWidth - 8 - font.width(xp), y + 6, INK, false);
    }
}
