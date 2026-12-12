/*
 * Coordinates carried through portals
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PortalShaftsTest {
    @Test
    void intoTheNetherDividesByEight() {
        assertEquals(12, PortalShafts.scale(100, 1, 8));
        assertEquals(-2, PortalShafts.scale(-9, 1, 8));
        assertEquals(-1, PortalShafts.scale(-8, 1, 8));
    }

    @Test
    void outOfTheNetherMultipliesByEight() {
        assertEquals(96, PortalShafts.scale(12, 8, 1));
        assertEquals(-16, PortalShafts.scale(-2, 8, 1));
    }

    @Test
    void theEndKeepsCoordinates() {
        assertEquals(-37, PortalShafts.scale(-37, 1, 1));
    }
}
