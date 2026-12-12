/*
 * Filling station screen: its slots and tank
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.piping.FillingStationMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class FillingStationScreen extends MachineScreen<FillingStationMenu> {
    private static final int TANK_X = 8;
    private static final int TOP = 17;
    private static final int HEIGHT = 52;

    public FillingStationScreen(FillingStationMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        arrow(g, x + 65, y + 35, 0, 1);
        arrow(g, x + 113, y + 35, 0, 1);
        gauge(g, x + TANK_X, y + TOP, 12, HEIGHT, menu.amount(), FillingStationBlockEntity.CAPACITY,
                0xFFB0742A, 0xFFE8B45E);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 12, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fluid",
                    String.format("%,d", menu.amount()),
                    String.format("%,d", FillingStationBlockEntity.CAPACITY)), mx, my);
        }
    }
}
