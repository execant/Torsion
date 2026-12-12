/*
 * Drying bed screen: its fluid, how far it has dried and what it left
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.DryingBedBlockEntity;
import dev.execant.torsion.processing.DryingBedMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class DryingBedScreen extends MachineScreen<DryingBedMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 30;

    public DryingBedScreen(DryingBedMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + DryingBedMenu.OUTPUT_X - 1, y + DryingBedMenu.OUTPUT_Y - 1);
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(DryingBedBlockEntity.AMOUNT),
                DryingBedBlockEntity.CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        arrow(g, x + 60, y + DryingBedMenu.OUTPUT_Y, menu.get(DryingBedBlockEntity.PROGRESS),
                DryingBedBlockEntity.DRYING_TICKS);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fluid",
                    String.format("%,d", menu.get(DryingBedBlockEntity.AMOUNT)),
                    String.format("%,d", DryingBedBlockEntity.CAPACITY)), mx, my);
        }
    }
}
