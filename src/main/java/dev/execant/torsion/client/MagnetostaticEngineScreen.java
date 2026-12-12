/*
 * Magnetostatic engine screen: the speed picked, what it gives and draws
 * at it, its energy, coolant and temperature, and its redstone mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.Locale;

import dev.execant.torsion.convert.MagnetostaticEngineBlockEntity;
import dev.execant.torsion.convert.MagnetostaticEngineMenu;
import dev.execant.torsion.engine.IntegratedGearboxItem;
import dev.execant.torsion.item.PowerGaugeItem;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class MagnetostaticEngineScreen extends MachineScreen<MagnetostaticEngineMenu> {
    private static final int TOP = 18;
    private static final int HEIGHT = 108;
    private static final int ENERGY_X = 8;
    private static final int COOLANT_X = 158;
    private static final int TEXT_X = 24;
    private static final int LINE = 11;

    private Button mode;

    public MagnetostaticEngineScreen(MagnetostaticEngineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 132);
    }

    private Component modeLabel() {
        String name = menu.mode().name().toLowerCase(Locale.ROOT);
        return Component.translatable("gui.torsion.magnetostatic_engine.mode." + name);
    }

    private void click(int id) {
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void init() {
        super.init();
        int y = topPos + TOP + HEIGHT - 38;
        addRenderableWidget(Button.builder(Component.literal("-"), b -> click(MagnetostaticEngineMenu.SLOWER))
                .bounds(leftPos + TEXT_X, y, 20, 18).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> click(MagnetostaticEngineMenu.FASTER))
                .bounds(leftPos + TEXT_X + 22, y, 20, 18).build());
        mode = addRenderableWidget(Button.builder(modeLabel(), b -> click(MagnetostaticEngineMenu.MODE))
                .bounds(leftPos + TEXT_X, y + 20, 128, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        mode.setMessage(modeLabel());
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        gauge(g, x + ENERGY_X, y + TOP, 10, HEIGHT, menu.energy(), MagnetostaticEngineBlockEntity.capacity(menu.tier()),
                0xFF2F5E9E, 0xFF7FB2EE);
        gauge(g, x + COOLANT_X, y + TOP, 10, HEIGHT, menu.coolant(),
                MagnetostaticEngineBlockEntity.COOLANT_CAPACITY / 10, 0xFF3C8C9C, 0xFFA6E2EE);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        int omega = MagnetostaticEngineBlockEntity.topSpeed(menu.speed(), menu.gear());
        int torque = IntegratedGearboxItem.torque(menu.gear(), MagnetostaticEngineBlockEntity.torque(menu.tier()));
        long watts = (long) omega * torque;
        int draw = MagnetostaticEngineBlockEntity.draw(watts, menu.tier(), menu.efficient());
        double efficiency = MagnetostaticEngineBlockEntity.efficiency(menu.tier(), menu.efficient());
        Component[] lines = {
            omega == 0 ? Component.translatable("gui.torsion.magnetostatic_engine.stopped")
                    : Component.translatable("gui.torsion.magnetostatic_engine.speed", String.format("%,d", omega)),
            Component.translatable("gui.torsion.magnetostatic_engine.torque", String.format("%,d", torque)),
            Component.translatable("gui.torsion.magnetostatic_engine.power", PowerGaugeItem.formatPower(watts)),
            Component.translatable("gui.torsion.magnetostatic_engine.draw", String.format("%,d", draw)),
            Component.translatable("gui.torsion.magnetostatic_engine.tier", menu.tier(),
                    Math.round(efficiency * 100)),
            Component.translatable("gui.torsion.engine.temperature", menu.temperature(),
                    MagnetostaticEngineBlockEntity.MAX_TEMPERATURE),
        };
        for (int i = 0; i < lines.length; i++) {
            g.text(font, lines[i], TEXT_X, TOP + i * LINE, INK, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(ENERGY_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.magnetostatic_engine.energy",
                    String.format("%,d", menu.energy()),
                    String.format("%,d", MagnetostaticEngineBlockEntity.capacity(menu.tier()))), mx, my);
        }
        if (isHovering(COOLANT_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.magnetostatic_engine.coolant",
                    String.format("%,d", menu.coolant() * 10),
                    String.format("%,d", MagnetostaticEngineBlockEntity.COOLANT_CAPACITY)), mx, my);
        }
    }
}
