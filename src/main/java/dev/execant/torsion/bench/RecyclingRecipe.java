/*
 * Engineering bench recycling: steel parts back into scrap
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.bench;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/** Shapeless: the grid holds exactly these items, one per slot. */
public record RecyclingRecipe(List<Ingredient> ingredients, int scrap) implements Recipe<CraftingInput> {
    public static final MapCodec<RecyclingRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ExtraCodecs.nonEmptyList(Ingredient.CODEC.listOf(1, 9)).fieldOf("ingredients")
                    .forGetter(RecyclingRecipe::ingredients),
            ExtraCodecs.POSITIVE_INT.fieldOf("scrap").forGetter(RecyclingRecipe::scrap)
    ).apply(i, RecyclingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, RecyclingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), RecyclingRecipe::ingredients,
            ByteBufCodecs.VAR_INT, RecyclingRecipe::scrap,
            RecyclingRecipe::new);

    public static final RecipeSerializer<RecyclingRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(CraftingInput in, Level level) {
        if (in.ingredientCount() != ingredients.size()) {
            return false;
        }
        List<Ingredient> left = new ArrayList<>(ingredients);
        for (ItemStack s : in.items()) {
            if (s.isEmpty()) {
                continue;
            }
            int i = 0;
            while (i < left.size() && !left.get(i).test(s)) {
                i++;
            }
            if (i == left.size()) {
                return false;
            }
            left.remove(i);
        }
        return true;
    }

    /** Scrap in full stacks, then the remainder. */
    public List<ItemStack> split() {
        List<ItemStack> out = new ArrayList<>();
        ItemStack unit = new ItemStack(TorsionItems.SCRAP.get());
        for (int n = scrap; n > 0; n -= unit.getMaxStackSize()) {
            out.add(unit.copyWithCount(Math.min(n, unit.getMaxStackSize())));
        }
        return out;
    }

    @Override
    public ItemStack assemble(CraftingInput in) {
        return new ItemStack(TorsionItems.SCRAP.get(), Math.min(scrap, 64));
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
    public RecipeSerializer<RecyclingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<RecyclingRecipe> getType() {
        return TorsionRecipes.RECYCLING.get();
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
