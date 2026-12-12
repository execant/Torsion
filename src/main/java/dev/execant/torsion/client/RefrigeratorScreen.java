/*
 * Refrigerator screen: ice, dry ice, progress and the liquid nitrogen
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.RefrigeratorBlockEntity;
import dev.execant.torsion.processing.RefrigeratorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class RefrigeratorScreen extends MachineScreen<RefrigeratorMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int TANK_X = 152;

    public RefrigeratorScreen(RefrigeratorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + RefrigeratorMenu.ICE_X - 1, y + RefrigeratorMenu.SLOT_Y - 1);
        slotWell(g, x + RefrigeratorMenu.DRY_ICE_X - 1, y + RefrigeratorMenu.SLOT_Y - 1);
        arrow(g, x + 80, y + RefrigeratorMenu.SLOT_Y, menu.get(RefrigeratorBlockEntity.PROGRESS),
                Math.max(1, menu.get(RefrigeratorBlockEntity.NEEDED)));
        gauge(g, x + TANK_X, y + TOP, 10, HEIGHT, menu.get(RefrigeratorBlockEntity.NITROGEN),
                RefrigeratorBlockEntity.CAPACITY, 0xFF7FB8D8, 0xFFD6ECF6);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.refrigerator.nitrogen",
                    String.format("%,d", menu.get(RefrigeratorBlockEntity.NITROGEN)),
                    String.format("%,d", RefrigeratorBlockEntity.CAPACITY)), mx, my);
        }
    }
}
