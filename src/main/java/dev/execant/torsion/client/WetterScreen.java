/*
 * Wetter screen: the item, how far it has soaked and the fluid
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.WetterBlockEntity;
import dev.execant.torsion.processing.WetterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class WetterScreen extends MachineScreen<WetterMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 30;

    public WetterScreen(WetterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + WetterMenu.ITEM_X - 1, y + WetterMenu.ITEM_Y - 1);
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(WetterBlockEntity.AMOUNT),
                WetterBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        arrow(g, x + 50, y + WetterMenu.ITEM_Y, menu.get(WetterBlockEntity.PROGRESS),
                Math.max(1, menu.get(WetterBlockEntity.NEEDED)));
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fluid",
                    String.format("%,d", menu.get(WetterBlockEntity.AMOUNT)),
                    String.format("%,d", WetterBlockEntity.CAPACITY)), mx, my);
        }
    }
}
