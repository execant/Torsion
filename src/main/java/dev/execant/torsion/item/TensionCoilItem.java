/*
 * Tension coils: springs wound by a coil winder that hand the work back
 * to whatever unwinds them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class TensionCoilItem extends Item {
    /** Most turns a coil takes. */
    public static final int MAX_CHARGE = 32000;

    private final boolean bedrock;

    public TensionCoilItem(Properties props, boolean bedrock) {
        super(props.stacksTo(1));
        this.bedrock = bedrock;
    }

    /** Torque per turn to wind it, and ticks per turn it lasts, in multiples of the plain coil's. */
    public int stiffness() {
        return bedrock ? 16 : 1;
    }

    /** How much harder it drives when it unwinds. */
    public int scale() {
        return bedrock ? 4 : 1;
    }

    /** Only plain coils can snap while being wound. */
    public boolean breakable() {
        return !bedrock;
    }

    public static int charge(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(TorsionComponents.CHARGE, 0), 0, MAX_CHARGE);
    }

    public static void setCharge(ItemStack stack, int charge) {
        if (charge > 0) {
            stack.set(TorsionComponents.CHARGE, Math.min(charge, MAX_CHARGE));
        } else {
            stack.remove(TorsionComponents.CHARGE);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0F * charge(stack) / MAX_CHARGE);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x5AA0E6;
    }
}
