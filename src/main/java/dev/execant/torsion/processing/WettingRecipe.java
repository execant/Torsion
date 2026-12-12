/*
 * Wetter recipe: an item soaked in a measure of a fluid until it turns
 * into another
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
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * @param time ticks it soaks at the least speed; faster shafts take less,
 *             see {@link WetterBlockEntity}
 */
public record WettingRecipe(Ingredient input, Fluid fluid, int amount, ItemStackTemplate result, int time)
        implements Recipe<WettingRecipe.Input> {
    public static final MapCodec<WettingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("input").forGetter(WettingRecipe::input),
            BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(WettingRecipe::fluid),
            ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(WettingRecipe::amount),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(WettingRecipe::result),
            ExtraCodecs.POSITIVE_INT.fieldOf("time").forGetter(WettingRecipe::time)
    ).apply(i, WettingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, WettingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, WettingRecipe::input,
            ByteBufCodecs.registry(Registries.FLUID), WettingRecipe::fluid,
            ByteBufCodecs.VAR_INT, WettingRecipe::amount,
            ItemStackTemplate.STREAM_CODEC, WettingRecipe::result,
            ByteBufCodecs.VAR_INT, WettingRecipe::time,
            WettingRecipe::new);

    public static final RecipeSerializer<WettingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    /** The item on the wetter and the fluid it holds. */
    public record Input(ItemStack item, Fluid fluid) implements RecipeInput {
        @Override
        public ItemStack getItem(int index) {
            return item;
        }

        @Override
        public int size() {
            return 1;
        }
    }

    @Override
    public boolean matches(Input in, Level level) {
        return input.test(in.item()) && in.fluid().isSame(fluid);
    }

    @Override
    public ItemStack assemble(Input in) {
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
    public RecipeSerializer<WettingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<WettingRecipe> getType() {
        return TorsionRecipes.WETTING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.WETTER_BOOK.get();
    }
}
