/*
 * Spared players screen: a button for each name, eight at a time, that
 * lets that player off the turret's list
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import dev.execant.torsion.defence.SparedPlayersMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SparedPlayersScreen extends MachineScreen<SparedPlayersMenu> {
    private static final int ROWS = 8;
    private static final int TOP = 18;

    private int offset;

    public SparedPlayersScreen(SparedPlayersMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 196, TOP + ROWS * 20 + 6);
    }

    @Override
    protected void init() {
        super.init();
        List<String> names = menu.names();
        offset = Math.clamp(offset, 0, Math.max(0, names.size() - ROWS));
        for (int i = 0; i < Math.min(ROWS, names.size() - offset); i++) {
            int index = offset + i;
            addRenderableWidget(Button.builder(Component.literal(names.get(index)), b -> forgive(index))
                    .bounds(leftPos + 8, topPos + TOP + i * 20, 156, 18).build());
        }
        addRenderableWidget(Button.builder(Component.literal("^"), b -> scroll(-1))
                .bounds(leftPos + 170, topPos + TOP, 18, 18).build()).active = offset > 0;
        addRenderableWidget(Button.builder(Component.literal("v"), b -> scroll(1))
                .bounds(leftPos + 170, topPos + TOP + (ROWS - 1) * 20, 18, 18).build()).active =
                offset + ROWS < names.size();
    }

    private void forgive(int index) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, index);
        menu.clickMenuButton(minecraft.player, index);
        rebuildWidgets();
    }

    private void scroll(int by) {
        offset += by;
        rebuildWidgets();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (dy != 0) {
            scroll(dy > 0 ? -1 : 1);
        }
        return true;
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        if (menu.names().isEmpty()) {
            g.text(font, Component.translatable("gui.torsion.spared_players.none"), x + 8, y + TOP + 5, INK, false);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, font.plainSubstrByWidth(title.getString(), imageWidth - 2 * titleLabelX), titleLabelX,
                titleLabelY, INK, false);
    }
}
