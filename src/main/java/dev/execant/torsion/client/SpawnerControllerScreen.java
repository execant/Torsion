/*
 * Spawner controller screen: the switch, the delay to type, and the
 * shortest delay the shaft's speed allows
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.world.SpawnerControllerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class SpawnerControllerScreen extends MachineScreen<SpawnerControllerMenu> {
    private static final int SHORT = 0xFFB03A2E;

    private Button toggle;
    private EditBox delay;

    public SpawnerControllerScreen(SpawnerControllerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 84);
    }

    @Override
    protected void init() {
        super.init();
        toggle = addRenderableWidget(Button.builder(Component.empty(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                                SpawnerControllerMenu.TOGGLE_BUTTON))
                .bounds(leftPos + 8, topPos + 18, 160, 20).build());
        delay = addRenderableWidget(new EditBox(font, leftPos + 76, topPos + 44, 36, 16, Component.empty()));
        delay.setMaxLength(4);
        delay.setResponder(this::send);
        refresh();
    }

    /* Digits only: anything else typed is taken out again */
    private void send(String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            delay.setValue(digits);
        } else if (!text.isEmpty() && delay.isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId,
                    SpawnerControllerMenu.DELAY_VALUE, Integer.parseInt(text)));
        }
    }

    private void refresh() {
        toggle.setMessage(Component.translatable(menu.disabled() ? "gui.torsion.spawner_controller.wake"
                : "gui.torsion.spawner_controller.silence"));
        toggle.active = delay.visible = menu.powered();
        String s = Integer.toString(menu.delay());
        if (!delay.isFocused() && !s.equals(delay.getValue())) {
            delay.setValue(s);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (delay.isFocused() && !event.isEscape()) {
            return delay.keyPressed(event) || delay.canConsumeInput() || super.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        if (!menu.powered()) {
            g.text(font, Component.translatable("gui.torsion.spawner_controller.unpowered"), x + 8, y + 48, SHORT,
                    false);
            return;
        }
        g.text(font, Component.translatable("gui.torsion.spawner_controller.delay"), x + 8, y + 48, INK, false);
        g.text(font, Component.translatable("gui.torsion.spawner_controller.ticks"), x + 116, y + 48, INK, false);
        g.text(font, Component.translatable("gui.torsion.spawner_controller.least", menu.least()), x + 8, y + 68,
                menu.delay() < menu.least() ? SHORT : INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
