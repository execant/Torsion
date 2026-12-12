/*
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EngineTypeTest {
    @Test
    void dcEngineReachesFullSpeedInEightTicks() {
        int step = EngineType.spinUpStep(EngineType.DC.omega());
        assertEquals(32, step);
        int omega = 0;
        int ticks = 0;
        while (omega < EngineType.DC.omega()) {
            omega = Math.min(EngineType.DC.omega(), omega + step);
            ticks++;
        }
        assertEquals(8, ticks);
    }

    @Test
    void coastingSlowsByAFractionPlusOne() {
        assertEquals(254, EngineType.spinDown(256));
        assertEquals(0, EngineType.spinDown(1));
        assertEquals(65536 - 257, EngineType.spinDown(65536));
    }

    private static int ticksToStop(int omega) {
        int ticks = 0;
        while (omega > 0) {
            omega = EngineType.spinDown(omega);
            ticks++;
        }
        return ticks;
    }

    @Test
    void coastingTimes() {
        assertEquals(255, ticksToStop(EngineType.DC.omega()));
        assertEquals(1564, ticksToStop(EngineType.GAS_TURBINE.omega()));
    }

    @Test
    void ratedPower() {
        assertEquals(1024L, (long) EngineType.DC.torque() * EngineType.DC.omega());
        assertEquals(67_108_864L, (long) EngineType.GAS_TURBINE.torque() * EngineType.GAS_TURBINE.omega());
    }
}
