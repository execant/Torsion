/*
 * Drop processor screen: the block, its drops and what is waiting
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.DropProcessorBlockEntity;
import dev.execant.torsion.processing.DropProcessorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class DropProcessorScreen extends MachineScreen<DropProcessorMenu> {
    public DropProcessorScreen(DropProcessorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + DropProcessorMenu.INPUT_X - 1, y + DropProcessorMenu.SLOT_Y - 1);
        slotWell(g, x + DropProcessorMenu.OUTPUT_X - 1, y + DropProcessorMenu.SLOT_Y - 1);
        arrow(g, x + 80, y + DropProcessorMenu.SLOT_Y, menu.get(DropProcessorBlockEntity.PROGRESS),
                Math.max(1, menu.get(DropProcessorBlockEntity.NEEDED)));
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        super.extractLabels(g, mx, my);
        int waiting = menu.get(DropProcessorBlockEntity.WAITING);
        if (waiting > 0) {
            g.text(font, Component.translatable("gui.torsion.drop_processor.waiting", waiting),
                    DropProcessorMenu.OUTPUT_X - 6, DropProcessorMenu.SLOT_Y + 22, INK, false);
        }
    }
}
