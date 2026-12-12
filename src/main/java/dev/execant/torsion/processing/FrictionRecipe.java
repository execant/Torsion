/*
 * Friction heater recipe: smelted in a furnace it heats, at or above a temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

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
 * @param duration smelting ticks at the slowest
 */
public record FrictionRecipe(Ingredient input, ItemStackTemplate result, int temperature, int duration)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<FrictionRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("input").forGetter(FrictionRecipe::input),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(FrictionRecipe::result),
            ExtraCodecs.POSITIVE_INT.fieldOf("temperature").forGetter(FrictionRecipe::temperature),
            ExtraCodecs.POSITIVE_INT.fieldOf("duration").forGetter(FrictionRecipe::duration)
    ).apply(i, FrictionRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, FrictionRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, FrictionRecipe::input,
            ItemStackTemplate.STREAM_CODEC, FrictionRecipe::result,
            ByteBufCodecs.VAR_INT, FrictionRecipe::temperature,
            ByteBufCodecs.VAR_INT, FrictionRecipe::duration,
            FrictionRecipe::new);

    public static final RecipeSerializer<FrictionRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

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
    public RecipeSerializer<FrictionRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<FrictionRecipe> getType() {
        return TorsionRecipes.FRICTION.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.FRICTION_BOOK.get();
    }
}
