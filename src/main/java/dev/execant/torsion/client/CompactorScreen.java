/*
 * Compactor screen: inputs, output, progress, pressure and temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.CompactorBlockEntity;
import dev.execant.torsion.processing.CompactorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class CompactorScreen extends MachineScreen<CompactorMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int PRESSURE_X = 140;
    private static final int TEMPERATURE_X = 156;

    public CompactorScreen(CompactorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < CompactorBlockEntity.INPUTS; i++) {
            slotWell(g, x + CompactorMenu.GRID_X - 1 + i % 2 * 18, y + CompactorMenu.GRID_Y - 1 + i / 2 * 18);
        }
        slotWell(g, x + CompactorMenu.OUTPUT_X - 1, y + CompactorMenu.OUTPUT_Y - 1);
        arrow(g, x + 86, y + CompactorMenu.OUTPUT_Y, menu.get(CompactorBlockEntity.PROGRESS),
                Math.max(1, menu.get(CompactorBlockEntity.NEEDED)));
        gauge(g, x + PRESSURE_X, y + TOP, 10, HEIGHT, menu.get(CompactorBlockEntity.PRESSURE),
                CompactorBlockEntity.MAX_PRESSURE / 10, 0xFF606A78, 0xFFB8C4D4);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT, menu.get(CompactorBlockEntity.TEMPERATURE),
                CompactorBlockEntity.MAX_TEMPERATURE, 0xFFE0A030, 0xFFD03020);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(PRESSURE_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fractionator.pressure",
                    String.format("%,d", 10 * menu.get(CompactorBlockEntity.PRESSURE)),
                    String.format("%,d", CompactorBlockEntity.MAX_PRESSURE)), mx, my);
        } else if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.temperature",
                    menu.get(CompactorBlockEntity.TEMPERATURE), CompactorBlockEntity.MAX_TEMPERATURE), mx, my);
        }
    }
}
