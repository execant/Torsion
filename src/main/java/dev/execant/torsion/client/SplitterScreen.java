/*
 * Splitter screen: nine buttons for the share of torque on each output
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.transmission.SplitterBlockEntity;
import dev.execant.torsion.transmission.SplitterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SplitterScreen extends MachineScreen<SplitterMenu> {
    public SplitterScreen(SplitterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 132);
    }

    static Component label(int ratio) {
        if (ratio == 1) {
            return Component.translatable("gui.torsion.splitter.even");
        }
        int n = Math.abs(ratio);
        return ratio > 0 ? Component.translatable("gui.torsion.splitter.inline", n - 1)
                : Component.translatable("gui.torsion.splitter.bend", n - 1);
    }

    /* In-line shares on the left, branch shares on the right, even below */
    @Override
    protected void init() {
        super.init();
        int[] ratios = SplitterBlockEntity.RATIOS;
        for (int i = 0; i < ratios.length; i++) {
            int id = i;
            int col = ratios[i] > 0 ? 0 : 1;
            int row = ratios[i] == 1 ? 4 : col == 0 ? i : ratios.length - 1 - i;
            int x = ratios[i] == 1 ? leftPos + 52 : leftPos + 8 + col * 88;
            Button b = Button.builder(label(ratios[i]),
                            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(x, topPos + 16 + row * 20, 72, 18).build();
            addRenderableWidget(b);
        }
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        Component now = Component.translatable("gui.torsion.splitter.current", label(menu.ratio()));
        g.text(font, now, x + (imageWidth - font.width(now)) / 2, y + imageHeight - 12, INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
