/*
 * Aggregator condensation rate
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AggregatorTest {
    @Test
    void rateGrowsWithTheSquareOfTheTorque() {
        /* 4096 rad/s: 80 - 5 log2 4097 is just under 20, so 19 ticks */
        assertEquals(172, AggregatorTest.rate(64, 0.8));
        assertEquals(689, AggregatorTest.rate(128, 0.8));
    }

    @Test
    void dryAirStillGivesTheLeast() {
        assertEquals(0, AggregatorTest.rate(64, 0));
        /* Past 2^16 rad/s an operation takes a tick */
        assertEquals(2, AggregatorBlockEntity.rate(1 << 16, 64, 0));
    }

    private static int rate(double torque, double humidity) {
        return AggregatorBlockEntity.rate(4096, torque, humidity);
    }
}
