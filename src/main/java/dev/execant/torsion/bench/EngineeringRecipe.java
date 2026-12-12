/*
 * Shaped recipe that only the engineering bench crafts
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.bench;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

public record EngineeringRecipe(ShapedRecipePattern pattern, ItemStackTemplate result)
        implements Recipe<CraftingInput> {
    public static final MapCodec<EngineeringRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ShapedRecipePattern.MAP_CODEC.forGetter(EngineeringRecipe::pattern),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(EngineeringRecipe::result)
    ).apply(i, EngineeringRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, EngineeringRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    ShapedRecipePattern.STREAM_CODEC, EngineeringRecipe::pattern,
                    ItemStackTemplate.STREAM_CODEC, EngineeringRecipe::result,
                    EngineeringRecipe::new);

    public static final RecipeSerializer<EngineeringRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(CraftingInput in, Level level) {
        return pattern.matches(in);
    }

    @Override
    public ItemStack assemble(CraftingInput in) {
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
    public RecipeSerializer<EngineeringRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<EngineeringRecipe> getType() {
        return TorsionRecipes.ENGINEERING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.BENCH_BOOK.get();
    }
}
