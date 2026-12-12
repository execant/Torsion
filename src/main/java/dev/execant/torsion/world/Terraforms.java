/*
 * The biome changes a terraformer can make, each with the power, water
 * and seed stock it takes per 4x4 column
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

public final class Terraforms {
    /** An item that must be on hand for a change, used up with the given chance. */
    public record Need(Item item, float chance) {
    }

    public record Change(ResourceKey<Biome> from, ResourceKey<Biome> to, long power, int water, List<Need> needs) {
    }

    /** Every biome that takes part in a change, in a fixed order the menu can index. */
    public static final List<ResourceKey<Biome>> BIOMES = List.of(Biomes.DESERT, Biomes.SAVANNA, Biomes.PLAINS,
            Biomes.FOREST, Biomes.JUNGLE, Biomes.SWAMP, Biomes.OCEAN, Biomes.FROZEN_OCEAN, Biomes.WINDSWEPT_HILLS,
            Biomes.SNOWY_PLAINS, Biomes.MUSHROOM_FIELDS, Biomes.TAIGA, Biomes.SNOWY_TAIGA, Biomes.DARK_FOREST,
            Biomes.BIRCH_FOREST, Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.BADLANDS, Biomes.DEEP_OCEAN);

    public static final List<Change> CHANGES = new ArrayList<>();

    /* Later variants of a biome change as the biome they come from */
    private static final Map<ResourceKey<Biome>, ResourceKey<Biome>> PARENTS = Map.ofEntries(
            Map.entry(Biomes.SUNFLOWER_PLAINS, Biomes.PLAINS), Map.entry(Biomes.FLOWER_FOREST, Biomes.FOREST),
            Map.entry(Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.BIRCH_FOREST),
            Map.entry(Biomes.SPARSE_JUNGLE, Biomes.JUNGLE), Map.entry(Biomes.BAMBOO_JUNGLE, Biomes.JUNGLE),
            Map.entry(Biomes.SAVANNA_PLATEAU, Biomes.SAVANNA), Map.entry(Biomes.WINDSWEPT_SAVANNA, Biomes.SAVANNA),
            Map.entry(Biomes.WINDSWEPT_GRAVELLY_HILLS, Biomes.WINDSWEPT_HILLS),
            Map.entry(Biomes.WINDSWEPT_FOREST, Biomes.WINDSWEPT_HILLS),
            Map.entry(Biomes.ICE_SPIKES, Biomes.SNOWY_PLAINS),
            Map.entry(Biomes.OLD_GROWTH_SPRUCE_TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA),
            Map.entry(Biomes.ERODED_BADLANDS, Biomes.BADLANDS), Map.entry(Biomes.WOODED_BADLANDS, Biomes.BADLANDS),
            Map.entry(Biomes.MANGROVE_SWAMP, Biomes.SWAMP), Map.entry(Biomes.WARM_OCEAN, Biomes.OCEAN),
            Map.entry(Biomes.LUKEWARM_OCEAN, Biomes.OCEAN), Map.entry(Biomes.COLD_OCEAN, Biomes.OCEAN),
            Map.entry(Biomes.DEEP_LUKEWARM_OCEAN, Biomes.DEEP_OCEAN),
            Map.entry(Biomes.DEEP_COLD_OCEAN, Biomes.DEEP_OCEAN),
            Map.entry(Biomes.DEEP_FROZEN_OCEAN, Biomes.FROZEN_OCEAN));

    private static void add(ResourceKey<Biome> from, ResourceKey<Biome> to, long power, int water, Need... needs) {
        CHANGES.add(new Change(from, to, power, water, List.of(needs)));
    }

    private static Need need(Item item, float chance) {
        return new Need(item, chance);
    }

    static {
        add(Biomes.DESERT, Biomes.SAVANNA, 65536, 30, need(Items.SHORT_GRASS, 0.5F), need(Items.ACACIA_SAPLING, 0.05F));
        add(Biomes.SAVANNA, Biomes.PLAINS, 32768, 20, need(Items.SHORT_GRASS, 0.3F));
        add(Biomes.PLAINS, Biomes.FOREST, 131072, 10, need(Items.OAK_SAPLING, 0.5F), need(Items.BIRCH_SAPLING, 0.2F));
        add(Biomes.FOREST, Biomes.JUNGLE, 262144, 50, need(Items.OAK_SAPLING, 0.4F), need(Items.OAK_SAPLING, 0.6F),
                need(Items.FERN, 0.3F));
        add(Biomes.PLAINS, Biomes.SWAMP, 32768, 100, need(Items.OAK_SAPLING, 0.1F), need(Items.RED_MUSHROOM, 0.05F),
                need(Items.BROWN_MUSHROOM, 0.15F));
        add(Biomes.SWAMP, Biomes.OCEAN, 131072, 500);
        add(Biomes.OCEAN, Biomes.FROZEN_OCEAN, 1024, 0, need(Items.ICE, 1));
        add(Biomes.PLAINS, Biomes.WINDSWEPT_HILLS, 65536, 0, need(Items.OAK_SAPLING, 0.05F));
        add(Biomes.PLAINS, Biomes.SNOWY_PLAINS, 8192, 0, need(Items.SNOW_BLOCK, 1), need(Items.OAK_SAPLING, 0.05F));
        add(Biomes.SNOWY_PLAINS, Biomes.PLAINS, 524288, 0, need(Items.SHORT_GRASS, 0.7F));
        add(Biomes.OCEAN, Biomes.MUSHROOM_FIELDS, 1048576, 0, need(Items.DIRT, 1), need(Items.MYCELIUM, 1),
                need(Items.RED_MUSHROOM, 0.9F), need(Items.BROWN_MUSHROOM, 0.9F));
        add(Biomes.MUSHROOM_FIELDS, Biomes.WINDSWEPT_HILLS, 262144, 0, need(Items.GRASS_BLOCK, 0.125F),
                need(Items.OAK_SAPLING, 0.05F), need(Items.SHORT_GRASS, 0.25F));
        add(Biomes.FOREST, Biomes.TAIGA, 131072, 0, need(Items.SPRUCE_SAPLING, 0.25F));
        add(Biomes.FOREST, Biomes.SNOWY_TAIGA, 131072, 0, need(Items.SNOW_BLOCK, 0.3F),
                need(Items.SPRUCE_SAPLING, 0.25F));
        add(Biomes.FOREST, Biomes.DARK_FOREST, 65536, 40, need(Items.DARK_OAK_SAPLING, 0.5F));
        add(Biomes.FOREST, Biomes.BIRCH_FOREST, 32768, 0, need(Items.BIRCH_SAPLING, 0.25F));
        add(Biomes.TAIGA, Biomes.SNOWY_TAIGA, 32768, 0, need(Items.SNOW_BLOCK, 0.3F));
        add(Biomes.TAIGA, Biomes.SNOWY_PLAINS, 65536, 0, need(Items.SNOW_BLOCK, 1), need(Items.OAK_SAPLING, 0.05F));
        add(Biomes.TAIGA, Biomes.FOREST, 131072, 0, need(Items.OAK_SAPLING, 0.4F), need(Items.BIRCH_SAPLING, 0.1F));
        add(Biomes.TAIGA, Biomes.OLD_GROWTH_PINE_TAIGA, 32768, 20, need(Items.SPRUCE_SAPLING, 0.1F));
        add(Biomes.SNOWY_PLAINS, Biomes.FROZEN_OCEAN, 32768, 100, need(Items.ICE, 1));
        add(Biomes.PLAINS, Biomes.SAVANNA, 65536, 0, need(Items.ACACIA_SAPLING, 0.05F));
        add(Biomes.SAVANNA, Biomes.DESERT, 65536, 0, need(Items.SAND, 1), need(Items.SANDSTONE, 0.5F),
                need(Items.CACTUS, 0.1F));
        add(Biomes.FOREST, Biomes.PLAINS, 262144, 0, need(Items.SHORT_GRASS, 0.8F));
        add(Biomes.JUNGLE, Biomes.FOREST, 65536, 0, need(Items.OAK_SAPLING, 0.5F), need(Items.BIRCH_SAPLING, 0.2F));
        add(Biomes.SWAMP, Biomes.PLAINS, 262144, 0, need(Items.SHORT_GRASS, 0.8F), need(Items.DIRT, 0.8F));
        add(Biomes.OCEAN, Biomes.SWAMP, 524288, 0, need(Items.OAK_SAPLING, 0.1F), need(Items.RED_MUSHROOM, 0.05F),
                need(Items.BROWN_MUSHROOM, 0.15F), need(Items.GRASS_BLOCK, 0.125F));
        add(Biomes.FROZEN_OCEAN, Biomes.OCEAN, 524288, 0);
        add(Biomes.WINDSWEPT_HILLS, Biomes.PLAINS, 262144, 0, need(Items.SHORT_GRASS, 0.6F));
        add(Biomes.SNOWY_PLAINS, Biomes.TAIGA, 65536, 0, need(Items.SPRUCE_SAPLING, 0.4F));
        add(Biomes.FROZEN_OCEAN, Biomes.SNOWY_PLAINS, 65536, 0, need(Items.OAK_SAPLING, 0.05F), need(Items.DIRT, 1),
                need(Items.GRASS_BLOCK, 0.125F));
        add(Biomes.DESERT, Biomes.BADLANDS, 32768, 0, need(Items.CLAY, 0.2F));
        add(Biomes.OCEAN, Biomes.DEEP_OCEAN, 1024, 200);
        add(Biomes.BADLANDS, Biomes.DESERT, 16384, 0, need(Items.SAND, 0.5F), need(Items.SANDSTONE, 0.1F));
        add(Biomes.DARK_FOREST, Biomes.FOREST, 32768, 0, need(Items.OAK_SAPLING, 0.5F),
                need(Items.BIRCH_SAPLING, 0.2F));
        add(Biomes.BIRCH_FOREST, Biomes.FOREST, 32768, 0, need(Items.OAK_SAPLING, 0.5F));
    }

    private Terraforms() {
    }

    /** Which of {@link #BIOMES} a biome counts as, or null for one no change starts or ends in. */
    public static @Nullable ResourceKey<Biome> kind(Holder<Biome> biome) {
        ResourceKey<Biome> key = biome.unwrapKey().orElse(null);
        if (key == null) {
            return null;
        }
        key = PARENTS.getOrDefault(key, key);
        return BIOMES.contains(key) ? key : null;
    }

    /** The changes that start from {@code from}, in table order. */
    public static List<Change> from(ResourceKey<Biome> from) {
        return CHANGES.stream().filter(c -> c.from() == from).toList();
    }

    public static @Nullable Change find(@Nullable ResourceKey<Biome> from, @Nullable ResourceKey<Biome> to) {
        for (Change c : CHANGES) {
            if (c.from() == from && c.to() == to) {
                return c;
            }
        }
        return null;
    }
}
