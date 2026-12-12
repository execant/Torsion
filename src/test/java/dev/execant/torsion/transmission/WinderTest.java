/*
 * Coil winder pace and snapping odds
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import net.minecraft.world.Difficulty;

class WinderTest {
    @Test
    void firstTurnsGoOnEveryTick() {
        assertEquals(0, WinderBlockEntity.windTicks(0, 1));
        assertEquals(0, WinderBlockEntity.windTicks(1, 1));
    }

    /* log2 of the turns over log2 of the speed, both rounded down */
    @Test
    void tighterCoilsAndSlowerShaftsTakeLonger() {
        assertEquals(14, WinderBlockEntity.windTicks(16384, 1));
        assertEquals(1, WinderBlockEntity.windTicks(16384, 1023));
        assertEquals(1, WinderBlockEntity.windTicks(16384, 1024));
        assertEquals(0, WinderBlockEntity.windTicks(3, 1024));
    }

    @Test
    void snapOddsGrowWithTheTurns() {
        assertEquals(0.05 / 2, WinderBlockEntity.snapChance(32768, Difficulty.NORMAL), 1e-12);
        assertEquals(0.15, WinderBlockEntity.snapChance(65536, Difficulty.HARD), 1e-12);
        assertEquals(0.01, WinderBlockEntity.snapChance(65536, Difficulty.PEACEFUL), 1e-12);
    }
}
