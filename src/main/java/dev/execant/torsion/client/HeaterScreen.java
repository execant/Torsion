/*
 * Heater screen: the fuel, the set temperature and the temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.processing.HeaterBlockEntity;
import dev.execant.torsion.processing.HeaterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class HeaterScreen extends MachineScreen<HeaterMenu> {
    private static final int CONTROLS = 58;
    private EditBox target;

    public HeaterScreen(HeaterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        target = new EditBox(font, leftPos + 116, topPos + CONTROLS, 36, 14, Component.empty());
        target.setMaxLength(4);
        target.setResponder(this::send);
        addRenderableWidget(target);
    }

    /* Digits only: anything else typed is taken out again */
    private void send(String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            target.setValue(digits);
        } else if (!text.isEmpty() && target.isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, HeaterMenu.TARGET_VALUE,
                    Integer.parseInt(text)));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        String s = Integer.toString(menu.target());
        if (!target.isFocused() && !s.equals(target.getValue())) {
            target.setValue(s);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (target.isFocused() && !event.isEscape()) {
            return target.keyPressed(event) || target.canConsumeInput() || super.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < HeaterBlockEntity.SLOTS; i++) {
            slotWell(g, x + HeaterMenu.GRID_X - 1 + i % 9 * 18, y + HeaterMenu.GRID_Y - 1 + i / 9 * 18);
        }
        g.text(font, Component.translatable("gui.torsion.heater.temperature", menu.temperature()), x + 8,
                y + CONTROLS + 3, INK, false);
        g.text(font, Component.translatable("gui.torsion.heater.target"), x + 155, y + CONTROLS + 3, INK, false);
    }
}
