/*
 * Obsidian maker screen: lava, water and temperature beside what it made
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.ObsidianMakerBlockEntity;
import dev.execant.torsion.processing.ObsidianMakerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ObsidianMakerScreen extends MachineScreen<ObsidianMakerMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int LAVA_X = 10;
    private static final int WATER_X = 26;
    private static final int TEMPERATURE_X = 156;

    public ObsidianMakerScreen(ObsidianMakerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < ObsidianMakerBlockEntity.SLOTS; i++) {
            slotWell(g, x + ObsidianMakerMenu.GRID_X - 1 + i % 3 * 18, y + ObsidianMakerMenu.GRID_Y - 1 + i / 3 * 18);
        }
        gauge(g, x + LAVA_X, y + TOP, 10, HEIGHT, menu.get(ObsidianMakerBlockEntity.LAVA),
                ObsidianMakerBlockEntity.CAPACITY / 10, 0xFFB03010, 0xFFF09030);
        gauge(g, x + WATER_X, y + TOP, 10, HEIGHT, menu.get(ObsidianMakerBlockEntity.WATER),
                ObsidianMakerBlockEntity.CAPACITY / 10, 0xFF2B4FC4, 0xFF6F95F2);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT, menu.get(ObsidianMakerBlockEntity.TEMPERATURE),
                ObsidianMakerBlockEntity.MAX_TEMPERATURE, 0xFFE0A030, 0xFFD03020);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        Component tip = null;
        if (isHovering(LAVA_X, TOP, 10, HEIGHT, mx, my)) {
            tip = Component.translatable("gui.torsion.obsidian_maker.lava",
                    String.format("%,d", 10 * menu.get(ObsidianMakerBlockEntity.LAVA)),
                    String.format("%,d", ObsidianMakerBlockEntity.CAPACITY));
        } else if (isHovering(WATER_X, TOP, 10, HEIGHT, mx, my)) {
            tip = Component.translatable("gui.torsion.engine.water",
                    String.format("%,d", 10 * menu.get(ObsidianMakerBlockEntity.WATER)),
                    String.format("%,d", ObsidianMakerBlockEntity.CAPACITY));
        } else if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            tip = Component.translatable("gui.torsion.engine.temperature",
                    menu.get(ObsidianMakerBlockEntity.TEMPERATURE), ObsidianMakerBlockEntity.MAX_TEMPERATURE);
        }
        if (tip != null) {
            g.setTooltipForNextFrame(font, tip, mx, my);
        }
    }
}
