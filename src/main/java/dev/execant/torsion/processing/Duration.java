/*
 * How long a machine's operation takes at a given shaft speed
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

/**
 * An operation of {@code base - step * log2(omega)} ticks, at least one. From
 * 2^(1 + base / step) rad/s on, a machine does more than one each tick.
 */
public record Duration(int base, int step) {
    private static double log2(int omega) {
        return Math.log(Math.max(omega, 1)) / Math.log(2);
    }

    public int ticks(int omega) {
        return (int) Math.max(1, base - step * log2(omega));
    }

    public int operations(int omega) {
        int knee = base / step;
        return omega >= 1L << (1 + knee) ? 1 + (int) (log2(omega) - knee) : 1;
    }
}
