/*
 * A machine an EMP puts out of action
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

public interface Strikeable {
    /** Struck by an EMP: dead until broken and set down again. */
    void strike();
}
