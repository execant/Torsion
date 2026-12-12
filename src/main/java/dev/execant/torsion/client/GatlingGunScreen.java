/*
 * Gatling gun screen: the belt with its loading slot marked, the clip
 * beside it and a gauge running down while it reloads
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.defence.GatlingGunBlockEntity;
import dev.execant.torsion.defence.GatlingGunMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GatlingGunScreen extends MachineScreen<GatlingGunMenu> {
    private static final int LOAD_MARK = 0xFFD8A040;
    private static final int GAUGE_X = GatlingGunMenu.CLIP_X + 6;

    public GatlingGunScreen(GatlingGunMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 212, GatlingGunMenu.INVENTORY_Y + 82);
        inventoryLabelX = 26;
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        bevel(g, x + 6, y + GatlingGunMenu.BELT_Y - 2, 20, 20, LOAD_MARK, LOAD_MARK);
        int top = y + GatlingGunMenu.BELT_Y;
        g.text(font, Component.translatable("gui.torsion.gatling_gun.clip"), x + GatlingGunMenu.CLIP_X - 2,
                top + 15, INK, false);
        gauge(g, x + GAUGE_X, top + 48, 4, 22, menu.reload(), GatlingGunBlockEntity.RELOAD, 0xFFB04030, 0xFFE08050);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (menu.reload() > 0 && isHovering(GAUGE_X - 1, GatlingGunMenu.BELT_Y + 47, 6, 24, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.gatling_gun.reloading"), mx, my);
        }
    }
}
