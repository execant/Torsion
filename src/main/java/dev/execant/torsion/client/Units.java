/*
 * Numbers with SI prefixes for screens and displays
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

final class Units {
    private static final String[] PREFIXES = {"", "k", "M", "G", "T", "P", "E"};

    private Units() {
    }

    /** {@code v} with an SI prefix, three decimals past the first thousand. */
    static String si(long v, String unit) {
        int p = 0;
        double d = v;
        while (d >= 1000 && p < PREFIXES.length - 1) {
            d /= 1000;
            p++;
        }
        return p == 0 ? v + " " + unit : String.format("%.3f %s%s", d, PREFIXES[p], unit);
    }
}
