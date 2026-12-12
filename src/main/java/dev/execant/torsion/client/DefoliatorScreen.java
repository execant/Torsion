/*
 * Defoliator screen: the potion and bottle slots, its reach and its poison
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.farming.DefoliatorBlockEntity;
import dev.execant.torsion.farming.DefoliatorMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class DefoliatorScreen extends MachineScreen<DefoliatorMenu> {
    private static final int POISON_X = 152;
    private static final int TOP = 17;
    private static final int HEIGHT = 54;

    public DefoliatorScreen(DefoliatorMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        arrow(g, x + DefoliatorMenu.POTION_X + 18, y + DefoliatorMenu.SLOT_Y, 0, 1);
        gauge(g, x + POISON_X, y + TOP, 10, HEIGHT, menu.get(DefoliatorBlockEntity.POISON),
                DefoliatorBlockEntity.CAPACITY, 0xFF3F6E22, 0xFF7DBA4A);
        Component reach = Component.translatable("gui.torsion.defoliator.range",
                menu.get(DefoliatorBlockEntity.RANGE));
        g.text(font, reach, x + imageWidth - 8 - font.width(reach), y + 6, INK, false);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(POISON_X, TOP, 10, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.defoliator.poison",
                    String.format("%,d", menu.get(DefoliatorBlockEntity.POISON)),
                    String.format("%,d", DefoliatorBlockEntity.CAPACITY)), mx, my);
        }
    }
}
