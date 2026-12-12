/*
 * Bedrock tools and armour: they never wear, and those that come
 * enchanted break once the enchantments are taken off them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.Map;

import dev.execant.torsion.Torsion;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

public final class BedrockGear {
    /* Both left empty: nothing is beyond a bedrock tool, and nothing mends one */
    public static final TagKey<Block> NOTHING =
            TagKey.create(Registries.BLOCK, Torsion.id("incorrect_for_bedrock_tool"));
    public static final TagKey<Item> NO_REPAIRS = TagKey.create(Registries.ITEM, Torsion.id("repairs_bedrock_gear"));
    /* Each tool sets its own blow and its own speeds */
    public static final ToolMaterial TOOLS = new ToolMaterial(NOTHING, 1, 12, 0, 14, NO_REPAIRS);
    /* Any one piece stands its wearer against all knockback */
    public static final ArmorMaterial ARMOUR = new ArmorMaterial(1,
            Map.of(ArmorType.HELMET, 6, ArmorType.CHESTPLATE, 12, ArmorType.LEGGINGS, 10, ArmorType.BOOTS, 5),
            14, SoundEvents.ARMOR_EQUIP_NETHERITE, 0, 1, NO_REPAIRS,
            ResourceKey.create(EquipmentAssets.ROOT_ID, Torsion.id("bedrock")));
    private static final float DULLED_HURT = 10;

    /** Gear made enchanted, which breaks once those enchantments are taken off it. */
    public interface Enchanted {
        /** Each enchantment it must keep, with the least level it must keep it at. */
        Map<ResourceKey<Enchantment>, Integer> enchantments();
    }

    private BedrockGear() {
    }

    public static Item.Properties unbreakable(Item.Properties p) {
        return p.component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
    }

    /** A blow of {@code damage} on top of the fist's, at {@code speed} off the fist's pace. */
    public static ItemAttributeModifiers blow(float damage, float speed) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, damage,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, speed, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** {@code item} as made, with its enchantments if it comes with any. */
    public static ItemStack stack(Item item, HolderLookup.Provider lookup) {
        ItemStack stack = new ItemStack(item);
        if (item instanceof Enchanted e) {
            HolderLookup.RegistryLookup<Enchantment> all = lookup.lookupOrThrow(Registries.ENCHANTMENT);
            ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            e.enchantments().forEach((key, level) -> m.set(all.getOrThrow(key), level));
            stack.set(DataComponents.ENCHANTMENTS, m.toImmutable());
        }
        return stack;
    }

    private static boolean intact(ItemStack stack, Enchanted e) {
        ItemEnchantments has = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        for (Map.Entry<ResourceKey<Enchantment>, Integer> need : e.enchantments().entrySet()) {
            int level = 0;
            for (Object2IntMap.Entry<Holder<Enchantment>> h : has.entrySet()) {
                if (h.getKey().is(need.getKey())) {
                    level = h.getIntValue();
                }
            }
            if (level < need.getValue()) {
                return false;
            }
        }
        return true;
    }

    /* Called each tick it is carried: a dulled piece breaks and hurts whoever holds it */
    static void keep(ItemStack stack, ServerLevel level, Entity owner) {
        if (!(stack.getItem() instanceof Enchanted e) || intact(stack, e)) {
            return;
        }
        stack.setCount(0);
        level.playSound(null, owner, SoundEvents.ITEM_BREAK.value(), owner.getSoundSource(), 1, 1);
        owner.hurtServer(level, level.damageSources().generic(), DULLED_HURT);
        if (owner instanceof Player p) {
            p.sendSystemMessage(Component.translatable("message.torsion.dulled"));
        }
    }

    /* A dulled piece left lying breaks too */
    static boolean keepDropped(ItemStack stack, ItemEntity entity) {
        if (stack.getItem() instanceof Enchanted e && !intact(stack, e)
                && entity.level() instanceof ServerLevel level) {
            level.playSound(null, entity, SoundEvents.ITEM_BREAK.value(), entity.getSoundSource(), 1, 1);
            entity.discard();
            return true;
        }
        return false;
    }
}
