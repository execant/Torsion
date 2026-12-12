/*
 * Steam engine water use
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SteamEngineTest {
    @Test
    void hotterBoilsFaster() {
        assertEquals(10, SteamEngineBlockEntity.boiled(100, false));
        assertEquals(25, SteamEngineBlockEntity.boiled(110, false));
        assertEquals(50, SteamEngineBlockEntity.boiled(124, false));
        assertEquals(60, SteamEngineBlockEntity.boiled(125, false));
        assertEquals(75, SteamEngineBlockEntity.boiled(149, false));
    }

    @Test
    void lavaBoilsFourTimesAsFast() {
        assertEquals(40, SteamEngineBlockEntity.boiled(100, true));
        assertEquals(300, SteamEngineBlockEntity.boiled(130, true));
    }
}
