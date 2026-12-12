/*
 * Obsidian maker quench temperatures
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ObsidianMakerTest {
    @Test
    void obsidianBetween550And750() {
        assertEquals(1, ObsidianMakerBlockEntity.obsidianChance(550));
        assertEquals(1, ObsidianMakerBlockEntity.obsidianChance(600));
        assertEquals(1, ObsidianMakerBlockEntity.obsidianChance(750));
    }

    @Test
    void cobblestoneOutside500To900() {
        assertEquals(0, ObsidianMakerBlockEntity.obsidianChance(499));
        assertEquals(0, ObsidianMakerBlockEntity.obsidianChance(901));
    }

    @Test
    void chanceFallsOffBetween() {
        assertEquals(0.5, ObsidianMakerBlockEntity.obsidianChance(525), 1e-9);
        assertEquals(0.5, ObsidianMakerBlockEntity.obsidianChance(825), 1e-9);
    }
}
