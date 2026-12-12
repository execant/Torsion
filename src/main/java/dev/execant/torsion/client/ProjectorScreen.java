/*
 * Projector screen: three rows of slides, the first framed as the one
 * on the wall
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.decor.ProjectorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ProjectorScreen extends MachineScreen<ProjectorMenu> {
    private static final int FRAME = 0xFFE0B040;

    public ProjectorScreen(ProjectorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int fx = x + ProjectorMenu.LEFT - 2;
        int fy = y + ProjectorMenu.TOP - 2;
        bevel(g, fx, fy, 20, 20, FRAME, FRAME);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (hoveredSlot != null && hoveredSlot.index == 0 && !hoveredSlot.hasItem()) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.projector.shown"), mx, my);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY - 1, INK, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INK, false);
    }
}
