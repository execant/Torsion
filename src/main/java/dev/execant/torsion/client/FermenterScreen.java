/*
 * Fermenter screen: culture and feed, the product, water and temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.FermenterBlockEntity;
import dev.execant.torsion.processing.FermenterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class FermenterScreen extends MachineScreen<FermenterMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int WATER_X = 140;
    private static final int TEMPERATURE_X = 156;

    public FermenterScreen(FermenterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + FermenterMenu.INPUT_X - 1, y + FermenterMenu.CULTURE_Y - 1);
        slotWell(g, x + FermenterMenu.INPUT_X - 1, y + FermenterMenu.FEED_Y - 1);
        slotWell(g, x + FermenterMenu.OUTPUT_X - 1, y + FermenterMenu.OUTPUT_Y - 1);
        arrow(g, x + 70, y + FermenterMenu.OUTPUT_Y, menu.get(FermenterBlockEntity.PROGRESS),
                Math.max(1, menu.get(FermenterBlockEntity.NEEDED)));
        gauge(g, x + WATER_X, y + TOP, 10, HEIGHT, menu.get(FermenterBlockEntity.WATER),
                FermenterBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT, menu.get(FermenterBlockEntity.TEMPERATURE),
                FermenterBlockEntity.MAX_TEMPERATURE, 0xFFE0A030, 0xFFD03020);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(WATER_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.water",
                    String.format("%,d", menu.get(FermenterBlockEntity.WATER)),
                    String.format("%,d", FermenterBlockEntity.CAPACITY)), mx, my);
        } else if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.temperature",
                    menu.get(FermenterBlockEntity.TEMPERATURE), FermenterBlockEntity.MAX_TEMPERATURE), mx, my);
        }
    }
}
