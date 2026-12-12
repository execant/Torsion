/*
 * Foundry recipe: a shaped pattern in the grid, made hot
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.foundry;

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
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/** Progress advances only on ticks that are multiples of {@code interval}. */
public record ForgingRecipe(ShapedRecipePattern pattern, ItemStackTemplate result, int temperature, int interval,
        float experience) implements Recipe<FoundryInput> {
    public static final MapCodec<ForgingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ShapedRecipePattern.MAP_CODEC.forGetter(ForgingRecipe::pattern),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(ForgingRecipe::result),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("temperature").forGetter(ForgingRecipe::temperature),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("interval", 1).forGetter(ForgingRecipe::interval),
            Codec.floatRange(0, 10).optionalFieldOf("experience", 0.0F).forGetter(ForgingRecipe::experience)
    ).apply(i, ForgingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ForgingRecipe> STREAM_CODEC = StreamCodec.composite(
            ShapedRecipePattern.STREAM_CODEC, ForgingRecipe::pattern,
            ItemStackTemplate.STREAM_CODEC, ForgingRecipe::result,
            ByteBufCodecs.VAR_INT, ForgingRecipe::temperature,
            ByteBufCodecs.VAR_INT, ForgingRecipe::interval,
            ByteBufCodecs.FLOAT, ForgingRecipe::experience,
            ForgingRecipe::new);

    public static final RecipeSerializer<ForgingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(FoundryInput in, Level level) {
        return in.temperature() >= temperature && pattern.matches(in.gridAsCrafting());
    }

    @Override
    public ItemStack assemble(FoundryInput in) {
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
    public RecipeSerializer<ForgingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<ForgingRecipe> getType() {
        return TorsionRecipes.FORGING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.FOUNDRY_BOOK.get();
    }
}
