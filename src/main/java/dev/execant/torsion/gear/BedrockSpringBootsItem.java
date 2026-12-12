/*
 * Bedrock spring boots: bedrock boots with springs that never run down
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.ArmorType;

public final class BedrockSpringBootsItem extends BedrockArmourItem {
    public BedrockSpringBootsItem(Properties p) {
        super(ArmorType.BOOTS, p);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        super.inventoryTick(stack, level, owner, slot);
        if (slot == EquipmentSlot.FEET && !stack.isEmpty() && owner instanceof LivingEntity e) {
            SpringBootsItem.bounce(e);
        }
    }
}
