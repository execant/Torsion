/*
 * Rock melter screen: what it melts, its melt and its temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.RockMelterBlockEntity;
import dev.execant.torsion.processing.RockMelterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class RockMelterScreen extends MachineScreen<RockMelterMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 140;
    private static final int TEMPERATURE_X = 156;

    public RockMelterScreen(RockMelterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < RockMelterBlockEntity.SLOTS; i++) {
            slotWell(g, x + RockMelterMenu.GRID_X - 1 + i % 3 * 18, y + RockMelterMenu.GRID_Y - 1 + i / 3 * 18);
        }
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(RockMelterBlockEntity.AMOUNT),
                RockMelterBlockEntity.CAPACITY, 0xFFB03010, 0xFFF09030);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT, menu.get(RockMelterBlockEntity.TEMPERATURE),
                RockMelterBlockEntity.MAX_TEMPERATURE, 0xFFE0A030, 0xFFD03020);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.rock_melter.melt",
                    String.format("%,d", menu.get(RockMelterBlockEntity.AMOUNT)),
                    String.format("%,d", RockMelterBlockEntity.CAPACITY)), mx, my);
        } else if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.temperature",
                    menu.get(RockMelterBlockEntity.TEMPERATURE), RockMelterBlockEntity.MAX_TEMPERATURE), mx, my);
        }
    }
}
