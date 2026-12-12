/*
 * An additive slot requirement of an alloying recipe
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.foundry;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * {@code count} items must be present; each of them is used up per process
 * with probability clamp(rate * produced, rate, 1).
 */
public record Additive(Ingredient item, int count, float rate) {
    public static final Codec<Additive> CODEC = RecordCodecBuilder.create(i -> i.group(
            Ingredient.CODEC.fieldOf("item").forGetter(Additive::item),
            ExtraCodecs.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Additive::count),
            Codec.floatRange(0, 1).fieldOf("rate").forGetter(Additive::rate)
    ).apply(i, Additive::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, Additive> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, Additive::item,
            ByteBufCodecs.VAR_INT, Additive::count,
            ByteBufCodecs.FLOAT, Additive::rate,
            Additive::new);

    public boolean accepts(ItemStack stack) {
        return item.test(stack) && stack.getCount() >= count;
    }

    public float chance(int produced) {
        return Math.clamp(rate * produced, rate, 1.0F);
    }
}
