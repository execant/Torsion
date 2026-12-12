/*
 * Spring accumulator charging thresholds and torque cap
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AccumulatorTest {
    private static final long KILOJOULE = 20 * 1024;

    @Test
    void emptySpringTakesAnything() {
        assertEquals(1, AccumulatorBlockEntity.chargingPower(0));
        assertEquals(1, AccumulatorBlockEntity.chargingTorque(0, false));
        assertEquals(16, AccumulatorBlockEntity.chargingTorque(0, true));
    }

    /* log2 of 1024 J is 10: 10^4 W and 10^3 N·m, rounded up to powers of two, the torque halved */
    @Test
    void tighterSpringNeedsMore() {
        assertEquals(16384, AccumulatorBlockEntity.chargingPower(KILOJOULE));
        assertEquals(512, AccumulatorBlockEntity.chargingTorque(KILOJOULE, false));
    }

    @Test
    void torqueCapIsAQuarterRootOfJoules() {
        assertEquals(256, AccumulatorBlockEntity.torqueCap(20 * 1_000_000L));
        assertEquals(1, AccumulatorBlockEntity.torqueCap(20));
    }

    @Test
    void pseudoPowersOfTwo() {
        int[][] cases = {{1, 1}, {3, 3}, {5, 6}, {6, 6}, {7, 8}, {12, 12}, {13, 16}, {250, 256}};
        for (int[] c : cases) {
            assertEquals(c[1], AccumulatorBlockEntity.ceilPseudo2(c[0]), "ceilPseudo2(" + c[0] + ")");
        }
    }
}
