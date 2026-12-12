/*
 * Bedrock sword: comes with sharpness V and looting V, tears at the
 * armour it strikes, and a creature it kills gives up far more
 * experience and now and then its head
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

public final class BedrockSword extends Item implements BedrockGear.Enchanted {
    public static final float DAMAGE = 12;
    public static final int ARMOUR_WEAR = 100;
    private static final int HEAD_ONE_IN = 5;
    private static final int MAX_XP_TIMES = 10;

    public BedrockSword(Properties p) {
        super(p);
    }

    @Override
    public Map<ResourceKey<Enchantment>, Integer> enchantments() {
        return Map.of(Enchantments.SHARPNESS, 5, Enchantments.LOOTING, 5);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.isArmor()) {
                target.getItemBySlot(slot).hurtAndBreak(ARMOUR_WEAR, target, slot);
            }
        }
        if (!(attacker instanceof Player) || !target.isDeadOrDying()
                || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        if (level.getRandom().nextInt(HEAD_ONE_IN) == 0) {
            ItemStack head = head(target);
            if (head != null) {
                target.spawnAtLocation(level, head);
            }
        }
        if (target instanceof Mob) {
            int times = 1 + level.getRandom().nextInt(MAX_XP_TIMES);
            ExperienceOrb.award(level, target.position(), target.getExperienceReward(level, attacker) * times);
        }
    }

    private static @Nullable ItemStack head(LivingEntity e) {
        if (e instanceof Player p) {
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, ResolvableProfile.createResolved(p.getGameProfile()));
            return head;
        }
        EntityType<?> t = e.getType();
        Item item = t == EntityTypes.SKELETON ? Items.SKELETON_SKULL
                : t == EntityTypes.WITHER_SKELETON ? Items.WITHER_SKELETON_SKULL
                : t == EntityTypes.ZOMBIE ? Items.ZOMBIE_HEAD
                : t == EntityTypes.CREEPER ? Items.CREEPER_HEAD
                : t == EntityTypes.PIGLIN ? Items.PIGLIN_HEAD
                : null;
        return item == null ? null : new ItemStack(item);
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
