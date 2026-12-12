/*
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class FlywheelMaterialTest {
    /* Limits from docs/spec/transmission.md */
    @ParameterizedTest
    @CsvSource({
        "WOOD, 2981, 4, 99.40",
        "STONE, 3265, 32, 372.76",
        "IRON, 9548, 128, 969.17",
        "GOLD, 1486, 1024, 2398.07",
        "TUNGSTEN, 16613, 2048, 1254.95",
        "DEPLETED_URANIUM, 6692, 1024, 2367.01",
    })
    void limitsMatchSpec(FlywheelMaterial m, int speed, int minTorque, double inertia) {
        assertEquals(speed, m.maxSpeed());
        assertEquals(minTorque, m.minTorque());
        assertEquals(inertia, m.inertia(), 0.01);
        assertFalse(m.bursts(speed));
        assertTrue(m.bursts(speed + 1));
    }

    @Test
    void bedrockNeverBursts() {
        assertFalse(FlywheelMaterial.BEDROCK.bursts(Integer.MAX_VALUE));
        assertEquals(16384, FlywheelMaterial.BEDROCK.minTorque());
    }
}
