/*
 * Grinder screen: input, output and how far the rollers are through it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.GrinderBlockEntity;
import dev.execant.torsion.processing.GrinderMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GrinderScreen extends MachineScreen<GrinderMenu> {
    private static final int LUBRICANT_X = 155;
    private static final int TOP = 17;
    private static final int HEIGHT = 32;

    public GrinderScreen(GrinderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + GrinderMenu.INPUT_X - 1, y + GrinderMenu.SLOT_Y - 1);
        slotWell(g, x + GrinderMenu.OUTPUT_X - 1, y + GrinderMenu.SLOT_Y - 1);
        arrow(g, x + 82, y + GrinderMenu.SLOT_Y, menu.progress(), Math.max(1, menu.needed()));
        slotWell(g, x + GrinderMenu.BUCKET_X - 1, y + GrinderMenu.BUCKET_Y - 1);
        gauge(g, x + LUBRICANT_X, y + TOP, 10, HEIGHT, menu.lubricant(), GrinderBlockEntity.LUBRICANT_CAPACITY,
                0xFF8A6A20, 0xFFE8C860);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(LUBRICANT_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.grinder.lubricant",
                    String.format("%,d", menu.lubricant()),
                    String.format("%,d", GrinderBlockEntity.LUBRICANT_CAPACITY)), mx, my);
        }
    }
}
