/*
 * A machine with a temperature that cooling fins and heaters reach
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

public interface Heated {
    /** Degrees Celsius. */
    int temperature();

    void addTemperature(int degrees);

    /** Whether a cooling fin on it draws its heat. */
    default boolean finCooled() {
        return true;
    }

    /** Hottest it should run, in °C. */
    default int maxTemperature() {
        return Integer.MAX_VALUE;
    }

    /** Share of a friction heater's lead it takes up each tick; 0 if friction heaters cannot reach it. */
    default float frictionShare() {
        return 0;
    }
}
