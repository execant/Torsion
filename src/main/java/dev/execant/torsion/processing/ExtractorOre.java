/*
 * Ores the extractor breaks down, and what each stage makes of them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.Locale;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public enum ExtractorOre {
    COAL(0.5, null, 0),
    IRON(0.5, "tungsten", 0.025),
    GOLD(0.5, "silver", 0.125),
    REDSTONE(0.5, "aluminum", 0.25),
    LAPIS(0.5, "aluminum", 0.125),
    DIAMOND(0.5, null, 0),
    EMERALD(0.9, null, 0),
    QUARTZ(0.5, null, 0),
    COPPER(0.5, "gold", 0.25);

    /** The four stages, each made from the one before and the first from the ore. */
    public enum Stage {
        DUST, SLURRY, SOLUTION, FLAKES;

        public String suffix() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Chance each stage makes two instead of one. */
    public final double doubling;
    /** Ore whose flakes the last stage sometimes gives as well, by name; null for none. */
    public final @Nullable String bonus;
    public final double bonusChance;

    ExtractorOre(double doubling, @Nullable String bonus, double bonusChance) {
        this.doubling = doubling;
        this.bonus = bonus;
        this.bonusChance = bonusChance;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The item of {@code stage}, as registered: iron_ore_dust and the like. */
    public String item(Stage stage) {
        return id() + "_ore_" + stage.suffix();
    }

    /** The common tag of the ore blocks it is extracted from. */
    public TagKey<Item> oreTag() {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ores/" + id()));
    }

    /** Name of the item that bonus flakes are registered as. */
    public static String bonusFlakes(String bonus) {
        return bonus.equals("gold") ? GOLD.item(Stage.FLAKES) : bonus + "_flakes";
    }
}
