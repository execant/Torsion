/*
 * A machine that works out to some distance from itself
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

public interface Ranged {
    /** Blocks it reaches as it runs now, for the power gauge. */
    int range();

    /** The furthest it can reach. */
    int maxRange();
}
