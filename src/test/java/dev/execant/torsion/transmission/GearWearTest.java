/*
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static dev.execant.torsion.power.ShaftMaterial.BEDROCK;
import static dev.execant.torsion.power.ShaftMaterial.DIAMOND;
import static dev.execant.torsion.power.ShaftMaterial.STEEL;
import static dev.execant.torsion.power.ShaftMaterial.STONE;
import static dev.execant.torsion.power.ShaftMaterial.TUNGSTEN;
import static dev.execant.torsion.power.ShaftMaterial.WOOD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.execant.torsion.power.ShaftMaterial;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GearWearTest {
    /* Millibuckets per draw, from docs/spec/materials.md */
    @ParameterizedTest
    @CsvSource({
        "STEEL, STEEL, 1024, 2",
        "STEEL, TUNGSTEN, 1024, 1",
        "STEEL, STONE, 1024, 5",
        "STONE, STONE, 16384, 10",
        "TUNGSTEN, TUNGSTEN, 1024, 1",
        "STEEL, STEEL, 1, 1",
    })
    void drawsLubricant(ShaftMaterial box, ShaftMaterial bearing, int omega, int mb) {
        assertEquals(mb, GearWear.draw(box, bearing, omega));
    }

    @Test
    void bearingsReachTwoTiersUp() {
        assertTrue(GearWear.acceptsBearing(STEEL, DIAMOND));
        assertFalse(GearWear.acceptsBearing(STEEL, BEDROCK));
        assertTrue(GearWear.acceptsBearing(STONE, TUNGSTEN));
        assertFalse(GearWear.acceptsBearing(STONE, DIAMOND));
        assertTrue(GearWear.acceptsBearing(DIAMOND, BEDROCK));
        assertTrue(GearWear.acceptsBearing(TUNGSTEN, STONE));
        assertFalse(GearWear.acceptsBearing(STEEL, WOOD));
        assertFalse(GearWear.acceptsBearing(WOOD, STONE));
        assertFalse(GearWear.acceptsBearing(BEDROCK, BEDROCK));
    }

    @Test
    void hardBearingsStopTheDraw() {
        assertTrue(GearWear.consumesLubricant(STEEL, TUNGSTEN));
        assertFalse(GearWear.consumesLubricant(STEEL, DIAMOND));
        assertFalse(GearWear.consumesLubricant(DIAMOND, DIAMOND));
        assertTrue(GearWear.starves(STEEL, DIAMOND));
        assertFalse(GearWear.starves(DIAMOND, BEDROCK));
        assertFalse(GearWear.starves(WOOD, WOOD));
    }

    @Test
    void damageReducesTorque() {
        assertEquals(0, GearWear.damagePercent(0));
        assertEquals(50, GearWear.damagePercent(69));
        assertEquals(99, GearWear.damagePercent(GearWear.MAX_DAMAGE));
    }

    @Test
    void lightAndPowerWarmTheGears() {
        assertEquals(-25, GearWear.effectiveTemperature(-30, 15, 0));
        assertEquals(-30, GearWear.effectiveTemperature(-30, 0, 131072));
        assertEquals(-27, GearWear.effectiveTemperature(-30, 0, 131072L * 8));
    }

    @Test
    void coldSlowsAndCracks() {
        assertEquals(1, GearWear.coldDivisor(-19));
        assertEquals(1.4, GearWear.coldDivisor(-60), 1e-9);
        assertEquals(0, GearWear.frostChance(-15));
        assertEquals(0.25, GearWear.frostChance(-25), 1e-9);
        assertEquals(1, GearWear.frostChance(-80));
    }
}
