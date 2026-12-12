/*
 * Bucket handling shared by the machines' fluid tanks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;

public final class Tank {
    public static final int BUCKET = 1000;

    private Tank() {
    }

    /** Swaps the bucket in {@code hand} for {@code into}, keeping it in creative. */
    public static void swap(Player player, InteractionHand hand, ItemStack stack, Item into) {
        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(into)));
    }

    /** Amount a {@code full} bucket in {@code stack} adds to a tank at {@code level} of {@code capacity}, or 0. */
    public static int pour(ItemStack stack, Item full, int level, int capacity) {
        return stack.is(full) && level + BUCKET <= capacity ? BUCKET : 0;
    }

    /** Whether an empty bucket in {@code stack} can draw a bucketful from a tank at {@code level}. */
    public static boolean draw(ItemStack stack, int level) {
        return stack.is(Items.BUCKET) && level >= BUCKET;
    }
}
