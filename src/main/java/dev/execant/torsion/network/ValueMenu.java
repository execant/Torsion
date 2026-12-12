/*
 * Menus whose screens set numbers on the server
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.network;

/** A menu that accepts {@link SetValuePayload}s from its screen. */
public interface ValueMenu {
    /** Sets value {@code index}; out-of-range indices and values are ignored. */
    void setValue(int index, int value);
}
