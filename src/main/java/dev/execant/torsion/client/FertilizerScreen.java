/*
 * Fertilizer screen: its bone meal or compost, its reach and its water
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.farming.FertilizerBlockEntity;
import dev.execant.torsion.farming.FertilizerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class FertilizerScreen extends MachineScreen<FertilizerMenu> {
    private static final int WATER_X = 152;
    private static final int TOP = 17;
    private static final int HEIGHT = 54;

    public FertilizerScreen(FertilizerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        gauge(g, x + WATER_X, y + TOP, 10, HEIGHT, menu.get(FertilizerBlockEntity.WATER),
                FertilizerBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        Component reach = Component.translatable("gui.torsion.fertilizer.range", menu.get(FertilizerBlockEntity.RANGE));
        g.text(font, reach, x + imageWidth - 8 - font.width(reach), y + 6, INK, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(WATER_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.water",
                    String.format("%,d", menu.get(FertilizerBlockEntity.WATER)),
                    String.format("%,d", FertilizerBlockEntity.CAPACITY)), mx, my);
        }
    }
}
