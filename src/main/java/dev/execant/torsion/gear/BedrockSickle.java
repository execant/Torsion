/*
 * Bedrock sickle: reaches further than steel, comes with fortune V and
 * cuts leaves and plants whole, as shears do
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.Map;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

public final class BedrockSickle extends SickleItem implements BedrockGear.Enchanted {
    public BedrockSickle(Properties p) {
        super(6, 8, 7, 6, p);
    }

    @Override
    public Map<ResourceKey<Enchantment>, Integer> enchantments() {
        return Map.of(Enchantments.FORTUNE, 5);
    }

    @Override
    public boolean canPerformAction(ItemInstance stack, ItemAbility ability) {
        return ability == ItemAbilities.SHEARS_DIG || super.canPerformAction(stack, ability);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        BedrockGear.keep(stack, level, owner);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        return BedrockGear.keepDropped(stack, entity);
    }
}
