/*
 * A machine's crafting pattern slot: one pattern, kept for the machine's
 * own recipes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class PatternSlot extends Slot {
    private final CraftingPattern.Mode mode;

    public PatternSlot(Container container, int index, int x, int y, CraftingPattern.Mode mode) {
        super(container, index, x, y);
        this.mode = mode;
    }

    public static boolean fits(ItemStack stack, CraftingPattern.Mode mode) {
        return stack.is(TorsionItems.CRAFTING_PATTERN.get()) && CraftingPattern.of(stack).mode() == mode;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return fits(stack, mode);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
