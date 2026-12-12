/*
 * Engine control unit screen: the five settings, redstone control and the
 * fuel it holds
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.List;

import dev.execant.torsion.engine.EngineControlUnitBlockEntity;
import dev.execant.torsion.engine.EngineControlUnitBlockEntity.Setting;
import dev.execant.torsion.engine.EngineControlUnitMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class EngineControlUnitScreen extends MachineScreen<EngineControlUnitMenu> {
    private static final int FUEL_X = 152;
    private static final int TOP = 18;
    private static final int HEIGHT = 104;

    private final List<Button> buttons = new ArrayList<>();
    private Button redstone;

    public EngineControlUnitScreen(EngineControlUnitMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 132);
    }

    private Component label(Setting s) {
        String name = s.name().toLowerCase();
        Component text = Component.translatable("gui.torsion.engine_control_unit." + name);
        return menu.setting() == s ? Component.literal("> ").append(text).append(" <") : text;
    }

    private Component redstoneLabel() {
        return Component.translatable("gui.torsion.engine_control_unit.redstone." + (menu.redstone() ? "on" : "off"));
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        Setting[] settings = Setting.values();
        for (int i = 0; i < settings.length; i++) {
            int id = i;
            buttons.add(addRenderableWidget(Button.builder(label(settings[i]),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos + 8, topPos + TOP + i * 20, 136, 18).build()));
        }
        redstone = addRenderableWidget(Button.builder(redstoneLabel(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId,
                                EngineControlUnitMenu.REDSTONE_BUTTON))
                .bounds(leftPos + 8, topPos + TOP + 5 * 20, 136, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        Setting[] settings = Setting.values();
        for (int i = 0; i < buttons.size(); i++) {
            buttons.get(i).setMessage(label(settings[i]));
        }
        redstone.setMessage(redstoneLabel());
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        gauge(g, x + FUEL_X, y + TOP, 10, HEIGHT, menu.fuel(), EngineControlUnitBlockEntity.CAPACITY,
                0xFFA8501E, 0xFFF0A050);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(FUEL_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.fuel",
                    String.format("%,d", menu.fuel()), String.format("%,d", EngineControlUnitBlockEntity.CAPACITY)),
                    mx, my);
        }
    }
}
