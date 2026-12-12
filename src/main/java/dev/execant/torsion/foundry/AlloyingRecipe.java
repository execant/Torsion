/*
 * Foundry recipe: a main item in the grid, treated with additives
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.foundry;

import java.util.List;
import java.util.Optional;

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
import net.minecraft.world.level.Level;

/**
 * Every filled grid slot must hold the main item and counts once. At least
 * {@code count} must be there, or exactly that many when {@code exact}; the
 * results are given per {@code count} of them. An additive slot the recipe
 * does not use must be empty.
 */
public record AlloyingRecipe(Ingredient main, int count, boolean exact, Optional<Additive> primary,
        Optional<Additive> secondary, Optional<Additive> tertiary, int temperature,
        List<ItemStackTemplate> results, float bonus, float experience) implements Recipe<FoundryInput> {
    public static final MapCodec<AlloyingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("main").forGetter(AlloyingRecipe::main),
            ExtraCodecs.intRange(1, 9).optionalFieldOf("count", 1).forGetter(AlloyingRecipe::count),
            Codec.BOOL.optionalFieldOf("exact", false).forGetter(AlloyingRecipe::exact),
            Additive.CODEC.optionalFieldOf("primary").forGetter(AlloyingRecipe::primary),
            Additive.CODEC.optionalFieldOf("secondary").forGetter(AlloyingRecipe::secondary),
            Additive.CODEC.optionalFieldOf("tertiary").forGetter(AlloyingRecipe::tertiary),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("temperature").forGetter(AlloyingRecipe::temperature),
            ExtraCodecs.nonEmptyList(ItemStackTemplate.CODEC.listOf()).fieldOf("results")
                    .forGetter(AlloyingRecipe::results),
            Codec.floatRange(0, 1).optionalFieldOf("bonus", 0.0F).forGetter(AlloyingRecipe::bonus),
            Codec.floatRange(0, 10).optionalFieldOf("experience", 0.0F).forGetter(AlloyingRecipe::experience)
    ).apply(i, AlloyingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, AlloyingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, AlloyingRecipe::main,
            ByteBufCodecs.VAR_INT, AlloyingRecipe::count,
            ByteBufCodecs.BOOL, AlloyingRecipe::exact,
            ByteBufCodecs.optional(Additive.STREAM_CODEC), AlloyingRecipe::primary,
            ByteBufCodecs.optional(Additive.STREAM_CODEC), AlloyingRecipe::secondary,
            ByteBufCodecs.optional(Additive.STREAM_CODEC), AlloyingRecipe::tertiary,
            ByteBufCodecs.VAR_INT, AlloyingRecipe::temperature,
            ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()), AlloyingRecipe::results,
            ByteBufCodecs.FLOAT, AlloyingRecipe::bonus,
            ByteBufCodecs.FLOAT, AlloyingRecipe::experience,
            AlloyingRecipe::new);

    public static final RecipeSerializer<AlloyingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    public List<Optional<Additive>> additives() {
        return List.of(primary, secondary, tertiary);
    }

    /** Main items in the grid, or 0 if any other item is there. */
    public int mainCount(FoundryInput in) {
        int n = 0;
        for (ItemStack s : in.grid()) {
            if (s.isEmpty()) {
                continue;
            }
            if (!main.test(s)) {
                return 0;
            }
            n++;
        }
        return n;
    }

    public int produced(FoundryInput in) {
        return mainCount(in) / count;
    }

    /** Several results fill the output slots, so they must start empty. */
    public boolean needsEmptyOutput() {
        return results.size() > 1;
    }

    @Override
    public boolean matches(FoundryInput in, Level level) {
        int n = mainCount(in);
        if (in.temperature() < temperature || (exact ? n != count : n < count)) {
            return false;
        }
        List<Optional<Additive>> needs = additives();
        for (int i = 0; i < needs.size(); i++) {
            ItemStack slot = in.additives().get(i);
            if (needs.get(i).map(a -> !a.accepts(slot)).orElse(!slot.isEmpty())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(FoundryInput in) {
        return results.getFirst().create();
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
    public RecipeSerializer<AlloyingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<AlloyingRecipe> getType() {
        return TorsionRecipes.ALLOYING.get();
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
