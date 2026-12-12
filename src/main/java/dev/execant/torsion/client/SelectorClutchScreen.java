/*
 * Selector clutch screen: the output face for each of the sixteen
 * redstone levels
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.List;

import dev.execant.torsion.transmission.SelectorClutchBlockEntity;
import dev.execant.torsion.transmission.SelectorClutchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class SelectorClutchScreen extends MachineScreen<SelectorClutchMenu> {
    private final List<Button> buttons = new ArrayList<>();

    public SelectorClutchScreen(SelectorClutchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 196);
    }

    private Component label(int level) {
        return Component.translatable("gui.torsion.selector_clutch.level", level,
                Component.translatable("gui.torsion.side." + menu.side(level).getName()));
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        for (int i = 0; i < SelectorClutchBlockEntity.LEVELS; i++) {
            int level = i;
            Button b = Button.builder(label(i),
                            button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, level))
                    .bounds(leftPos + 8 + (i / 8) * 82, topPos + 18 + (i % 8) * 21, 78, 18).build();
            buttons.add(addRenderableWidget(b));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setMessage(label(i));
        }
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
