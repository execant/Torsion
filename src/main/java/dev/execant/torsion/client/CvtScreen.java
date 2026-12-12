/*
 * CVT screen: belt slots above, the controls of the current mode below
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.transmission.CvtBlockEntity;
import dev.execant.torsion.transmission.CvtMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class CvtScreen extends MachineScreen<CvtMenu> {
    private static final int CONTROLS = 94;

    private Button mode;
    private Button flip;
    private Button off;
    private Button on;
    private EditBox ratio;
    private EditBox target;

    public CvtScreen(CvtMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, CvtMenu.INVENTORY_Y + 82);
    }

    static Component ratioName(int r) {
        return Component.translatable(r > 0 ? "gui.torsion.cvt.speed" : "gui.torsion.cvt.torque", Math.abs(r));
    }

    private Button button(int x, int w, int id) {
        return addRenderableWidget(Button.builder(Component.empty(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                .bounds(leftPos + x, topPos + CONTROLS, w, 18).build());
    }

    private EditBox box(int x, int w, int value) {
        EditBox b = new EditBox(font, leftPos + x, topPos + CONTROLS + 1, w, 16, Component.empty());
        b.setMaxLength(9);
        b.setResponder(s -> send(b, value, s));
        return addRenderableWidget(b);
    }

    @Override
    protected void init() {
        super.init();
        mode = button(8, 72, CvtMenu.MODE_BUTTON);
        ratio = box(84, 34, CvtMenu.RATIO_VALUE);
        flip = button(122, 46, CvtMenu.FLIP_BUTTON);
        off = button(84, 42, CvtMenu.OFF_BUTTON);
        on = button(128, 40, CvtMenu.ON_BUTTON);
        target = box(84, 50, CvtMenu.TARGET_VALUE);
        refresh();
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

    private void refresh() {
        CvtBlockEntity.Mode m = menu.mode();
        mode.setMessage(Component.translatable("gui.torsion.cvt.mode." + m.name().toLowerCase()));
        ratio.visible = flip.visible = m == CvtBlockEntity.Mode.MANUAL;
        off.visible = on.visible = m == CvtBlockEntity.Mode.REDSTONE;
        target.visible = m == CvtBlockEntity.Mode.AUTO;
        show(ratio, Math.abs(menu.ratio()));
        show(target, menu.target());
        flip.setMessage(Component.translatable(menu.ratio() > 0 ? "gui.torsion.cvt.flip_speed"
                : "gui.torsion.cvt.flip_torque"));
        off.setMessage(ratioName(menu.state(false)));
        on.setMessage(ratioName(menu.state(true)));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        for (EditBox b : new EditBox[] {ratio, target}) {
            if (b.isFocused() && b.visible && !event.isEscape()) {
                return b.keyPressed(event) || b.canConsumeInput() || super.keyPressed(event);
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        /* The last slot is the belt the CVT cannot turn without */
        int lx = x + 8 + 7 * 18 - 1;
        int ly = y + 18 + 3 * 18 - 1;
        bevel(g, lx - 1, ly - 1, 20, 20, 0xFFB03A2E, 0xFFB03A2E);
        if (menu.mode() == CvtBlockEntity.Mode.REDSTONE) {
            g.text(font, Component.translatable("gui.torsion.cvt.off_on"), x + 84, y + CONTROLS - 10, INK, false);
        } else if (menu.mode() == CvtBlockEntity.Mode.AUTO) {
            g.text(font, Component.translatable("gui.torsion.cvt.target"), x + 138, y + CONTROLS + 5, INK, false);
        }
        Component info = Component.translatable("gui.torsion.cvt.info", ratioName(menu.ratio()), menu.maxRatio(),
                menu.lubricant());
        g.text(font, info, x + 8, y + CONTROLS + 24, INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, CvtMenu.INVENTORY_Y - 11, INK, false);
    }
}
