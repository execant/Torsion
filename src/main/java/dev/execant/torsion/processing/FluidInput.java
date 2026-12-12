/*
 * The fluid a machine holds, as a recipe input
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public record FluidInput(Fluid fluid) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public int size() {
        return 0;
    }

    /* Not empty, or recipe lookups would pass it over */
    @Override
    public boolean isEmpty() {
        return fluid.isSame(Fluids.EMPTY);
    }
}
