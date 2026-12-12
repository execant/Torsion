/*
 * Friction heater heat and furnace speed
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import dev.execant.torsion.power.Drive;

class FrictionHeaterTest {
    /* 3 log2(1024) log2(256) */
    @Test
    void heatGrowsWithSpeedAndTorque() {
        assertEquals(240, FrictionHeaterBlockEntity.heating(new Drive(256, 1024)));
        assertEquals(0, FrictionHeaterBlockEntity.heating(new Drive(256, 1)));
    }

    @Test
    void furnacesSpeedUpPast500Degrees() {
        assertEquals(1, FrictionHeaterBlockEntity.speed(499));
        assertEquals(2, FrictionHeaterBlockEntity.speed(500));
        assertEquals(1 + 32, FrictionHeaterBlockEntity.speed(1500));
        assertEquals(FrictionHeaterBlockEntity.MAX_TEMPERATURE, FrictionHeaterBlockEntity.speed(2000));
    }
}
