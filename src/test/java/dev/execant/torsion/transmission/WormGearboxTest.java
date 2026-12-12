/*
 * Worm gearbox output against worked values of the friction rule
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.execant.torsion.power.Drive;
import org.junit.jupiter.api.Test;

class WormGearboxTest {
    @Test
    void lowSpeedsGainALittle() {
        assertEquals(1.08, WormGearboxBlockEntity.efficiency(32), 1e-9);
        assertEquals(1.0, WormGearboxBlockEntity.efficiency(128), 1e-9);
    }

    /* 256 rad/s: 4 rad/s before friction, 96 % of it after */
    @Test
    void dcEngine() {
        assertEquals(new Drive(256, 3), WormGearboxBlockEntity.drive(new Drive(4, 256)));
    }

    @Test
    void fastWormLosesAThird() {
        assertEquals(new Drive(64, 655), WormGearboxBlockEntity.drive(new Drive(1, 65536)));
    }

    @Test
    void tooSlowToTurn() {
        assertEquals(Drive.NONE, WormGearboxBlockEntity.drive(new Drive(64, 63)));
    }

    @Test
    void torqueSaturates() {
        assertEquals(Drive.LIMIT, WormGearboxBlockEntity.drive(new Drive(Drive.LIMIT / 32, 1024)).torque());
    }
}
