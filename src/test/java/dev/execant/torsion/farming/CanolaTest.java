/*
 * Canola harvests
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import net.minecraft.util.RandomSource;

class CanolaTest {
    /* (1 or 2) times (2 to 14) seeds */
    @Test
    void grownPlantDropsTwoToTwentySix() {
        RandomSource r = RandomSource.create(42);
        int least = Integer.MAX_VALUE;
        int most = 0;
        for (int i = 0; i < 10_000; i++) {
            int n = CanolaBlock.harvest(0, r);
            least = Math.min(least, n);
            most = Math.max(most, n);
        }
        assertTrue(least == 2 && most == 26, least + " to " + most);
    }

    @Test
    void fortuneNeverDropsFewer() {
        RandomSource r = RandomSource.create(7);
        for (int i = 0; i < 1000; i++) {
            assertTrue(CanolaBlock.harvest(3, r) >= 6);
        }
    }
}
