/*
 * Landmine screen: the coil, and what each empty slot takes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.LandmineBlockEntity;
import dev.execant.torsion.defence.LandmineMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class LandmineScreen extends MachineScreen<LandmineMenu> {
    public LandmineScreen(LandmineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (hoveredSlot == null || hoveredSlot.hasItem() || hoveredSlot.index >= LandmineBlockEntity.SIZE) {
            return;
        }
        String key = hoveredSlot.index == 0 ? "coil" : hoveredSlot.index < LandmineBlockEntity.MODIFIERS
                ? "powder" : "modifier";
        g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.landmine." + key), mx, my);
    }
}
