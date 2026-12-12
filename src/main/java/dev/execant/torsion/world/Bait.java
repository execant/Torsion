/*
 * What draws a kind of mob to a bait box, and what drives it off
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.item.crafting.Ingredient;

public record Bait(Ingredient attract, Ingredient repel) {
    public static final Codec<Bait> CODEC = RecordCodecBuilder.create(i -> i.group(
            Ingredient.CODEC.fieldOf("attract").forGetter(Bait::attract),
            Ingredient.CODEC.fieldOf("repel").forGetter(Bait::repel)).apply(i, Bait::new));
}
