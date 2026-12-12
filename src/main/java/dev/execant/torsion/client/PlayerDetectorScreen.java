/*
 * Player detector screen: the range to type, what its drive gives, and
 * whether it sees anyone
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.surveying.PlayerDetectorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class PlayerDetectorScreen extends MachineScreen<PlayerDetectorMenu> {
    private static final int SHORT = 0xFFB03A2E;
    private static final int SEEN = 0xFF2E7D32;

    private EditBox range;

    public PlayerDetectorScreen(PlayerDetectorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 84);
    }

    @Override
    protected void init() {
        super.init();
        range = addRenderableWidget(new EditBox(font, leftPos + 76, topPos + 18, 36, 16, Component.empty()));
        range.setMaxLength(2);
        range.setResponder(this::send);
        refresh();
    }

    /* Digits only: anything else typed is taken out again */
    private void send(String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            range.setValue(digits);
        } else if (!text.isEmpty() && range.isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId,
                    PlayerDetectorMenu.RANGE_VALUE, Integer.parseInt(text)));
        }
    }

    private void refresh() {
        String s = Integer.toString(menu.set());
        if (!range.isFocused() && !s.equals(range.getValue())) {
            range.setValue(s);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (range.isFocused() && !event.isEscape()) {
            return range.keyPressed(event) || range.canConsumeInput() || super.keyPressed(event);
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.player_detector.range"), x + 8, y + 22, INK, false);
        g.text(font, Component.translatable("gui.torsion.player_detector.blocks"), x + 116, y + 22, INK, false);
        g.text(font, Component.translatable("gui.torsion.player_detector.reach", menu.range()), x + 8, y + 42,
                menu.range() < menu.set() ? SHORT : INK, false);
        g.text(font, Component.translatable("gui.torsion.player_detector.reaction", menu.reaction()), x + 8, y + 54,
                INK, false);
        g.text(font, Component.translatable(menu.active() ? "gui.torsion.player_detector.seen"
                : "gui.torsion.player_detector.clear"), x + 8, y + 68, menu.active() ? SEEN : INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
