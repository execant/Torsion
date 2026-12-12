/*
 * The kinds of pipe, by what they carry and what they join
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.Direction;
import net.minecraft.world.level.material.Fluid;

public enum PipeKind {
    /** Steel pipe: water, lava and anything else that is not a fuel or lubricant. */
    PIPE,
    /** Obsidian line for ethanol and jet fuel. */
    FUEL_LINE,
    /** Wooden hose for lubricant; it burns. */
    HOSE,
    /** Bedrock pipe: anything, at any pressure, nearly any heat. */
    BEDROCK,
    /** Carries anything; with a redstone signal it draws from the machines and tanks it touches. */
    VALVE,
    /** Carries anything past machines and other bypasses, joining only the bypass it was placed against. */
    BYPASS,
    /** Takes from pipes at its sides and gives only downward, or upward with a redstone signal. */
    SEPARATOR,
    /** Draws from the machines and tanks it touches and gives only to pipes. */
    SUCTION;

    private static final int MAX_PRESSURE = 2_400_000;
    /* Pipe walls give way when what they carry is hotter than this */
    private static final int MAX_TEMPERATURE = 2500;
    private static final int BEDROCK_MAX_TEMPERATURE = 5000;

    public boolean accepts(Fluid f) {
        boolean fuel = isFuel(f);
        boolean lubricant = f.isSame(TorsionFluids.LUBRICANT.source().get());
        return switch (this) {
            case PIPE -> !fuel && !lubricant;
            case FUEL_LINE -> fuel;
            case HOSE -> lubricant;
            case BEDROCK, VALVE, BYPASS, SEPARATOR, SUCTION -> true;
        };
    }

    private static boolean isFuel(Fluid f) {
        return f.isSame(TorsionFluids.ETHANOL.source().get()) || f.isSame(TorsionFluids.JET_FUEL.source().get());
    }

    /** Whether a pipe of this kind and one of {@code other} may pass fluid between them. */
    public boolean joins(PipeKind other) {
        if (special() || other.special()) {
            return !special() || !other.special() || this == BYPASS && other == BYPASS
                    || this == VALVE && other == SEPARATOR || this == SEPARATOR && other == VALVE;
        }
        return this == other || plain() && other.plain();
    }

    /* Steel and bedrock pipes join each other */
    private boolean plain() {
        return this == PIPE || this == BEDROCK;
    }

    /* The fittings join every ordinary pipe, line and hose */
    private boolean special() {
        return ordinal() >= VALVE.ordinal();
    }

    /** Whether it takes from a pipe on {@code side}. */
    public boolean receives(Direction side) {
        return this == SEPARATOR ? side.getAxis().isHorizontal() : this != SUCTION;
    }

    /** Whether it gives to a pipe on {@code side}, {@code powered} by redstone or not. */
    public boolean emits(Direction side, boolean powered) {
        return this != SEPARATOR || side == (powered ? Direction.UP : Direction.DOWN);
    }

    /** Whether it draws from machines and tanks, {@code powered} by redstone or not. */
    public boolean draws(boolean powered) {
        return switch (this) {
            case VALVE -> powered;
            case BYPASS, SEPARATOR -> false;
            default -> true;
        };
    }

    /** Whether it fills machines and tanks. */
    public boolean feeds() {
        return !special();
    }

    /** Whether it reaches machines at all, to draw from or to fill. */
    public boolean touchesMachines() {
        return this != BYPASS && this != SEPARATOR;
    }

    public int maxPressure() {
        return this == BEDROCK || special() ? Integer.MAX_VALUE : MAX_PRESSURE;
    }

    /** Hottest content in °C before the pipe melts, or none for those that do not. */
    public int maxTemperature() {
        return switch (this) {
            case PIPE -> MAX_TEMPERATURE;
            case BEDROCK -> BEDROCK_MAX_TEMPERATURE;
            default -> Integer.MAX_VALUE;
        };
    }
}
