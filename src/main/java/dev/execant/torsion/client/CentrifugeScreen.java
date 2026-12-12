/*
 * Centrifuge screen: input, progress, nine outputs and the tank
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.CentrifugeBlockEntity;
import dev.execant.torsion.processing.CentrifugeMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class CentrifugeScreen extends MachineScreen<CentrifugeMenu> {
    private static final int TANK_X = 152;
    private static final int TOP = 17;
    private static final int HEIGHT = 52;

    public CentrifugeScreen(CentrifugeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + CentrifugeMenu.INPUT_X - 1, y + CentrifugeMenu.INPUT_Y - 1);
        for (int i = 0; i < 9; i++) {
            slotWell(g, x + CentrifugeMenu.GRID_X - 1 + i % 3 * 18, y + CentrifugeMenu.GRID_Y - 1 + i / 3 * 18);
        }
        arrow(g, x + 50, y + CentrifugeMenu.INPUT_Y, menu.get(CentrifugeBlockEntity.PROGRESS),
                Math.max(1, menu.get(CentrifugeBlockEntity.NEEDED)));
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(CentrifugeBlockEntity.AMOUNT),
                CentrifugeBlockEntity.CAPACITY, 0xFF8A6A20, 0xFFE8C860);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.grinder.lubricant",
                    String.format("%,d", menu.get(CentrifugeBlockEntity.AMOUNT)),
                    String.format("%,d", CentrifugeBlockEntity.CAPACITY)), mx, my);
        }
    }
}
