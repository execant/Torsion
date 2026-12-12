/*
 * Integrated gearbox: a gear unit in a housing that an engine takes into
 * itself while stopped. Filled at a filling station with 500 mB of
 * lubricant it multiplies the engine's torque by its ratio and divides its
 * speed; with liquid nitrogen the other way round
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import java.util.function.Consumer;

import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.UpgradeItem;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

public final class IntegratedGearboxItem extends UpgradeItem implements FuelHolder {
    public static final int CAPACITY = 500;

    private final int ratio;

    public IntegratedGearboxItem(int ratio, Properties props) {
        super(props);
        this.ratio = ratio;
    }

    /** Gear ratio, 0 for a bare housing. */
    public int ratio() {
        return ratio;
    }

    /** What an engine takes from {@code stack}: the ratio for torque, its negative for speed, 0 if not full. */
    public static int gear(ItemStack stack) {
        if (!(stack.getItem() instanceof IntegratedGearboxItem g) || g.ratio == 0 || !FuelHolder.full(stack)) {
            return 0;
        }
        return FuelHolder.fuel(stack).getFluid().isSame(TorsionFluids.LUBRICANT.source().get()) ? g.ratio : -g.ratio;
    }

    /** The gauge line for an engine geared by {@code gear}, if it is. */
    public static void gauge(int gear, Consumer<Component> out) {
        if (gear != 0) {
            out.accept(PowerGaugeItem.line(gear > 0 ? "gear.torque" : "gear.speed", Math.abs(gear)));
        }
    }

    /** Speed out of an engine geared by {@code gear}, as {@link #gear} gives it. */
    public static int speed(int gear, int omega) {
        return gear > 0 ? omega / gear : omega * Math.max(1, -gear);
    }

    /** Torque out of an engine geared by {@code gear}. */
    public static int torque(int gear, int torque) {
        return gear > 0 ? torque * gear : torque / Math.max(1, -gear);
    }

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return ratio > 0 && (fluid.isSame(TorsionFluids.LUBRICANT.source().get())
                || fluid.isSame(TorsionFluids.LIQUID_NITROGEN.source().get()));
    }
}
