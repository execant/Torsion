/*
 * Fermenter speed against temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FermenterTest {
    @Test
    void fullSpeedAtTheBestTemperature() {
        assertEquals(1, FermenterBlockEntity.rate(25, true), 1e-9);
        assertEquals(1, FermenterBlockEntity.rate(35, false), 1e-9);
    }

    @Test
    void slowerAwayFromIt() {
        assertEquals(Math.pow(1 - 5 / 16.0, 0.2), FermenterBlockEntity.rate(30, true), 1e-9);
        assertEquals(Math.pow(1 - 15 / 16.0, 0.2), FermenterBlockEntity.rate(20, false), 1e-9);
    }

    @Test
    void crawlsOutsideTheUsefulRange() {
        assertEquals(0.1, FermenterBlockEntity.rate(10, true), 1e-9);
        assertEquals(0.05, FermenterBlockEntity.rate(60, false), 1e-9);
    }
}
