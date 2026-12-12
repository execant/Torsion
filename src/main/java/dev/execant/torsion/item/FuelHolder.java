/*
 * Items with a fuel tank of their own, which the filling station fills
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

/** An item that keeps up to {@link #capacity()} mB of the fuels it {@link #accepts}, as its stored fluid. */
public interface FuelHolder {
    int capacity();

    boolean accepts(Fluid fluid);

    /** Whether {@code fluid} is one of the fuels such items carry: ethanol or jet fuel. */
    static boolean burns(Fluid fluid) {
        return fluid.isSame(TorsionFluids.ETHANOL.source().get())
                || fluid.isSame(TorsionFluids.JET_FUEL.source().get());
    }

    static FluidStack fuel(ItemStack stack) {
        return stack.getOrDefault(TorsionComponents.STORED_FLUID, SimpleFluidContent.EMPTY).copy();
    }

    static int amount(ItemStack stack) {
        return fuel(stack).getAmount();
    }

    static boolean full(ItemStack stack) {
        return stack.getItem() instanceof FuelHolder h && amount(stack) >= h.capacity();
    }

    /** Whether {@code stack} would take any of {@code fluid}. */
    static boolean takes(ItemStack stack, Fluid fluid) {
        if (!(stack.getItem() instanceof FuelHolder h) || !h.accepts(fluid)) {
            return false;
        }
        FluidStack held = fuel(stack);
        return held.getAmount() < h.capacity() && (held.isEmpty() || held.getFluid().isSame(fluid));
    }

    /** Puts up to {@code amount} of {@code fluid} in {@code stack}, returning how much went in. */
    static int fill(ItemStack stack, Fluid fluid, int amount) {
        if (!takes(stack, fluid)) {
            return 0;
        }
        int held = amount(stack);
        int n = Math.min(amount, ((FuelHolder) stack.getItem()).capacity() - held);
        set(stack, fluid, held + n);
        return n;
    }

    static void drain(ItemStack stack, int amount) {
        FluidStack held = fuel(stack);
        set(stack, held.getFluid(), held.getAmount() - amount);
    }

    static void set(ItemStack stack, Fluid fluid, int amount) {
        if (amount > 0) {
            stack.set(TorsionComponents.STORED_FLUID, SimpleFluidContent.copyOf(new FluidStack(fluid, amount)));
        } else {
            stack.remove(TorsionComponents.STORED_FLUID);
        }
    }
}
