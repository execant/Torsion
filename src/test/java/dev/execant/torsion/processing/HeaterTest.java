/*
 * Heater heat transfer
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeaterTest {
    @Test
    void passesLessOfAWideGap() {
        assertEquals(500 / 16, HeaterBlockEntity.passed(500));
        assertEquals(50 / 8, HeaterBlockEntity.passed(50));
        assertEquals(3, HeaterBlockEntity.passed(12));
        assertEquals(5, HeaterBlockEntity.passed(5));
    }
}
