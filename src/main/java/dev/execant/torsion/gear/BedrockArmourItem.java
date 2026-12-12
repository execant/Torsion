/*
 * Bedrock armour: never wears, comes enchanted, and stands far more harm
 * than its points would; a whole suit caps each blow its wearer takes,
 * and the helmet can be fitted with night vision and a visor
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.Map;

import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public class BedrockArmourItem extends Item implements BedrockGear.Enchanted {
    /*
     * Each point of bedrock armour takes off a 35th of a blow, a 75th of harm that passes armour by;
     * other armour worn with it takes a 25th a point, as all armour once did
     */
    private static final float SHARE = 35;
    private static final float SHARE_UNBLOCKABLE = 75;
    private static final float OTHER_SHARE = 25;
    /* A whole suit takes no blow over 5, and none at all of 1 or less, save drowning or hunger */
    private static final float SUIT_CAP = 5;
    private static final float SUIT_IGNORES = 1;
    private static final float OVERWHELMING = 1000;

    private final ArmorType type;

    public BedrockArmourItem(ArmorType type, Properties p) {
        super(p);
        this.type = type;
    }

    @Override
    public Map<ResourceKey<Enchantment>, Integer> enchantments() {
        return switch (type) {
            case HELMET -> Map.of(Enchantments.PROJECTILE_PROTECTION, 4, Enchantments.RESPIRATION, 3);
            case CHESTPLATE -> Map.of(Enchantments.BLAST_PROTECTION, 4);
            case LEGGINGS -> Map.of(Enchantments.FIRE_PROTECTION, 4);
            case BOOTS, BODY -> Map.of(Enchantments.FEATHER_FALLING, 4);
        };
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        BedrockGear.keep(stack, level, owner);
        if (slot == EquipmentSlot.HEAD && !stack.isEmpty() && stack.has(TorsionComponents.NIGHT_VISION)
                && owner instanceof LivingEntity e) {
            NightSight.grant(e);
        }
    }

    /** Endermen take no offence at a player looking at them through a visor. */
    public static void onEnderManAnger(EnderManAngerEvent event) {
        if (event.getPlayer().getItemBySlot(EquipmentSlot.HEAD).has(TorsionComponents.VISOR)) {
            event.setCanceled(true);
        }
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        return BedrockGear.keepDropped(stack, entity);
    }

    private static int points(LivingEntity e) {
        int n = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                    && e.getItemBySlot(slot).getItem() instanceof BedrockArmourItem a) {
                n += BedrockGear.ARMOUR.defense().getOrDefault(a.type, 0);
            }
        }
        return n;
    }

    public static int pieces(LivingEntity e) {
        int n = 0;
        for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                    && e.getItemBySlot(slot).getItem() instanceof BedrockArmourItem) {
                n++;
            }
        }
        return n;
    }

    public static boolean fullSuit(LivingEntity e) {
        return pieces(e) == 4;
    }

    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        DamageSource source = event.getSource();
        int points = points(e);
        if (points == 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        if (e instanceof Player && fullSuit(e) && event.getAmount() < OVERWHELMING) {
            float capped = Math.min(event.getAmount(), SUIT_CAP);
            boolean needful = source.is(DamageTypes.DROWN) || source.is(DamageTypes.STARVE);
            if (source.is(DamageTypes.CACTUS) || (capped <= SUIT_IGNORES && !needful)) {
                event.setCanceled(true);
                return;
            }
            event.setAmount(capped);
        }
        if (source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            if (e instanceof Player) {
                event.setAmount(event.getAmount() * (1 - Math.min(1, points / SHARE_UNBLOCKABLE)));
            }
            return;
        }
        int others = Math.max(0, e.getArmorValue() - points);
        float share = Math.min(1, points / SHARE + others / OTHER_SHARE);
        event.addReductionModifier(DamageContainer.Reduction.ARMOR, (c, r) -> c.getNewDamage() * share);
    }
}
