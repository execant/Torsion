/*
 * What belts and chains carry, dry and wet
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import dev.execant.torsion.power.Drive;

class PulleyTest {
    @Test
    void speedPastTheLimitKeepsTheRootOfTheExcess() {
        assertEquals(8192, PulleyBlockEntity.slip(8192, 8192));
        assertEquals(8192 + 30, PulleyBlockEntity.slip(8192 + 900, 8192));
    }

    @Test
    void dryBeltCarriesUpTo8192() {
        Drive d = PulleyBlockEntity.carry(PulleyKind.BELT, new Drive(10000, 64), false, false, 1);
        assertEquals(new Drive(8192, 64), d);
    }

    /* Wet: a quarter of the torque, and slipping from 2048 rad/s */
    @Test
    void wetBeltSlips() {
        Drive d = PulleyBlockEntity.carry(PulleyKind.BELT, new Drive(4096, 2048 + 16), true, false, 1);
        assertEquals(new Drive(2048, 2048 + 4), d);
    }

    @Test
    void splitDrivenEndHalvesTorque() {
        Drive d = PulleyBlockEntity.carry(PulleyKind.CHAIN, new Drive(100, 10), false, true, 1);
        assertEquals(new Drive(50, 10), d);
    }

    @Test
    void takeoffBeltMovesAFixedTorque() {
        assertEquals(new Drive(64, 10), PulleyBlockEntity.carry(PulleyKind.TAKEOFF, new Drive(500, 10), false,
                false, 1));
        assertEquals(new Drive(16, 7), PulleyBlockEntity.carry(PulleyKind.TAKEOFF, new Drive(500, 10), true,
                false, 0.75));
    }

    /* Past 65536 rad/s dry a chain slips above its own limit and flies apart; wet it slips from 16384 */
    @Test
    void dryChainSnapsWhenOverspeed() {
        assertFalse(PulleyBlockEntity.snaps(PulleyKind.CHAIN, 65536, false));
        assertTrue(PulleyBlockEntity.snaps(PulleyKind.CHAIN, 65537, false));
        assertFalse(PulleyBlockEntity.snaps(PulleyKind.CHAIN, 1 << 30, true));
        assertFalse(PulleyBlockEntity.snaps(PulleyKind.BELT, 1 << 30, false));
    }
}
