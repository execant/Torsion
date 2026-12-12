/*
 * Spring accumulator screen: what it holds, what winds it, what it lets out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.transmission.AccumulatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class AccumulatorScreen extends MachineScreen<AccumulatorMenu> {
    private EditBox torque;
    private EditBox speed;

    public AccumulatorScreen(AccumulatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 208, 112);
    }

    private EditBox box(int y, int value) {
        EditBox b = new EditBox(font, leftPos + 140, topPos + y, 60, 16, Component.empty());
        b.setMaxLength(9);
        b.setResponder(s -> send(b, value, s));
        return addRenderableWidget(b);
    }

    @Override
    protected void init() {
        super.init();
        torque = box(62, AccumulatorMenu.TORQUE_VALUE);
        speed = box(82, AccumulatorMenu.SPEED_VALUE);
    }

    /* Digits only: anything else typed is taken out again */
    private void send(EditBox b, int value, String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            b.setValue(digits);
        } else if (!text.isEmpty() && b.isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, value, Integer.parseInt(text)));
        }
    }

    private static void show(EditBox b, int v) {
        String s = Integer.toString(v);
        if (!b.isFocused() && !s.equals(b.getValue())) {
            b.setValue(s);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        show(torque, menu.releaseTorque());
        show(speed, menu.releaseSpeed());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        for (EditBox b : new EditBox[] {torque, speed}) {
            if (b.isFocused() && !event.isEscape()) {
                return b.keyPressed(event) || b.canConsumeInput() || super.keyPressed(event);
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.accumulator.stored", Units.si(menu.joules(), "J")),
                x + 8, y + 18, INK, false);
        g.text(font, Component.translatable("gui.torsion.accumulator.winds", menu.minTorque(),
                Units.si(menu.minPower(), "W")), x + 8, y + 30, INK, false);
        g.text(font, Component.translatable("gui.torsion.accumulator.cap",
                Math.min(menu.torqueCap(), menu.emissionCap()), menu.emissionCap()), x + 8, y + 42, INK, false);
        g.text(font, Component.translatable("gui.torsion.accumulator.torque"), x + 8, y + 66, INK, false);
        g.text(font, Component.translatable("gui.torsion.accumulator.speed"), x + 8, y + 86, INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
