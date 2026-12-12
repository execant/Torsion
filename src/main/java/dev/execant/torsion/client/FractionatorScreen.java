/*
 * Fractionator screen: ingredients, solvent, progress and gauges for
 * ethanol, pressure and jet fuel
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;
import java.util.function.IntSupplier;

import dev.execant.torsion.processing.FractionatorBlockEntity;
import dev.execant.torsion.processing.FractionatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class FractionatorScreen extends MachineScreen<FractionatorMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;

    private record Gauge(int x, String key, IntSupplier value, int max, int bottom, int top) {
    }

    private final List<Gauge> gauges;

    public FractionatorScreen(FractionatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        gauges = List.of(
                new Gauge(112, "ethanol", () -> menu.get(FractionatorBlockEntity.ETHANOL),
                        FractionatorBlockEntity.ETHANOL_CAPACITY, 0xFF8A9468, 0xFFD6DEB8),
                new Gauge(132, "pressure", () -> menu.get(FractionatorBlockEntity.PRESSURE),
                        FractionatorBlockEntity.MAX_PRESSURE, 0xFF606A78, 0xFFB8C4D4),
                new Gauge(152, "fuel", () -> 10 * menu.get(FractionatorBlockEntity.FUEL),
                        FractionatorBlockEntity.FUEL_CAPACITY, 0xFFA8501E, 0xFFF0A050));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < FractionatorBlockEntity.INGREDIENTS; i++) {
            slotWell(g, x + FractionatorMenu.GRID_X - 1 + i / 3 * 18, y + FractionatorMenu.GRID_Y - 1 + i % 3 * 18);
        }
        slotWell(g, x + FractionatorMenu.SOLVENT_X - 1, y + FractionatorMenu.SOLVENT_Y - 1);
        arrow(g, x + 60, y + 26, menu.get(FractionatorBlockEntity.PROGRESS),
                Math.max(1, menu.get(FractionatorBlockEntity.NEEDED)));
        for (Gauge v : gauges) {
            gauge(g, x + v.x, y + TOP, 10, HEIGHT, v.value.getAsInt(), v.max, v.bottom, v.top);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        for (Gauge v : gauges) {
            if (isHovering(v.x, TOP, 10, HEIGHT, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fractionator." + v.key,
                        String.format("%,d", v.value.getAsInt()), String.format("%,d", v.max)), mx, my);
            }
        }
    }
}
