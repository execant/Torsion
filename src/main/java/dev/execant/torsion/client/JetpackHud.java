/*
 * The worn jetpack on the client: its lift and push from the keys held,
 * and a fuel gauge at the left edge of the screen
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.Locale;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.gear.Jetpack;
import dev.execant.torsion.item.FuelHolder;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

final class JetpackHud {
    private static final int HEIGHT = 64;
    private static final int WIDTH = 8;
    private static final int X = 4;

    private JetpackHud() {
    }

    static void tick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof LocalPlayer p && p == Minecraft.getInstance().player) {
            ItemStack pack = p.getItemBySlot(EquipmentSlot.CHEST);
            if (pack.getItem() instanceof Jetpack) {
                Jetpack.fly(p, pack, p.input.keyPresses);
            }
        }
    }

    static void register(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Torsion.id("jetpack_fuel"), JetpackHud::render);
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        ItemStack pack = mc.player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(pack.getItem() instanceof Jetpack j)) {
            return;
        }
        int fuel = FuelHolder.amount(pack);
        int top = g.guiHeight() / 2 - HEIGHT / 2;
        int level = HEIGHT * fuel / j.capacity();
        g.fill(X - 1, top - 1, X + WIDTH + 1, top + HEIGHT + 1, 0xC0101010);
        g.fill(X, top + HEIGHT - level, X + WIDTH, top + HEIGHT, Jetpack.jetFuelled(pack) ? 0xC0E8913A : 0xC0D8DCE0);
        g.text(mc.font, String.format(Locale.ROOT, "%d%%", Math.round(100F * fuel / j.capacity())), 1, top - 10,
                0xFFFFFFFF);
        g.text(mc.font, fuel + " mB", 1, top + HEIGHT + 3, 0xFFFFFFFF);
    }
}
