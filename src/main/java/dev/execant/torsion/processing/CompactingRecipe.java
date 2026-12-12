/*
 * Compactor recipe: four of an item in, a stack out, at a pressure and temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * @param pressure    kPa needed, at least
 * @param temperature °C needed, at least
 * @param stage       1 to 4: how long it takes, longer for the denser forms of carbon
 */
public record CompactingRecipe(Ingredient input, ItemStackTemplate result, int pressure, int temperature, int stage)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<CompactingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("input").forGetter(CompactingRecipe::input),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CompactingRecipe::result),
            ExtraCodecs.POSITIVE_INT.fieldOf("pressure").forGetter(CompactingRecipe::pressure),
            Codec.INT.fieldOf("temperature").forGetter(CompactingRecipe::temperature),
            Codec.intRange(1, 4).optionalFieldOf("stage", 1).forGetter(CompactingRecipe::stage)
    ).apply(i, CompactingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CompactingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CompactingRecipe::input,
            ItemStackTemplate.STREAM_CODEC, CompactingRecipe::result,
            ByteBufCodecs.VAR_INT, CompactingRecipe::pressure,
            ByteBufCodecs.VAR_INT, CompactingRecipe::temperature,
            ByteBufCodecs.VAR_INT, CompactingRecipe::stage,
            CompactingRecipe::new);

    public static final RecipeSerializer<CompactingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(SingleRecipeInput in, Level level) {
        return input.test(in.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput in) {
        return result.create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<CompactingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<CompactingRecipe> getType() {
        return TorsionRecipes.COMPACTING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.COMPACTOR_BOOK.get();
    }
}
