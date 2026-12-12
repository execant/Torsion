/*
 * Solar tower torque and water use
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.solar;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SolarTowerTest {
    @Test
    void torqueGrowsWithMirrorsAndTowers() {
        assertEquals(27, SolarTowerBlockEntity.torque(1, 3, 8));
        assertEquals(13, SolarTowerBlockEntity.torque(0.5F, 3, 8));
        assertEquals(SolarTowerBlockEntity.MAX_TORQUE, SolarTowerBlockEntity.torque(1, 32, 1000));
    }

    /* 10 + 16 log2 P, rounded up to tens, hundreds or thousands as it grows */
    @Test
    void waterUseRoundsUp() {
        assertEquals(10, SolarTowerBlockEntity.consumption(1));
        assertEquals(60, SolarTowerBlockEntity.consumption(8));
        assertEquals(300, SolarTowerBlockEntity.consumption(512 * 27));
    }
}
