/*
 * Hydrokinetic engine output from the height of the fall
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class HydroEngineTest {
    private static final int WATER = 1000;

    @Test
    void tallerFallsGiveMore() {
        double v = HydroEngineBlockEntity.velocity(16, WATER);
        assertEquals(5.763, v, 0.001);
        assertEquals(11, HydroEngineBlockEntity.speed(v));
        assertEquals(2075, HydroEngineBlockEntity.torque(v, WATER));
        double low = HydroEngineBlockEntity.velocity(2, WATER);
        assertEquals(2, HydroEngineBlockEntity.speed(low));
        assertEquals(91, HydroEngineBlockEntity.torque(low, WATER));
    }

    @Test
    void ratingCapsAFullFall() {
        double v = HydroEngineBlockEntity.velocity(64, WATER);
        assertEquals(32, HydroEngineBlockEntity.speed(v));
        assertEquals(16384, HydroEngineBlockEntity.torque(v, WATER));
    }

    @Test
    void thickFluidsFallSlower() {
        assertTrue(HydroEngineBlockEntity.velocity(16, 6000) < HydroEngineBlockEntity.velocity(16, WATER) / 1.9);
    }

    @Test
    void bedrockShaftBearsFourTimesAsMuch() {
        assertFalse(HydroEngineBlockEntity.tears(4 * 16384, false));
        assertTrue(HydroEngineBlockEntity.tears(4 * 16384 + 1, false));
        assertFalse(HydroEngineBlockEntity.tears(16 * 16384, true));
    }
}
