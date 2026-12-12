/*
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class ShaftMaterialTest {
    /* Limits from docs/spec/power.md */
    @ParameterizedTest
    @CsvSource({
        "WOOD, 278, 3577",
        "STONE, 958, 11561",
        "STEEL, 6711, 57005",
        "TUNGSTEN, 9587, 314244",
        "DIAMOND, 69508, 4121484",
    })
    void limitsMatchSpec(ShaftMaterial m, int torque, int omega) {
        assertEquals(torque, (int) m.maxTorque());
        assertEquals(omega, (int) m.maxOmega());
    }

    @ParameterizedTest
    @CsvSource({"WOOD", "STONE", "STEEL", "TUNGSTEN", "DIAMOND"})
    void failsJustPastEachLimit(ShaftMaterial m) {
        int torque = (int) m.maxTorque();
        int omega = (int) m.maxOmega();
        assertFalse(m.failsByTorque(torque));
        assertTrue(m.failsByTorque(torque + 1));
        assertFalse(m.failsBySpeed(omega));
        assertTrue(m.failsBySpeed(omega + 1));
    }

    @Test
    void bedrockNeverFails() {
        assertFalse(ShaftMaterial.BEDROCK.failsByTorque(Drive.LIMIT));
        assertFalse(ShaftMaterial.BEDROCK.failsBySpeed(Drive.LIMIT));
    }
}
