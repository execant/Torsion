/*
 * Power bus sharing and gearing
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import dev.execant.torsion.power.Drive;

class PowerBusTest {
    @Test
    void torqueIsSharedAndSpeedIsNot() {
        assertEquals(new Drive(21, 16), PowerBusBlockEntity.geared(new Drive(64, 16), 3, 1, false));
    }

    @Test
    void gearUnitsTradeSpeedForTorque() {
        assertEquals(new Drive(10, 32), PowerBusBlockEntity.geared(new Drive(64, 16), 3, 2, true));
        assertEquals(new Drive(84, 4), PowerBusBlockEntity.geared(new Drive(64, 16), 3, 4, false));
    }

    @Test
    void tooLittleToShareIsNothing() {
        assertEquals(Drive.NONE, PowerBusBlockEntity.geared(new Drive(2, 16), 3, 1, false));
        assertEquals(Drive.NONE, PowerBusBlockEntity.geared(new Drive(64, 1), 1, 2, false));
    }
}
