/*
 * Auto crafter screen: a request strip over each pattern, a light on each
 * output that just crafted, and the mode switch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import static dev.execant.torsion.processing.AutoCrafterBlockEntity.PATTERNS;

import dev.execant.torsion.processing.AutoCrafterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class AutoCrafterScreen extends MachineScreen<AutoCrafterMenu> {
    public AutoCrafterScreen(AutoCrafterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, AutoCrafterMenu.INVENTORY_Y + 82);
        addToggle(new Toggle(7, 103, AutoCrafterMenu.MODE_BUTTON, new ItemStack(Items.REPEATER), menu::continuous,
                () -> Component.translatable("gui.torsion.auto_crafter.mode_tip")));
    }

    private static int stripY(int pattern) {
        return AutoCrafterMenu.ROWS[pattern / 9];
    }

    private int hoveredStrip(double mx, double my) {
        for (int i = 0; i < PATTERNS && !menu.continuous(); i++) {
            if (isHovering(AutoCrafterMenu.x(i) - 1, stripY(i), 18, 4, mx, my)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int strip = hoveredStrip(event.x(), event.y());
        if (strip >= 0) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, strip);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int hovered = hoveredStrip(mx, my);
        for (int i = 0; i < PATTERNS; i++) {
            int sx = x + AutoCrafterMenu.x(i);
            if (!menu.continuous()) {
                int top = y + stripY(i);
                g.fill(sx - 1, top, sx + 17, top + 4, i == hovered ? 0xFFE0C060 : 0xFF9A7A3A);
                bevel(g, sx - 1, top, 18, 4, LIGHT, SHADOW);
            }
            if (menu.flashing(i)) {
                int oy = y + AutoCrafterMenu.y(i) + 18;
                g.fill(sx, oy, sx + 16, oy + 16, 0x6040E060);
            }
        }
        Component mode = Component.translatable(menu.continuous() ? "gui.torsion.auto_crafter.continuous"
                : "gui.torsion.auto_crafter.request");
        g.text(font, mode, x + 30, y + 104, INK, false);
        if (!menu.powered()) {
            g.text(font, Component.translatable("gui.torsion.auto_crafter.unpowered"), x + 30, y + 114, 0xFFA02020,
                    false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (hoveredStrip(mx, my) >= 0) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.auto_crafter.request_tip"), mx, my);
        }
    }
}
