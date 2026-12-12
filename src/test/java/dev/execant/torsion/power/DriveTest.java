/*
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DriveTest {
    private static final Drive DC = new Drive(4, 256);

    @Test
    void reductionKeepsPower() {
        Drive out = DC.reduced(4);
        assertEquals(new Drive(16, 64), out);
        assertEquals(DC.power(), out.power());
    }

    @Test
    void overdriveTruncatesTorque() {
        assertEquals(new Drive(1, 1024), DC.overdriven(4));
        assertEquals(Drive.NONE, DC.overdriven(8));
    }

    @Test
    void reductionBelowOneRadianKeepsTorque() {
        assertEquals(new Drive(64, 0), new Drive(4, 10).reduced(16));
    }

    @Test
    void saturatesAtLimit() {
        Drive huge = new Drive(Drive.LIMIT / 2 + 1, 8);
        assertTrue(huge.saturates(2, true));
        assertEquals(new Drive(Drive.LIMIT, 4), huge.reduced(2));
        assertFalse(huge.saturates(2, false));
    }

    @Test
    void powerDoesNotOverflow() {
        assertEquals(1024L * 65536, new Drive(1024, 65536).power());
        assertEquals((long) Drive.LIMIT * Drive.LIMIT, new Drive(Drive.LIMIT, Drive.LIMIT).power());
    }
}
