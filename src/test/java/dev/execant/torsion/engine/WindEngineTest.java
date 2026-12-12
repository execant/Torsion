/*
 * Wind engine obstruction penalty
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class WindEngineTest {
    private static double[] rows(int from, int to, double f) {
        double[] out = new double[WindEngineBlockEntity.REACH];
        Arrays.fill(out, from, to, f);
        return out;
    }

    @Test
    void openAirCostsNothing() {
        assertEquals(0, WindEngineBlockEntity.penalty(rows(0, 0, 0)));
    }

    @Test
    void aWallRightBehindStopsIt() {
        assertTrue(WindEngineBlockEntity.penalty(rows(0, 1, 1)) > 1);
    }

    @Test
    void farRowsWeighLittle() {
        assertEquals(0.075, WindEngineBlockEntity.penalty(rows(16, 32, 1)), 0.001);
        assertEquals(0.892, WindEngineBlockEntity.penalty(rows(0, 32, 1.0 / 7)), 0.001);
    }
}
