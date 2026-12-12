/*
 * Launch cannon screen: its slots, and four boxes for its aim: azimuth,
 * elevation, speed and fuse, or the point to hit and the fuse
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.LaunchCannonBlockEntity;
import dev.execant.torsion.defence.LaunchCannonMenu;
import dev.execant.torsion.network.SetValuePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class LaunchCannonScreen extends MachineScreen<LaunchCannonMenu> {
    private static final int SHORT = 0xFFB03A2E;
    private static final int ROWS = 4;
    private static final int BOX_X = 140;
    private static final int ROW_Y = 18;
    private static final int ROW_H = 18;
    private static final String[] ANGLES = {"azimuth", "elevation", "speed", "fuse"};
    private static final String[] POINT = {"x", "y", "z"};
    private static final String[] ANGLE_UNITS = {"degrees", "degrees", "speed_unit", "ticks"};
    private static final String[] POINT_UNITS = {"", "", ""};

    private final EditBox[] boxes = new EditBox[ROWS];
    private Button mode;
    private boolean aimed;

    public LaunchCannonScreen(LaunchCannonMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, LaunchCannonMenu.WIDTH, LaunchCannonMenu.INVENTORY_Y + 82);
    }

    @Override
    protected void init() {
        super.init();
        aimed = menu.aimed();
        for (int i = 0; i < ROWS; i++) {
            int row = i;
            boxes[i] = addRenderableWidget(new EditBox(font, leftPos + BOX_X, topPos + ROW_Y + i * ROW_H, 40, 14,
                    Component.empty()));
            boxes[i].setMaxLength(7);
            boxes[i].setResponder(text -> send(row, text));
        }
        mode = addRenderableWidget(Button.builder(Component.empty(), b -> ClientPacketDistributor.sendToServer(
                new SetValuePayload(menu.containerId, LaunchCannonBlockEntity.AIMED, aimed ? 0 : 1)))
                .bounds(leftPos + 8, topPos + 94, 96, 16).build());
        refresh(true);
    }

    /* Box i sets the angle or the coordinate in row i, the fuse in the last */
    private int index(int row) {
        if (row == ROWS - 1) {
            return LaunchCannonBlockEntity.FUSE;
        }
        return aimed ? LaunchCannonBlockEntity.TARGET_X + row : LaunchCannonBlockEntity.AZIMUTH + row;
    }

    private int shown(int row) {
        if (row == ROWS - 1) {
            return menu.get(LaunchCannonBlockEntity.FUSE);
        }
        if (aimed) {
            return menu.wide(LaunchCannonBlockEntity.WIDE_TARGET_X + 2 * row);
        }
        return menu.get(LaunchCannonBlockEntity.AZIMUTH + row);
    }

    /* Whole numbers only, signed for the point to hit; anything else typed is taken out again */
    private void send(int row, String text) {
        boolean signed = aimed && row < ROWS - 1;
        String clean = text.replaceAll(signed ? "[^-\\d]|(?<!^)-" : "\\D", "");
        if (!clean.equals(text)) {
            boxes[row].setValue(clean);
        } else if (!text.isEmpty() && !text.equals("-") && boxes[row].isFocused()) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, index(row),
                    Math.clamp(Long.parseLong(text), Integer.MIN_VALUE, Integer.MAX_VALUE)));
        }
    }

    /* Aimed at a point, the fuse is the cannon's own */
    private int rows() {
        return menu.fused() && !aimed ? ROWS : ROWS - 1;
    }

    private void refresh(boolean all) {
        for (int i = 0; i < ROWS; i++) {
            boxes[i].visible = i < rows();
            String s = Integer.toString(shown(i));
            if ((all || !boxes[i].isFocused()) && !s.equals(boxes[i].getValue())) {
                boxes[i].setValue(s);
            }
        }
        mode.visible = menu.fused();
        mode.setMessage(Component.translatable(aimed ? "gui.torsion.launch_cannon.aim_point"
                : "gui.torsion.launch_cannon.aim_angles"));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        boolean changed = aimed != menu.aimed();
        aimed = menu.aimed();
        if (changed) {
            for (EditBox b : boxes) {
                b.setFocused(false);
            }
        }
        refresh(changed);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        for (EditBox b : boxes) {
            if (b.isFocused() && !event.isEscape()) {
                return b.keyPressed(event) || b.canConsumeInput() || super.keyPressed(event);
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        String[] labels = aimed ? POINT : ANGLES;
        String[] units = aimed ? POINT_UNITS : ANGLE_UNITS;
        for (int i = 0; i < rows(); i++) {
            int ty = y + ROW_Y + i * ROW_H + 3;
            g.text(font, Component.translatable("gui.torsion.launch_cannon." + labels[i]), x + 86, ty, INK, false);
            if (!units[i].isEmpty()) {
                g.text(font, Component.translatable("gui.torsion.launch_cannon." + units[i]), x + BOX_X + 44, ty,
                        INK, false);
            }
        }
        Component limits = aimed
                ? Component.translatable("gui.torsion.launch_cannon.reach",
                        menu.wide(LaunchCannonBlockEntity.WIDE_REACH))
                : Component.translatable("gui.torsion.launch_cannon.limits",
                        menu.get(LaunchCannonBlockEntity.MAX_SPEED),
                        menu.get(LaunchCannonBlockEntity.MAX_ELEVATION_SLOT));
        g.text(font, limits, x + imageWidth - 8 - font.width(limits), y + 98, INK, false);
        if (!menu.loaded()) {
            g.text(font, Component.translatable("gui.torsion.launch_cannon.empty"), x + 8, y + 80, SHORT, false);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
