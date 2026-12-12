/*
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RefrigeratorTest {
    @Test
    void nitrogenGrowsWithTheSquareOfTheTorque() {
        assertEquals(0, RefrigeratorBlockEntity.perIce(2047));
        assertEquals(100, RefrigeratorBlockEntity.perIce(2048));
        assertEquals(100, RefrigeratorBlockEntity.perIce(4095));
        assertEquals(400, RefrigeratorBlockEntity.perIce(4096));
        assertEquals(1600, RefrigeratorBlockEntity.perIce(8192));
        assertEquals(2000, RefrigeratorBlockEntity.perIce(10240));
        assertEquals(2000, RefrigeratorBlockEntity.perIce(1 << 20));
    }
}
