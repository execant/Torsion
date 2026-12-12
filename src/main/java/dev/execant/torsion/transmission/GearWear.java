/*
 * Gearbox wear rules that do not depend on the world
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static dev.execant.torsion.power.ShaftMaterial.BEDROCK;
import static dev.execant.torsion.power.ShaftMaterial.DIAMOND;
import static dev.execant.torsion.power.ShaftMaterial.STEEL;
import static dev.execant.torsion.power.ShaftMaterial.STONE;
import static dev.execant.torsion.power.ShaftMaterial.TUNGSTEN;
import static dev.execant.torsion.power.ShaftMaterial.WOOD;

import dev.execant.torsion.power.ShaftMaterial;

public final class GearWear {
    /** Starvation stops adding damage here; heat does not. */
    public static final int MAX_DAMAGE = 480;
    /** Ticks between lubricant draws. */
    public static final int DRAW_INTERVAL = 80;

    private static final double BEARING_SAVING = 0.25;
    private static final double BEARING_COST = 1.0;

    private GearWear() {
    }

    public static boolean needsLubricant(ShaftMaterial m) {
        return m == STONE || m == STEEL || m == TUNGSTEN || m == DIAMOND;
    }

    public static int capacity(ShaftMaterial m) {
        return switch (m) {
            case STONE -> 8000;
            case STEEL, TUNGSTEN -> 24000;
            case DIAMOND -> 1000;
            default -> 0;
        };
    }

    public static boolean acceptsBearing(ShaftMaterial box, ShaftMaterial bearing) {
        return box != WOOD && box != BEDROCK && bearing != WOOD && bearing.ordinal() <= box.ordinal() + 2;
    }

    /** Diamond and harder bearings need no lubricant at all. */
    public static boolean consumesLubricant(ShaftMaterial box, ShaftMaterial bearing) {
        return (box == STONE || box == STEEL || box == TUNGSTEN) && bearing.ordinal() < DIAMOND.ordinal();
    }

    /** A bedrock bearing keeps even a dry gearbox from wearing. */
    public static boolean starves(ShaftMaterial box, ShaftMaterial bearing) {
        return needsLubricant(box) && bearing != BEDROCK;
    }

    static double bearingFactor(ShaftMaterial box, ShaftMaterial bearing) {
        int k = bearing.ordinal() - box.ordinal();
        return Math.max(0.1, 1 + (k > 0 ? -BEARING_SAVING * k : -k * BEARING_COST));
    }

    private static double log2(double x) {
        return Math.log(x) / Math.log(2);
    }

    private static double rate(ShaftMaterial box, int omega) {
        return switch (box) {
            case STONE -> Math.max(1, 1 + omega / 8192.0);
            case TUNGSTEN -> Math.min(1, 0.5 + Math.max(0, (log2(omega) - 2) / 32));
            default -> 1;
        };
    }

    /** Millibuckets drawn every {@link #DRAW_INTERVAL} ticks at input speed {@code omega}. */
    public static int draw(ShaftMaterial box, ShaftMaterial bearing, int omega) {
        double base = rate(box, omega) * log2(omega) / 4;
        if (bearing != box) {
            base *= bearingFactor(box, bearing);
        }
        return Math.max(1, (int) base);
    }

    public static double torqueFactor(int damage) {
        return Math.pow(0.99, damage);
    }

    public static int damagePercent(int damage) {
        return (int) (100 * (1 - torqueFactor(damage)));
    }

    /** Wood always heats while turning; stone only when fast. */
    public static boolean heats(ShaftMaterial m, int omega) {
        return m == WOOD || m == STONE && omega >= 8192;
    }

    /** Wood and stone wear above 90 °C. */
    public static boolean softensWhenHot(ShaftMaterial m) {
        return m == WOOD || m == STONE;
    }

    /**
     * Light and power warm the gears above their measured temperature:
     * block light above 10, and one degree per doubling of power past 128 kW.
     */
    public static int effectiveTemperature(int temperature, int blockLight, long power) {
        int t = temperature + Math.max(0, blockLight - 10);
        if (power >= 131072) {
            t += 63 - Long.numberOfLeadingZeros(power / 131072);
        }
        return t;
    }

    /** Factor dividing the output speed of a lubricated gearbox when cold. */
    public static double coldDivisor(int effective) {
        return effective <= -20 ? Math.pow(1.4, -(effective + 20) / 40.0) : 1;
    }

    /** Chance per tick that a cold wood gearbox cracks a tooth. */
    public static double frostChance(int effective) {
        return effective <= -15 ? Math.min(1, (-effective - 15) * 0.025) : 0;
    }
}
