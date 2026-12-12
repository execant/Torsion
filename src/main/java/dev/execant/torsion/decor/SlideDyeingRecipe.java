/*
 * A slide crafted with a dye comes out bearing another picture, moved on
 * through the 24 by an amount fixed for each dye
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public final class SlideDyeingRecipe extends CustomRecipe {
    public static final SlideDyeingRecipe INSTANCE = new SlideDyeingRecipe();
    public static final MapCodec<SlideDyeingRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, SlideDyeingRecipe> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<SlideDyeingRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC,
            STREAM_CODEC);
    public static final int PICTURES = 24;

    private SlideDyeingRecipe() {
    }

    /** The picture a slide showing {@code picture} turns to with {@code dye}: each dye a different step. */
    public static int dyed(int picture, DyeColor dye) {
        return (picture + (5 * dye.getId() + 3) % 16) % PICTURES;
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return input.ingredientCount() == 2 && !slide(input).isEmpty() && dye(input) != null;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack slide = slide(input);
        DyeColor dye = dye(input);
        if (slide.isEmpty() || dye == null) {
            return ItemStack.EMPTY;
        }
        ItemStack out = slide.copyWithCount(1);
        out.set(TorsionComponents.SLIDE.get(), dyed(slide.getOrDefault(TorsionComponents.SLIDE.get(), 0), dye));
        return out;
    }

    private static ItemStack slide(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).is(TorsionItems.SLIDE.get())) {
                return input.getItem(i);
            }
        }
        return ItemStack.EMPTY;
    }

    private static @Nullable DyeColor dye(CraftingInput input) {
        for (int i = 0; i < input.size(); i++) {
            DyeColor c = input.getItem(i).get(DataComponents.DYE);
            if (c != null) {
                return c;
            }
        }
        return null;
    }

    @Override
    public RecipeSerializer<SlideDyeingRecipe> getSerializer() {
        return SERIALIZER;
    }
}
