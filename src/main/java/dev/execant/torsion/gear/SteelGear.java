/*
 * Steel tools and armour: iron's kind, lasting longer and cutting quicker
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.Map;

import dev.execant.torsion.Torsion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class SteelGear {
    public static final TagKey<Item> INGOTS =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/steel"));
    /* Glass and the like, which the steel pickaxe goes through at a set speed */
    public static final TagKey<Block> GLASSY = TagKey.create(Registries.BLOCK, Torsion.id("glassy"));

    public static final int DURABILITY = 600;
    /* Iron's speed and damage, a fifth quicker and one point harder */
    public static final ToolMaterial TOOLS =
            new ToolMaterial(BlockTags.INCORRECT_FOR_IRON_TOOL, DURABILITY, 7.2F, 3.0F, 14, INGOTS);
    public static final ArmorMaterial ARMOUR = new ArmorMaterial(24,
            Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 7, ArmorType.LEGGINGS, 5, ArmorType.BOOTS, 3),
            9, SoundEvents.ARMOR_EQUIP_IRON, 0, 0, INGOTS,
            ResourceKey.create(EquipmentAssets.ROOT_ID, Torsion.id("steel")));

    public static final float GLASS_SPEED = 8;
    /* Leaves give way to the axe six times as fast, then the fifth more steel adds */
    public static final float LEAF_SPEED = 6 * 1.2F;

    private SteelGear() {
    }

    public static final class Pickaxe extends Item {
        public Pickaxe(Properties p) {
            super(p);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return state.is(GLASSY) ? GLASS_SPEED : super.getDestroySpeed(stack, state);
        }
    }

    public static final class Axe extends AxeItem {
        public Axe(Properties p) {
            super(TOOLS, 6, -3.1F, p);
        }

        @Override
        public float getDestroySpeed(ItemStack stack, BlockState state) {
            return state.is(BlockTags.LEAVES) ? LEAF_SPEED : super.getDestroySpeed(stack, state);
        }
    }
}
