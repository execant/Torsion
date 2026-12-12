/*
 * Borer screen: the face as a grid of cells to cut, switches for the
 * drops and for starting over, and what the face ahead needs
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.world.BorerBlockEntity;
import dev.execant.torsion.world.BorerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BorerScreen extends MachineScreen<BorerMenu> {
    private static final int GRID_X = 8;
    private static final int GRID_Y = 18;

    public BorerScreen(BorerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, BorerMenu.HEIGHT);
        for (int j = 0; j < BorerBlockEntity.ROWS; j++) {
            for (int i = 0; i < BorerBlockEntity.COLUMNS; i++) {
                int column = i;
                int row = j;
                addToggle(new Toggle(GRID_X + 18 * i, GRID_Y + 18 * j, BorerBlockEntity.COLUMNS * j + i,
                        ItemStack.EMPTY, () -> menu.cuts(column, row),
                        () -> Component.translatable("gui.torsion.borer.cell")));
            }
        }
        addToggle(new Toggle(150, GRID_Y, BorerBlockEntity.DROPS, new ItemStack(Items.CHEST), menu::keeps,
                () -> Component.translatable(menu.keeps() ? "gui.torsion.borer.keep" : "gui.torsion.borer.void")));
        addToggle(new Toggle(150, GRID_Y + 22, BorerBlockEntity.RESET, new ItemStack(Items.COMPASS), () -> false,
                () -> Component.translatable("gui.torsion.borer.reset")));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        Component status = menu.jammed() ? Component.translatable("gui.torsion.borer.jammed")
                : Component.translatable("gui.torsion.borer.needs", Units.si(menu.power(), "W"), menu.torque());
        g.text(font, status, x + 8, y + GRID_Y + 18 * BorerBlockEntity.ROWS + 4, menu.jammed() ? 0xFFB03A2E : INK,
                false);
    }
}
