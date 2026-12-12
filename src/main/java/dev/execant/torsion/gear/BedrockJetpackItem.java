/*
 * The jetpack built into a bedrock chestplate: armour that never wears,
 * on a pack that burns fuel twice as fast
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
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.level.Level;

public final class BedrockJetpackItem extends BedrockArmourItem implements Jetpack {
    public BedrockJetpackItem(Properties p) {
        super(ArmorType.CHESTPLATE, p);
    }

    @Override
    public Item plate() {
        return TorsionItems.BEDROCK_CHESTPLATE.get();
    }

    @Override
    public Item ingot() {
        return TorsionItems.named("bedrock_alloy_ingot");
    }

    @Override
    public int thirst() {
        return 2;
    }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        return Jetpack.foldWings(p, p.getItemInHand(hand)) ? InteractionResult.SUCCESS : super.use(level, p, hand);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        super.inventoryTick(stack, level, owner, slot);
        if (slot == EquipmentSlot.CHEST && !stack.isEmpty() && owner instanceof ServerPlayer p) {
            Jetpack.serve(p, stack);
        }
    }
}
