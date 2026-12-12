/*
 * Performance engine additives and cooling
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PerformanceEngineTest {
    @Test
    void coolsFasterTheHotterItIs() {
        assertEquals(400 - 3, PerformanceEngineBlockEntity.cooled(400, 20));
        assertEquals(200 - 3, PerformanceEngineBlockEntity.cooled(200, 20));
        assertEquals(100 - 8, PerformanceEngineBlockEntity.cooled(100, 20));
        assertEquals(40 - 10, PerformanceEngineBlockEntity.cooled(40, 20));
        assertEquals(20, PerformanceEngineBlockEntity.cooled(24, 20));
    }
}
