/*
 * Grindstone screen: the tool, how far through a point it is and the water
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.GrindstoneBlockEntity;
import dev.execant.torsion.processing.GrindstoneMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GrindstoneScreen extends MachineScreen<GrindstoneMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 30;

    public GrindstoneScreen(GrindstoneMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + GrindstoneMenu.TOOL_X - 1, y + GrindstoneMenu.TOOL_Y - 1);
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(GrindstoneBlockEntity.WATER),
                GrindstoneBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        arrow(g, x + 50, y + GrindstoneMenu.TOOL_Y, menu.get(GrindstoneBlockEntity.PROGRESS),
                Math.max(1, menu.get(GrindstoneBlockEntity.NEEDED)));
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.water",
                    String.format("%,d", menu.get(GrindstoneBlockEntity.WATER)),
                    String.format("%,d", GrindstoneBlockEntity.CAPACITY)), mx, my);
        }
    }
}
