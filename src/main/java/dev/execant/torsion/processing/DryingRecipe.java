/*
 * Drying bed recipe: a measure of a fluid dried out into an item
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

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
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

public record DryingRecipe(Fluid fluid, int amount, ItemStackTemplate result)
        implements Recipe<FluidInput> {
    public static final MapCodec<DryingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(DryingRecipe::fluid),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(DryingRecipe::amount),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(DryingRecipe::result)
    ).apply(i, DryingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, DryingRecipe> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.registry(Registries.FLUID), DryingRecipe::fluid,
                    ByteBufCodecs.VAR_INT, DryingRecipe::amount,
                    ItemStackTemplate.STREAM_CODEC, DryingRecipe::result,
                    DryingRecipe::new);

    public static final RecipeSerializer<DryingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(FluidInput in, Level level) {
        return in.fluid().isSame(fluid);
    }

    @Override
    public ItemStack assemble(FluidInput in) {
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
    public RecipeSerializer<DryingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<DryingRecipe> getType() {
        return TorsionRecipes.DRYING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.DRYING_BED_BOOK.get();
    }
}
