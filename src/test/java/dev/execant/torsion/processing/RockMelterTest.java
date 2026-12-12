/*
 * Rock melter temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RockMelterTest {
    /* log2 of 262 144 W is 18 */
    @Test
    void powerHeatsItByItsLogarithm() {
        assertEquals(24 + 18 - 1, RockMelterBlockEntity.nextTemperature(24, 262_144, 24));
        assertEquals(24, RockMelterBlockEntity.nextTemperature(24, 0, 24));
    }

    /* Where 64 log2 P over the surroundings balances the loss */
    @Test
    void settlesSixtyFourDegreesAPowerOfTwoAbove() {
        int t = 24;
        for (int i = 0; i < 5000; i++) {
            t = RockMelterBlockEntity.nextTemperature(t, 262_144, 24);
        }
        assertEquals(24 + 64 * 18, t, 64);
    }
}
