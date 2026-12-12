/*
 * Night vision goggles: let their wearer see in the dark while their
 * spring lasts, a kJ every 8 seconds or so
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.TensionCoilItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

public final class NightVisionGogglesItem extends ChargeableItem {
    /* One tick in this many takes a kJ */
    public static final int DRAIN_ODDS = 160;

    public NightVisionGogglesItem(Properties p) {
        super(p.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Torsion.id("night_vision_goggles")))
                .build()));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (slot != EquipmentSlot.HEAD || !(owner instanceof LivingEntity e) || TensionCoilItem.charge(stack) <= 0) {
            return;
        }
        NightSight.grant(e);
        if (level.getRandom().nextInt(DRAIN_ODDS) == 0) {
            drain(stack, 1);
            if (e instanceof Player p) {
                ready(stack, p);
            }
        }
    }
}
