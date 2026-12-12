/*
 * CVT automatic ratio against worked cases
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CvtTest {
    @Test
    void withinAFactorOfTwoStaysAtOne() {
        assertEquals(1, CvtBlockEntity.autoRatio(64, 64, 32));
        assertEquals(1, CvtBlockEntity.autoRatio(127, 64, 32));
    }

    /* 64 N·m against a 16 N·m target leaves room for four times the speed */
    @Test
    void spareTorqueBuysSpeed() {
        assertEquals(4, CvtBlockEntity.autoRatio(64, 16, 32));
    }

    @Test
    void shortTorqueIsMultiplied() {
        assertEquals(-16, CvtBlockEntity.autoRatio(4, 64, 32));
    }

    @Test
    void beltsCapTheMultiplier() {
        assertEquals(-8, CvtBlockEntity.autoRatio(4, 64, 8));
    }
}
