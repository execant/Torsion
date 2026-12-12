/*
 * Sonic weapon screen: types in the volume in decibels and shows the
 * loudest its torque allows
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.SonicWeaponMenu;
import dev.execant.torsion.network.SetValuePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class SonicWeaponScreen extends MachineScreen<SonicWeaponMenu> {
    private static final int SHORT = 0xFFB03A2E;

    private EditBox volume;

    public SonicWeaponScreen(SonicWeaponMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 62);
    }

    @Override
    protected void init() {
        super.init();
        volume = addRenderableWidget(new EditBox(font, leftPos + 76, topPos + 18, 36, 16, Component.empty()));
        volume.setMaxLength(3);
        volume.setResponder(this::send);
        refresh();
    }

    /* Digits only: anything else typed is taken out again */
    private void send(String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            volume.setValue(digits);
        } else if (!text.isEmpty() && volume.isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId,
                    SonicWeaponMenu.DECIBELS_VALUE, Integer.parseInt(text)));
        }
    }

    private void refresh() {
        String s = Integer.toString(menu.decibels());
        if (!volume.isFocused() && !s.equals(volume.getValue())) {
            volume.setValue(s);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (volume.isFocused() && !event.isEscape()) {
            return volume.keyPressed(event) || volume.canConsumeInput() || super.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.sonic_weapon.volume"), x + 8, y + 22, INK, false);
        g.text(font, Component.translatable("gui.torsion.sonic_weapon.decibels"), x + 116, y + 22, INK, false);
        g.text(font, Component.translatable("gui.torsion.sonic_weapon.loudest", menu.loudest()), x + 8, y + 42,
                menu.loudest() < menu.decibels() ? SHORT : INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
