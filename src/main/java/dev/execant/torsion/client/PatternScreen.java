/*
 * Crafting pattern screen: the mode button, the input limit with its
 * steps, and the grid with what it makes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.tool.PatternMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class PatternScreen extends MachineScreen<PatternMenu> {
    public PatternScreen(PatternMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        /* The icon follows the mode, so extractMachine draws it */
        addToggle(new Toggle(6, 17, PatternMenu.MODE_BUTTON, ItemStack.EMPTY, () -> false,
                () -> menu.pattern().mode().title()));
    }

    @Override
    protected void init() {
        super.init();
        limitButton(38, "+", 1);
        limitButton(60, "-", 2);
    }

    /* Shift moves the limit by 64 and Ctrl by 16, as on the other number buttons */
    private void limitButton(int y, String label, int id) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> {
            int step = minecraft.hasShiftDown() ? 4 : minecraft.hasControlDown() ? 2 : 0;
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id + step);
        }).bounds(leftPos + 6, topPos + y, 18, 11)
                .tooltip(Tooltip.create(Component.translatable("gui.torsion.crafting_pattern.limit_steps"))).build());
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        CraftingPattern p = menu.pattern();
        String limit = p.limit() == CraftingPattern.MAX_LIMIT ? "∞" : Integer.toString(p.limit());
        g.item(p.mode().icon(), x + 7, y + 18);
        g.text(font, limit, x + 15 - font.width(limit) / 2, y + 50, INK, false);
        arrow(g, x + 92, y + 35, 0, 1);
        Component mode = p.mode().title();
        g.text(font, mode, x + 133 - font.width(mode) / 2, y + 58, INK, false);
    }
}
