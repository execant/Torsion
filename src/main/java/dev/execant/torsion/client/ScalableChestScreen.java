/*
 * Scalable chest screen: the page shown, its place among the pages and
 * buttons to turn them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.logistics.ScalableChestMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ScalableChestScreen extends MachineScreen<ScalableChestMenu> {
    public ScalableChestScreen(ScalableChestMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, ScalableChestMenu.INVENTORY_Y + 82);
    }

    private void turn(int button) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(ScalableChestMenu.PREVIOUS_BUTTON))
                .bounds(leftPos + 116, topPos + 4, 12, 12).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(ScalableChestMenu.NEXT_BUTTON))
                .bounds(leftPos + 158, topPos + 4, 12, 12).build());
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        String page = (menu.page() + 1) + "/" + menu.pages();
        g.text(font, page, x + 143 - font.width(page) / 2, y + 6, INK, false);
        for (int i = 0; i < ScalableChestMenu.PAGE_SLOTS; i++) {
            if (menu.page() * ScalableChestMenu.PAGE_SLOTS + i >= menu.slots()) {
                int sx = x + 7 + i % 9 * 18;
                int sy = y + 17 + i / 9 * 18;
                g.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
            }
        }
    }
}
