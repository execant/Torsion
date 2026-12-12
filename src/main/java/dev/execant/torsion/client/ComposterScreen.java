/*
 * Composter screen: matter and yeast, the compost and its temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.farming.ComposterBlockEntity;
import dev.execant.torsion.farming.ComposterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ComposterScreen extends MachineScreen<ComposterMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TEMPERATURE_X = 156;
    /* Top of the temperature gauge */
    private static final int HOTTEST = 100;

    public ComposterScreen(ComposterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + ComposterMenu.INPUT_X - 1, y + ComposterMenu.CULTURE_Y - 1);
        slotWell(g, x + ComposterMenu.INPUT_X - 1, y + ComposterMenu.FEED_Y - 1);
        slotWell(g, x + ComposterMenu.OUTPUT_X - 1, y + ComposterMenu.OUTPUT_Y - 1);
        arrow(g, x + 70, y + ComposterMenu.OUTPUT_Y, menu.get(ComposterBlockEntity.PROGRESS),
                ComposterBlockEntity.BATCH);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT,
                Math.clamp(menu.get(ComposterBlockEntity.TEMPERATURE), 0, HOTTEST), HOTTEST, 0xFFE0A030,
                0xFFD03020);
        int t = y + TOP + HEIGHT - HEIGHT * ComposterBlockEntity.MOST / HOTTEST;
        g.fill(x + TEMPERATURE_X - 2, t, x + TEMPERATURE_X, t + 1, INK);
        t = y + TOP + HEIGHT - HEIGHT * ComposterBlockEntity.LEAST / HOTTEST;
        g.fill(x + TEMPERATURE_X - 2, t, x + TEMPERATURE_X, t + 1, INK);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.composter.temperature",
                    menu.get(ComposterBlockEntity.TEMPERATURE), ComposterBlockEntity.LEAST,
                    ComposterBlockEntity.MOST), mx, my);
        }
    }
}
