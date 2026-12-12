/*
 * Pulse jet furnace screen: input, output, firing and gauges for jet fuel,
 * water and temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.PulseJetFurnaceBlockEntity;
import dev.execant.torsion.processing.PulseJetFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class PulseJetFurnaceScreen extends MachineScreen<PulseJetFurnaceMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;
    private static final int FUEL_X = 8;
    private static final int WATER_X = 24;
    private static final int TEMPERATURE_X = 156;

    public PulseJetFurnaceScreen(PulseJetFurnaceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + PulseJetFurnaceMenu.INPUT_X - 1, y + PulseJetFurnaceMenu.SLOT_Y - 1);
        slotWell(g, x + PulseJetFurnaceMenu.OUTPUT_X - 1, y + PulseJetFurnaceMenu.SLOT_Y - 1);
        arrow(g, x + 82, y + PulseJetFurnaceMenu.SLOT_Y, menu.get(PulseJetFurnaceBlockEntity.FIRED),
                Math.max(1, menu.get(PulseJetFurnaceBlockEntity.FIRING_NEEDED)));
        gauge(g, x + FUEL_X, y + TOP, 10, HEIGHT, menu.get(PulseJetFurnaceBlockEntity.FUEL),
                PulseJetFurnaceBlockEntity.FUEL_CAPACITY, 0xFFA8501E, 0xFFF0A050);
        gauge(g, x + WATER_X, y + TOP, 10, HEIGHT, menu.get(PulseJetFurnaceBlockEntity.WATER),
                PulseJetFurnaceBlockEntity.WATER_CAPACITY, 0xFF2B4FC4, 0xFF6F95F2);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT, menu.get(PulseJetFurnaceBlockEntity.TEMPERATURE),
                PulseJetFurnaceBlockEntity.MAX_TEMPERATURE, 0xFFE0A030, 0xFFD03020);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        Component tip = null;
        if (isHovering(FUEL_X, TOP, 10, HEIGHT, mx, my)) {
            tip = Component.translatable("gui.torsion.engine.fuel",
                    String.format("%,d", menu.get(PulseJetFurnaceBlockEntity.FUEL)),
                    String.format("%,d", PulseJetFurnaceBlockEntity.FUEL_CAPACITY));
        } else if (isHovering(WATER_X, TOP, 10, HEIGHT, mx, my)) {
            tip = Component.translatable("gui.torsion.engine.water",
                    String.format("%,d", menu.get(PulseJetFurnaceBlockEntity.WATER)),
                    String.format("%,d", PulseJetFurnaceBlockEntity.WATER_CAPACITY));
        } else if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            tip = Component.translatable("gui.torsion.engine.temperature",
                    menu.get(PulseJetFurnaceBlockEntity.TEMPERATURE), PulseJetFurnaceBlockEntity.MAX_TEMPERATURE);
        }
        if (tip != null) {
            g.setTooltipForNextFrame(font, tip, mx, my);
        }
    }
}
