/*
 * Magnetizer timing
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MagnetizerTest {
    @Test
    void fasterShaftsWorkFaster() {
        assertEquals(400, MagnetizerBlockEntity.operationTicks(1));
        assertEquals(180, MagnetizerBlockEntity.operationTicks(2048));
        assertEquals(80, MagnetizerBlockEntity.operationTicks(65536));
    }

    @Test
    void neverFasterThanTwoTicks() {
        assertEquals(2, MagnetizerBlockEntity.operationTicks(1 << 20));
        assertEquals(2, MagnetizerBlockEntity.operationTicks(Integer.MAX_VALUE));
    }
}
