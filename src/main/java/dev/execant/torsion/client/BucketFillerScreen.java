/*
 * Bucket filler screen: its containers, tank and mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.piping.BucketFillerBlockEntity;
import dev.execant.torsion.piping.BucketFillerMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BucketFillerScreen extends MachineScreen<BucketFillerMenu> {
    private static final int TANK_X = 128;
    private static final int TOP = 17;
    private static final int HEIGHT = 52;

    public BucketFillerScreen(BucketFillerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        addToggle(new Toggle(152, TOP, BucketFillerMenu.MODE_BUTTON, new ItemStack(Items.WATER_BUCKET),
                menu::filling, () -> Component.translatable(menu.filling() ? "gui.torsion.bucket_filler.filling"
                        : "gui.torsion.bucket_filler.emptying")));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        gauge(g, x + TANK_X, y + TOP, 12, HEIGHT, menu.amount(), BucketFillerBlockEntity.CAPACITY,
                0xFF2B4FC4, 0xFF6F95F2);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        if (isHovering(TANK_X, TOP, 12, HEIGHT, mx, my)) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.fluid",
                    String.format("%,d", menu.amount()),
                    String.format("%,d", BucketFillerBlockEntity.CAPACITY)), mx, my);
        }
    }
}
