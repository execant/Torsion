/*
 * Alternating signal detection
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RedstoneCycleTest {
    private static RedstoneCycle fed(boolean... signal) {
        RedstoneCycle c = new RedstoneCycle();
        for (boolean on : signal) {
            c.update(on);
        }
        return c;
    }

    @Test
    void steadySignalsDoNotAlternate() {
        assertFalse(fed(true, true, true, true).alternating());
        assertFalse(fed(false, false, false).alternating());
    }

    @Test
    void needsThreeTicksToTell() {
        assertFalse(fed(true, false).alternating());
        assertTrue(fed(true, false, false).alternating());
    }

    @Test
    void aFourTickClockKeepsAlternating() {
        RedstoneCycle c = fed(true, true);
        for (int t = 2; t < 40; t++) {
            c.update(t / 2 % 2 == 0);
            assertTrue(c.alternating(), "tick " + t);
        }
    }

    @Test
    void aSlowClockDropsOutBetweenEdges() {
        assertFalse(fed(true, false, false, false, false).alternating());
    }

    @Test
    void aFittedClockRunsUntilASignalComes() {
        RedstoneCycle c = new RedstoneCycle();
        c.clock(true);
        c.update(false);
        assertTrue(c.alternating(), "first tick unpowered");
        for (int t = 0; t < 4; t++) {
            c.update(true);
        }
        assertFalse(c.alternating(), "steady signal");
        c.update(false);
        assertTrue(c.alternating(), "signal gone");
    }
}
