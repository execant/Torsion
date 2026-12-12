/*
 * Aerosolizer screen: each chamber's doses in its potion's colour above
 * its slot
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.world.AerosolizerBlockEntity;
import dev.execant.torsion.world.AerosolizerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Inventory;

public final class AerosolizerScreen extends MachineScreen<AerosolizerMenu> {
    private static final int TOP = 18;
    private static final int HEIGHT = 32;

    public AerosolizerScreen(AerosolizerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    private static int colour(int effect) {
        MobEffect e = effect == 0 ? null : BuiltInRegistries.MOB_EFFECT.byId(effect - 1);
        return e == null ? 0xFF5E626A : 0xFF000000 | e.getColor();
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < AerosolizerBlockEntity.CHAMBERS; i++) {
            int c = colour(menu.effect(i));
            /* A single dose still shows as a line */
            int doses = menu.doses(i) == 0 ? 0 : Math.max(menu.doses(i), 2 * AerosolizerBlockEntity.CAPACITY / HEIGHT);
            gauge(g, x + 11 + i * 18, y + TOP, 10, HEIGHT, doses, AerosolizerBlockEntity.CAPACITY, c, c);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        for (int i = 0; i < AerosolizerBlockEntity.CHAMBERS; i++) {
            MobEffect e = menu.effect(i) == 0 ? null : BuiltInRegistries.MOB_EFFECT.byId(menu.effect(i) - 1);
            if (e != null && isHovering(11 + i * 18, TOP, 10, HEIGHT, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.aerosolizer.chamber",
                        e.getDisplayName(), menu.doses(i), AerosolizerBlockEntity.CAPACITY), mx, my);
            }
        }
    }
}
