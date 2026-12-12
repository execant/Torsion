/*
 * Engineering bench screen
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.bench.BenchMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BenchScreen extends MachineScreen<BenchMenu> {
    public BenchScreen(BenchMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        addToggle(new Toggle(89, 56, BenchMenu.TAKE_APART_BUTTON, new ItemStack(Items.SHEARS), () -> false,
                () -> Component.translatable("gui.torsion.engineering_bench.take_apart")));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        arrow(g, x + 64, y + 35, 0, 1);
    }
}
