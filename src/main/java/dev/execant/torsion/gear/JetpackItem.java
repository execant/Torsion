/*
 * The bare jetpack, and the one built into a steel chestplate
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class JetpackItem extends Item implements Jetpack {
    private final boolean steel;

    public JetpackItem(boolean steel, Properties p) {
        super(p.stacksTo(1));
        this.steel = steel;
    }

    @Override
    public Item plate() {
        return steel ? TorsionItems.STEEL_CHESTPLATE.get() : Items.AIR;
    }

    @Override
    public Item ingot() {
        return TorsionItems.STEEL_INGOT.get();
    }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        return Jetpack.foldWings(p, p.getItemInHand(hand)) ? InteractionResult.SUCCESS : super.use(level, p, hand);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        if (slot == EquipmentSlot.CHEST && owner instanceof ServerPlayer p) {
            Jetpack.serve(p, stack);
        }
    }
}
