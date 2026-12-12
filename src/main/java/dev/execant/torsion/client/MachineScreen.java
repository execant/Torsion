/*
 * Base for machine screens: a panel drawn from the menu's slots, no textures
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public abstract class MachineScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected static final int PANEL = 0xFFC2C5CA;
    protected static final int LIGHT = 0xFFF2F3F5;
    protected static final int SHADOW = 0xFF5E626A;
    protected static final int WELL = 0xFF8A8E96;
    protected static final int INK = 0xFF34373D;

    /** A small square button; a click sends its menu button id unless that is negative. */
    protected record Toggle(int x, int y, int id, ItemStack icon, BooleanSupplier on, Supplier<Component> tip) {
    }

    private final List<Toggle> toggles = new ArrayList<>();

    protected MachineScreen(T menu, Inventory inv, Component title, int width, int height) {
        super(menu, inv, title, width, height);
        inventoryLabelY = height - 94;
    }

    protected void addToggle(Toggle t) {
        toggles.add(t);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float a) {
        super.extractBackground(g, mx, my, a);
        int x = leftPos;
        int y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, PANEL);
        bevel(g, x, y, imageWidth, imageHeight, LIGHT, SHADOW);
        for (Slot s : menu.slots) {
            slotWell(g, x + s.x - 1, y + s.y - 1);
        }
        for (Toggle t : toggles) {
            int bx = x + t.x;
            int by = y + t.y;
            boolean on = t.on.getAsBoolean();
            g.fill(bx, by, bx + 18, by + 18, on ? 0xFF9FC79A : PANEL);
            bevel(g, bx, by, 18, 18, on ? SHADOW : LIGHT, on ? LIGHT : SHADOW);
            g.item(t.icon, bx + 1, by + 1);
        }
        extractMachine(g, x, y, mx, my);
    }

    /** Draws gauges and markers, in screen coordinates. */
    protected abstract void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my);

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        for (Toggle t : toggles) {
            if (isHovering(t.x, t.y, 18, 18, mx, my)) {
                g.setTooltipForNextFrame(font, t.tip.get(), mx, my);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Toggle t : toggles) {
            if (t.id >= 0 && isHovering(t.x, t.y, 18, 18, event.x(), event.y())) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, t.id);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    protected static void bevel(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        g.fill(x, y, x + w - 1, y + 1, top);
        g.fill(x, y, x + 1, y + h - 1, top);
        g.fill(x + 1, y + h - 1, x + w, y + h, bottom);
        g.fill(x + w - 1, y + 1, x + w, y + h, bottom);
    }

    protected static void slotWell(GuiGraphicsExtractor g, int x, int y) {
        g.fill(x, y, x + 18, y + 18, WELL);
        bevel(g, x, y, 18, 18, SHADOW, LIGHT);
    }

    /** A vertical gauge filled from the bottom, {@code part} of {@code whole}. */
    protected static void gauge(GuiGraphicsExtractor g, int x, int y, int w, int h, int part, int whole,
            int bottomColour, int topColour) {
        g.fill(x, y, x + w, y + h, 0xFF2A2C30);
        bevel(g, x - 1, y - 1, w + 2, h + 2, SHADOW, LIGHT);
        int filled = whole <= 0 ? 0 : Math.clamp((long) h * part / whole, 0, h);
        if (filled > 0) {
            g.fillGradient(x, y + h - filled, x + w, y + h, topColour, bottomColour);
        }
    }

    /** A right-pointing arrow, filled left to right by {@code part} of {@code whole}. */
    protected static void arrow(GuiGraphicsExtractor g, int x, int y, int part, int whole) {
        int filled = whole <= 0 ? 0 : Math.clamp(22L * part / whole, 0, 22);
        for (int i = 0; i < 22; i++) {
            int r = i < 15 ? 2 : 21 - i;
            g.fill(x + i, y + 7 - r, x + i + 1, y + 8 + r, i < filled ? 0xFFF0F0F0 : 0xFF7A7E86);
        }
    }
}
