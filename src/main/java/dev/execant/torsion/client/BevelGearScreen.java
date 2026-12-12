/*
 * Bevel gear screen: a column of input sides and one of output sides,
 * the outputs that do not turn from the input greyed out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.BevelGearMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BevelGearScreen extends MachineScreen<BevelGearMenu> {
    private static final int[] COLUMNS = {16, 96};
    private static final int HEADER = 20;
    private static final int TOP = 32;
    private static final int ROW = 20;
    private static final int W = 64;
    private static final int H = 18;
    private static final int SELECTED = 0xFF9FC79A;
    private static final int FADED = 0xFF6A6E76;

    public BevelGearScreen(BevelGearMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, TOP + 6 * ROW + 6);
    }

    private boolean selected(int column, Direction d) {
        return d == (column == 0 ? menu.input() : menu.output());
    }

    private boolean open(int column, Direction d) {
        return column == 0 || BevelGearBlock.turns(menu.input(), d);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int c = 0; c < COLUMNS.length; c++) {
            for (Direction d : Direction.values()) {
                int bx = x + COLUMNS[c];
                int by = y + TOP + d.ordinal() * ROW;
                if (selected(c, d)) {
                    g.fill(bx, by, bx + W, by + H, SELECTED);
                    bevel(g, bx, by, W, H, SHADOW, LIGHT);
                } else if (open(c, d)) {
                    bevel(g, bx, by, W, H, LIGHT, SHADOW);
                } else {
                    g.fill(bx, by, bx + W, by + H, WELL);
                }
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        String[] heads = {"gui.torsion.bevel_gears.input", "gui.torsion.bevel_gears.output"};
        for (int c = 0; c < COLUMNS.length; c++) {
            g.text(font, Component.translatable(heads[c]), COLUMNS[c], HEADER, INK, false);
            for (Direction d : Direction.values()) {
                Component name = PowerGaugeItem.side(d);
                int tx = COLUMNS[c] + (W - font.width(name)) / 2;
                g.text(font, name, tx, TOP + d.ordinal() * ROW + 5, open(c, d) ? INK : FADED, false);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (int c = 0; c < COLUMNS.length; c++) {
            for (Direction d : Direction.values()) {
                if (open(c, d) && isHovering(COLUMNS[c], TOP + d.ordinal() * ROW, W, H, event.x(), event.y())) {
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                            c * BevelGearMenu.OUTPUTS + d.ordinal());
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
