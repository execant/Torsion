/*
 * Dome screen: types in the radius of a force or containment field and
 * shows how far its power lets it reach
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.DomeMenu;
import dev.execant.torsion.network.SetValuePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class DomeScreen extends MachineScreen<DomeMenu> {
    private static final int SHORT = 0xFFB03A2E;

    private EditBox radius;

    public DomeScreen(DomeMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 72);
    }

    @Override
    protected void init() {
        super.init();
        radius = addRenderableWidget(new EditBox(font, leftPos + 76, topPos + 18, 36, 16, Component.empty()));
        radius.setMaxLength(3);
        radius.setResponder(this::send);
        refresh();
    }

    /* Digits only: anything else typed is taken out again */
    private void send(String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            radius.setValue(digits);
        } else if (!text.isEmpty() && radius.isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, DomeMenu.RANGE_VALUE,
                    Integer.parseInt(text)));
        }
    }

    private void refresh() {
        String s = Integer.toString(menu.set());
        if (!radius.isFocused() && !s.equals(radius.getValue())) {
            radius.setValue(s);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (radius.isFocused() && !event.isEscape()) {
            return radius.keyPressed(event) || radius.canConsumeInput() || super.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.dome.radius"), x + 8, y + 22, INK, false);
        g.text(font, Component.translatable("gui.torsion.dome.blocks"), x + 116, y + 22, INK, false);
        g.text(font, Component.translatable("gui.torsion.dome.reach", menu.reach()), x + 8, y + 42,
                menu.reach() < menu.set() ? SHORT : INK, false);
        if (!menu.clear()) {
            g.text(font, Component.translatable("gui.torsion.dome.blocked"), x + 8, y + 56, SHORT, false);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
