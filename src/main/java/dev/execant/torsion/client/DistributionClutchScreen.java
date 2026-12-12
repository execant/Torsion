/*
 * Distribution clutch screen: a switch and a torque request for each side
 * output, the in-line output taking the rest
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.transmission.DistributionClutchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class DistributionClutchScreen extends MachineScreen<DistributionClutchMenu> {
    private static final int ROW = 24;
    private static final int TOP = 34;

    /* Rows: left of the flow, in line, right of the flow */
    private final Button[] switches = new Button[3];
    private final EditBox[] requests = new EditBox[3];
    private Button mode;

    public DistributionClutchScreen(DistributionClutchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 124);
    }

    private Direction side(int row) {
        Direction line = menu.inFace().getOpposite();
        return switch (row) {
            case 0 -> line.getCounterClockWise();
            case 1 -> line;
            default -> line.getClockWise();
        };
    }

    private static Component name(Direction d) {
        return Component.translatable("gui.torsion.side." + d.getName());
    }

    @Override
    protected void init() {
        super.init();
        mode = addRenderableWidget(Button.builder(Component.empty(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                                DistributionClutchMenu.MODE_BUTTON))
                .bounds(leftPos + 8, topPos + 14, 160, 16).build());
        for (int row = 0; row < 3; row++) {
            int r = row;
            int y = topPos + TOP + row * ROW;
            switches[row] = addRenderableWidget(Button.builder(Component.empty(),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                                    side(r).get2DDataValue()))
                    .bounds(leftPos + 8, y, 80, 18).build());
            if (row == 1) {
                continue;
            }
            EditBox box = new EditBox(font, leftPos + 94, y + 1, 52, 16,
                    Component.translatable("gui.torsion.distribution_clutch.request"));
            box.setMaxLength(9);
            box.setResponder(s -> send(r, s));
            requests[row] = addRenderableWidget(box);
        }
        refresh();
    }

    /* Digits only: anything else typed is taken out again */
    private void send(int row, String text) {
        String digits = text.replaceAll("\\D", "");
        if (!digits.equals(text)) {
            requests[row].setValue(digits);
        } else if (!text.isEmpty() && requests[row].isFocused()) {
            ClientPacketDistributor.sendToServer(
                    new SetValuePayload(menu.containerId, side(row).get2DDataValue(), Integer.parseInt(text)));
        }
    }

    private void refresh() {
        mode.setMessage(Component.translatable(menu.redstone()
                ? "gui.torsion.distribution_clutch.redstone" : "gui.torsion.distribution_clutch.screen"));
        for (int row = 0; row < 3; row++) {
            Direction d = side(row);
            String state = menu.enabled(d) ? "gui.torsion.on" : "gui.torsion.off";
            switches[row].setMessage(Component.translatable(state, name(d)));
            switches[row].active = !menu.redstone() && row != 1;
            EditBox box = requests[row];
            if (box != null && !box.isFocused()) {
                String v = Integer.toString(menu.request(d));
                if (!v.equals(box.getValue())) {
                    box.setValue(v);
                }
            }
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        for (EditBox box : requests) {
            if (box != null && box.isFocused() && !event.isEscape()) {
                return box.keyPressed(event) || box.canConsumeInput() || super.keyPressed(event);
            }
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int row = 0; row < 3; row += 2) {
            g.text(font, Component.translatable("gui.torsion.newton_metres"), x + 150, y + TOP + row * ROW + 5,
                    INK, false);
        }
        g.text(font, Component.translatable("gui.torsion.distribution_clutch.rest"), x + 94, y + TOP + ROW + 5,
                INK, false);
        Component in = Component.translatable("gui.torsion.distribution_clutch.input", menu.inputTorque(),
                menu.inputSpeed());
        g.text(font, in, x + 8, y + imageHeight - 14, INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
