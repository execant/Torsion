/*
 * Extractor screen: four stages side by side, each with its progress,
 * the bonus flakes and the water
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.ExtractorBlockEntity;
import dev.execant.torsion.processing.ExtractorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ExtractorScreen extends MachineScreen<ExtractorMenu> {
    private static final int WATER_X = 152;
    private static final int TOP = 17;
    private static final int HEIGHT = 30;

    public ExtractorScreen(ExtractorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < ExtractorBlockEntity.STAGES; i++) {
            int cx = x + ExtractorMenu.COLUMN_X + i * ExtractorMenu.COLUMN_STEP;
            slotWell(g, cx - 1, y + ExtractorMenu.INPUT_Y - 1);
            slotWell(g, cx - 1, y + ExtractorMenu.OUTPUT_Y - 1);
            gauge(g, cx + 5, y + 37, 6, 14, menu.get(i), Math.max(1, menu.get(ExtractorBlockEntity.STAGES + i)),
                    0xFF8A6A20, 0xFFE8C860);
        }
        slotWell(g, x + ExtractorMenu.BONUS_X - 1, y + ExtractorMenu.BONUS_Y - 1);
        gauge(g, x + WATER_X, y + TOP, 10, HEIGHT, menu.get(ExtractorBlockEntity.WATER),
                ExtractorBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(WATER_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.water",
                    String.format("%,d", menu.get(ExtractorBlockEntity.WATER)),
                    String.format("%,d", ExtractorBlockEntity.CAPACITY)), mx, my);
        }
    }
}
