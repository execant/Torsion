/*
 * Sorting machine screen: a filter row for each side, marked with that
 * side's colour on the block
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.logistics.SortingBlockEntity;
import dev.execant.torsion.logistics.SortingMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SortingScreen extends MachineScreen<SortingMenu> {
    /** Row colours, matching the bands on the block's faces. */
    static final int[] ROWS = {0xFFC0392B, 0xFF27AE60, 0xFF2E6FD0};

    public SortingScreen(SortingMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 182);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int r = 0; r < ROWS.length; r++) {
            int top = y + SortingMenu.TOP + r * 22 + 17;
            g.fill(x + 8, top, x + 8 + SortingBlockEntity.ROW * 18, top + 2, ROWS[r]);
        }
    }
}
