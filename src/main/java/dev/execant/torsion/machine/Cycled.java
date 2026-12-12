/*
 * A machine that works in operations of a set length
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

public interface Cycled {
    /** Ticks one operation takes as it runs now, for the power gauge. */
    int operationTicks();
}
