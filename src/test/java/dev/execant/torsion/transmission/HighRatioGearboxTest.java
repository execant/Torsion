/*
 * High-ratio gearbox lubricant use by output and difficulty
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import dev.execant.torsion.power.Drive;
import net.minecraft.world.Difficulty;
import org.junit.jupiter.api.Test;

class HighRatioGearboxTest {
    /* log2 of the larger of speed and torque: 10 for 1024 N·m */
    @Test
    void drawFollowsDifficulty() {
        Drive out = new Drive(1024, 1);
        assertEquals(2, HighRatioGearboxBlockEntity.draw(out, Difficulty.EASY));
        assertEquals(10, HighRatioGearboxBlockEntity.draw(out, Difficulty.NORMAL));
        assertEquals(25, HighRatioGearboxBlockEntity.draw(out, Difficulty.HARD));
    }

    @Test
    void idleDrawsNothing() {
        assertEquals(0, HighRatioGearboxBlockEntity.draw(Drive.NONE, Difficulty.HARD));
    }
}
