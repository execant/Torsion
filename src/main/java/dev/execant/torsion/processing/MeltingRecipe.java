/*
 * Rock melter recipe: one item into a fluid, once the melter is hot enough
 * and has put enough energy into it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * @param temperature °C the melter must be at to put energy in
 * @param energy      what one item takes, in watt-seconds; the melter counts
 *                    its power each tick against twenty times this
 */
public record MeltingRecipe(Ingredient input, Fluid fluid, int amount, int temperature, long energy)
        implements Recipe<SingleRecipeInput> {
    public static final MapCodec<MeltingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("input").forGetter(MeltingRecipe::input),
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(MeltingRecipe::fluid),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(MeltingRecipe::amount),
            Codec.INT.fieldOf("temperature").forGetter(MeltingRecipe::temperature),
            Codec.LONG.fieldOf("energy").forGetter(MeltingRecipe::energy)
    ).apply(i, MeltingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeltingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, MeltingRecipe::input,
            ByteBufCodecs.registry(Registries.FLUID), MeltingRecipe::fluid,
            ByteBufCodecs.VAR_INT, MeltingRecipe::amount,
            ByteBufCodecs.VAR_INT, MeltingRecipe::temperature,
            ByteBufCodecs.VAR_LONG, MeltingRecipe::energy,
            MeltingRecipe::new);

    public static final RecipeSerializer<MeltingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(SingleRecipeInput in, Level level) {
        return input.test(in.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput in) {
        return ItemStack.EMPTY;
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
    public RecipeSerializer<MeltingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<MeltingRecipe> getType() {
        return TorsionRecipes.MELTING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.ROCK_MELTER_BOOK.get();
    }
}
