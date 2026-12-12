/*
 * What a foundry offers its recipes: work grid, additives, temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.foundry;

import java.util.List;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeInput;

/** Slots 0-8 are the grid, row by row; 9-11 the additives, top to bottom. */
public record FoundryInput(List<ItemStack> grid, List<ItemStack> additives, int temperature)
        implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return index < 9 ? grid.get(index) : additives.get(index - 9);
    }

    @Override
    public int size() {
        return 12;
    }

    public CraftingInput gridAsCrafting() {
        return CraftingInput.of(3, 3, grid);
    }
}
