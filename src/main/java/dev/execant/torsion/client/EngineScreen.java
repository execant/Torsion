/*
 * Engine screen: gauges for the fuel, water, additives and temperature an
 * engine keeps, around its fuel slots, and a gas turbine's afterburner switch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.engine.EngineMenu;
import dev.execant.torsion.engine.GasEngineBlockEntity;
import dev.execant.torsion.engine.GasTurbineBlockEntity;
import dev.execant.torsion.engine.PerformanceEngineBlockEntity;
import dev.execant.torsion.engine.SteamEngineBlockEntity;
import dev.execant.torsion.engine.TurbineBlockEntity;
import dev.execant.torsion.power.EngineType;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class EngineScreen extends MachineScreen<EngineMenu> {
    private static final int TOP = 17;
    private static final int HEIGHT = 52;

    private record Gauge(int x, String key, IntSupplier value, int max, int bottom, int top) {
    }

    private final List<Gauge> gauges = new ArrayList<>();
    private @Nullable Button burner;

    public EngineScreen(EngineMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        EngineType type = menu.type();
        boolean ethanol = type == EngineType.GASOLINE || type == EngineType.PERFORMANCE;
        boolean jet = type == EngineType.MICROTURBINE || type == EngineType.GAS_TURBINE;
        boolean water = type == EngineType.STEAM || type == EngineType.PERFORMANCE;
        int x = 10;
        if (ethanol) {
            gauges.add(new Gauge(x, "fuel", () -> 10 * menu.get(EngineBlockEntity.FUEL),
                    GasEngineBlockEntity.FUEL_CAPACITY, 0xFF8A9468, 0xFFD6DEB8));
            x += 16;
        }
        if (jet) {
            gauges.add(new Gauge(x, "fuel", () -> 10 * menu.get(EngineBlockEntity.FUEL),
                    TurbineBlockEntity.FUEL_CAPACITY, 0xFFA8501E, 0xFFF0A050));
            x += 16;
        }
        if (water) {
            gauges.add(new Gauge(x, "water", () -> 10 * menu.get(EngineBlockEntity.WATER),
                    type == EngineType.STEAM ? SteamEngineBlockEntity.CAPACITY
                            : PerformanceEngineBlockEntity.WATER_CAPACITY, 0xFF2B4FC4, 0xFF6F95F2));
            x += 16;
        }
        if (type == EngineType.PERFORMANCE) {
            gauges.add(new Gauge(x, "additives", () -> menu.get(EngineBlockEntity.ADDITIVES),
                    PerformanceEngineBlockEntity.ADDITIVE_CAPACITY, 0xFF7A1010, 0xFFE04030));
        }
        int hot = switch (type) {
            case STEAM -> SteamEngineBlockEntity.MAX_TEMPERATURE;
            case PERFORMANCE -> PerformanceEngineBlockEntity.MAX_TEMPERATURE;
            case GAS_TURBINE -> GasTurbineBlockEntity.MAX_TEMPERATURE;
            default -> 0;
        };
        if (hot > 0) {
            gauges.add(new Gauge(152, "temperature", () -> menu.get(EngineBlockEntity.TEMPERATURE), hot,
                    0xFFE0A030, 0xFFD03020));
        }
    }

    @Override
    protected void init() {
        super.init();
        if (menu.type() == EngineType.GAS_TURBINE) {
            int id = EngineMenu.BURNER_BUTTON;
            burner = addRenderableWidget(Button.builder(Component.empty(),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(leftPos + 34, topPos + 24, 108, 20).build());
            containerTick();
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (burner != null) {
            int state = menu.get(EngineBlockEntity.BURNER);
            burner.visible = state > 0;
            burner.setMessage(Component.translatable(state == 2 ? "gui.torsion.gas_turbine.afterburner.on"
                    : "gui.torsion.gas_turbine.afterburner.off"));
        }
    }

    /* An afterburner lets a gas turbine run hotter */
    private int limit(Gauge v) {
        return v.key.equals("temperature") && menu.get(EngineBlockEntity.BURNER) > 0
                ? GasTurbineBlockEntity.BURNING_MAX_TEMPERATURE : v.max;
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (Gauge v : gauges) {
            gauge(g, x + v.x, y + TOP, 10, HEIGHT, v.value.getAsInt(), limit(v), v.bottom, v.top);
        }
        if (menu.type() == EngineType.AC) {
            g.text(font, Component.translatable("gui.torsion.magnetizer.core", menu.get(EngineBlockEntity.EXTRA)),
                    x + 8, y + 58, INK, false);
        } else if (menu.type() == EngineType.GAS_TURBINE) {
            g.text(font, Component.translatable("gui.torsion.gas_turbine.damage", menu.get(EngineBlockEntity.EXTRA),
                    GasTurbineBlockEntity.WRECKED), x + 30, y + 58, INK, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        for (Gauge v : gauges) {
            if (isHovering(v.x, TOP, 10, HEIGHT, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine." + v.key,
                        String.format("%,d", v.value.getAsInt()), String.format("%,d", limit(v))), mx, my);
            }
        }
    }
}
