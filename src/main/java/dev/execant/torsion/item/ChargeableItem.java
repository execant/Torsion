/*
 * Items worked by a wound spring of their own, its turns kept as charge
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import java.util.Set;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * An item whose charge, in kJ, the engineering bench swaps with a tension
 * coil's when the two lie alone in its grid; the bar shows what is left.
 */
public abstract class ChargeableItem extends Item {
    /* Charges at which the holder hears the spring is running down */
    private static final Set<Integer> LOW = Set.of(2, 4, 16, 32);

    protected ChargeableItem(Properties p) {
        super(p.stacksTo(1));
    }

    /** True when the spring has any charge, telling the holder when it is spent or nearly so. */
    public static boolean ready(ItemStack stack, Player player) {
        int c = TensionCoilItem.charge(stack);
        if (c <= 0) {
            player.sendSystemMessage(Component.translatable("message.torsion.charge.spent"));
            return false;
        }
        if (LOW.contains(c)) {
            player.sendSystemMessage(Component.translatable("message.torsion.charge.low", c));
        }
        return true;
    }

    public static void drain(ItemStack stack, int kj) {
        TensionCoilItem.setCharge(stack, TensionCoilItem.charge(stack) - kj);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * TensionCoilItem.charge(stack) / TensionCoilItem.MAX_CHARGE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x5AA0E6;
    }
}
