/*
 * The least torque, speed and power a machine works on
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

/** A machine's least input; 0 where it asks nothing of that quantity. */
public record Floor(int torque, int omega, long power) {
    public static final Floor NONE = new Floor(0, 0, 0);
}
