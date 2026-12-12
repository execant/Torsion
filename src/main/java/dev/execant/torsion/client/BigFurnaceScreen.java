/*
 * Lava furnace screen: the load, its progress, the lava and the heat
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.processing.BigFurnaceBlockEntity;
import dev.execant.torsion.processing.BigFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class BigFurnaceScreen extends MachineScreen<BigFurnaceMenu> {
    private static final int TOP = 18;
    private static final int HEIGHT = 82;
    private static final int LAVA_X = 176;
    private static final int TEMPERATURE_X = 190;

    public BigFurnaceScreen(BigFurnaceMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 206, 196);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < BigFurnaceBlockEntity.INPUTS; i++) {
            slotWell(g, x + 7 + 18 * (i % 9), y + BigFurnaceMenu.INPUT_Y - 1 + 18 * (i / 9));
            slotWell(g, x + 7 + 18 * (i % 9), y + BigFurnaceMenu.OUTPUT_Y - 1 + 18 * (i / 9));
        }
        int ay = y + BigFurnaceMenu.INPUT_Y + 36;
        int filled = Math.clamp(162L * menu.get(BigFurnaceBlockEntity.PROGRESS)
                / Math.max(1, menu.get(BigFurnaceBlockEntity.NEEDED)), 0, 162);
        g.fill(x + 8, ay + 2, x + 170, ay + 6, 0xFF7A7E86);
        g.fill(x + 8, ay + 2, x + 8 + filled, ay + 6, 0xFFF0A050);
        gauge(g, x + LAVA_X, y + TOP, 10, HEIGHT, menu.get(BigFurnaceBlockEntity.LAVA),
                BigFurnaceBlockEntity.CAPACITY, 0xFFA8301E, 0xFFF0A040);
        gauge(g, x + TEMPERATURE_X, y + TOP, 10, HEIGHT, menu.get(BigFurnaceBlockEntity.TEMPERATURE),
                BigFurnaceBlockEntity.MAX_TEMPERATURE, 0xFFE0A030, 0xFFD03020);
        int t = y + TOP + HEIGHT - HEIGHT * BigFurnaceBlockEntity.SMELTING / BigFurnaceBlockEntity.MAX_TEMPERATURE;
        g.fill(x + TEMPERATURE_X - 2, t, x + TEMPERATURE_X, t + 1, INK);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(LAVA_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fluid",
                    String.format("%,d", menu.get(BigFurnaceBlockEntity.LAVA)),
                    String.format("%,d", BigFurnaceBlockEntity.CAPACITY)), mx, my);
        } else if (isHovering(TEMPERATURE_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.engine.temperature",
                    menu.get(BigFurnaceBlockEntity.TEMPERATURE), BigFurnaceBlockEntity.MAX_TEMPERATURE), mx, my);
        }
    }
}
