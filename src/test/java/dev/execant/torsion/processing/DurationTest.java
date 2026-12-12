/*
 * Operation times against shaft speed
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class DurationTest {
    private static final Duration GRINDER = new Duration(840, 60);

    @Test
    void fasterShaftsTakeFewerTicks() {
        assertEquals(840, GRINDER.ticks(1));
        assertEquals(240, GRINDER.ticks(1024));
        assertEquals(60, GRINDER.ticks(8192));
    }

    @Test
    void neverUnderOneTick() {
        assertEquals(1, GRINDER.ticks(16384));
        assertEquals(1, GRINDER.ticks(Integer.MAX_VALUE));
    }

    /* 840 / 60 = 14, so the second operation a tick comes at 2^15 rad/s */
    @Test
    void overrunPastTheKnee() {
        assertEquals(1, GRINDER.operations(16384));
        assertEquals(1, GRINDER.operations(32767));
        assertEquals(2, GRINDER.operations(32768));
        assertEquals(3, GRINDER.operations(65536));
        assertEquals(2, new Duration(800, 40).operations(1 << 21));
    }
}
