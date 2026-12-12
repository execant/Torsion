/*
 * Compactor pressure
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CompactorTest {
    @Test
    void torqueBuildsPressure() {
        assertEquals(101 + 1536, CompactorBlockEntity.nextPressure(101, 4096, true, false));
        assertEquals(101, CompactorBlockEntity.nextPressure(101, 4096, false, false));
    }

    @Test
    void pressureLeaksAwayFaster() {
        assertEquals(100_000 - (100_000 - 101) / 200, CompactorBlockEntity.nextPressure(100_000, 0, false, false));
        assertEquals(100_000 - (100_000 - 101) / 600, CompactorBlockEntity.nextPressure(100_000, 0, false, true));
    }

    /* Where gain matches leak: 101 + 25 600 log2 of the torque */
    @Test
    void settlesWhereLeakMeetsGain() {
        int p = 101;
        for (int i = 0; i < 20_000; i++) {
            p = CompactorBlockEntity.nextPressure(p, 4096, true, false);
        }
        assertEquals(101 + 25_600 * 12, p, 200);
    }

    @Test
    void laterStagesTakeLonger() {
        assertEquals(210, CompactorBlockEntity.duration(1).ticks(64));
        assertEquals(420, CompactorBlockEntity.duration(2).ticks(64));
    }
}
