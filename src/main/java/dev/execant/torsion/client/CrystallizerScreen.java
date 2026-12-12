/*
 * Crystallizer screen: its fluid, its temperature against the freezing
 * point, what it froze and its dry ice
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.CrystallizerBlockEntity;
import dev.execant.torsion.processing.CrystallizerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class CrystallizerScreen extends MachineScreen<CrystallizerMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 30;

    public CrystallizerScreen(CrystallizerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + CrystallizerMenu.OUTPUT_X - 1, y + CrystallizerMenu.OUTPUT_Y - 1);
        slotWell(g, x + CrystallizerMenu.COOLANT_X - 1, y + CrystallizerMenu.COOLANT_Y - 1);
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(CrystallizerBlockEntity.AMOUNT),
                CrystallizerBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        arrow(g, x + 60, y + CrystallizerMenu.OUTPUT_Y, menu.get(CrystallizerBlockEntity.PROGRESS),
                Math.max(1, menu.get(CrystallizerBlockEntity.NEEDED)));
        g.text(font, Component.translatable("gui.torsion.crystallizer.temperature",
                menu.get(CrystallizerBlockEntity.TEMPERATURE), menu.get(CrystallizerBlockEntity.FREEZES)),
                x + 46, y + 18, INK, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.rock_melter.melt",
                    String.format("%,d", menu.get(CrystallizerBlockEntity.AMOUNT)),
                    String.format("%,d", CrystallizerBlockEntity.CAPACITY)), mx, my);
        }
    }
}
