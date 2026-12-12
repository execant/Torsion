/*
 * Aggregator screen: the water it holds, its rate and its temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.AggregatorBlockEntity;
import dev.execant.torsion.processing.AggregatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class AggregatorScreen extends MachineScreen<AggregatorMenu> {
    private static final int TOP = 18;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 152;

    public AggregatorScreen(AggregatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 80);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(AggregatorBlockEntity.WATER),
                AggregatorBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        g.text(font, Component.translatable("gui.torsion.aggregator.rate", menu.get(AggregatorBlockEntity.RATE)),
                8, TOP + 6, INK, false);
        g.text(font, Component.translatable("gui.torsion.aggregator.temperature",
                menu.get(AggregatorBlockEntity.TEMPERATURE)), 8, TOP + 20, INK, false);
        g.text(font, Component.translatable("gui.torsion.aggregator.water",
                String.format("%,d", menu.get(AggregatorBlockEntity.WATER))), 8, TOP + 34, INK, false);
    }
}
