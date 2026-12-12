/*
 * Fractionator yield against pressure
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FractionatorTest {
    @Test
    void yieldAtTheKnownPressures() {
        assertEquals(0.01, FractionatorBlockEntity.yieldAt(0), 1e-9);
        assertEquals(0.05, FractionatorBlockEntity.yieldAt(100), 1e-9);
        assertEquals(1, FractionatorBlockEntity.yieldAt(720), 1e-9);
        assertEquals(2.5, FractionatorBlockEntity.yieldAt(1000), 1e-9);
    }

    @Test
    void yieldBetweenThemIsLinear() {
        assertEquals(0.075, FractionatorBlockEntity.yieldAt(140), 1e-9);
        assertEquals(2, FractionatorBlockEntity.yieldAt(925), 1e-9);
    }

    @Test
    void yieldHoldsOutsideTheRange() {
        assertEquals(0.01, FractionatorBlockEntity.yieldAt(-5), 1e-9);
        assertEquals(2.5, FractionatorBlockEntity.yieldAt(1200), 1e-9);
    }
}
