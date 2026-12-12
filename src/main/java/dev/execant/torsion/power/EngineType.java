/*
 * Rated output of each engine
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

public enum EngineType {
    DC(256, 4),
    WIND(1024, 8),
    STEAM(512, 32),
    GASOLINE(512, 128),
    AC(256, 512),
    PERFORMANCE(1024, 256),
    HYDROKINETIC(32, 16384),
    MICROTURBINE(131072, 16),
    GAS_TURBINE(65536, 1024);

    private final int omega;
    private final int torque;

    EngineType(int omega, int torque) {
        this.omega = omega;
        this.torque = torque;
    }

    public int omega() {
        return omega;
    }

    public int torque() {
        return torque;
    }

    /** Ticks between fuel burns at speed, a quarter of that while starting; 0 if it burns nothing. */
    public int fuelTicks() {
        return switch (this) {
            case STEAM -> 18;
            case GASOLINE -> 12;
            case AC -> 600;
            case PERFORMANCE -> 6;
            case MICROTURBINE -> 48;
            case GAS_TURBINE -> 2;
            default -> 0;
        };
    }

    /** Whether an engine control unit below it can throttle it. */
    public boolean throttled() {
        return this == GASOLINE || this == PERFORMANCE || turbine();
    }

    public boolean turbine() {
        return this == MICROTURBINE || this == GAS_TURBINE;
    }

    /** Needs open air beside it: an engine under fluid with no air around it stops. */
    public boolean breathesAir() {
        return this == GASOLINE || this == PERFORMANCE || this == MICROTURBINE || this == GAS_TURBINE;
    }

    /** Has a screen of fuel gauges and slots. */
    public boolean hasMenu() {
        return this != DC && this != WIND && this != HYDROKINETIC;
    }

    /** Item slots on its screen. */
    public int slots() {
        return switch (this) {
            case STEAM, GASOLINE, AC -> 1;
            case PERFORMANCE -> 2;
            default -> 0;
        };
    }

    /** Speed gained per tick while starting toward {@code target}. */
    public static int spinUpStep(int target) {
        return (int) (4 * (Math.log(target + 1) / Math.log(2)));
    }

    /** Speed after one tick of coasting down from {@code omega}. */
    public static int spinDown(int omega) {
        return Math.max(0, omega - (omega / 256 + 1));
    }
}
