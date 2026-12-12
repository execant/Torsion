/*
 * Dynamometer comparator scale
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DynamometerTest {
    @Test
    void anyPowerGivesASignal() {
        assertEquals(0, DynamometerBlockEntity.signal(0));
        assertEquals(1, DynamometerBlockEntity.signal(1));
    }

    @Test
    void fullScaleAtOneMegawatt() {
        assertEquals(7, DynamometerBlockEntity.signal(1L << 19));
        assertEquals(15, DynamometerBlockEntity.signal(1L << 20));
        assertEquals(15, DynamometerBlockEntity.signal(1L << 40));
    }
}
