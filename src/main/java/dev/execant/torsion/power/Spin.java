/*
 * Client-side rotation angle of a spinning part
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import net.minecraft.util.Mth;

public final class Spin {
    private float angle;
    private float last;

    /* Visible speed grows with log2(omega) so that fast shafts stay readable */
    public static float degreesPerTick(int omega) {
        return (float) Math.pow(Math.log(omega + 1) / Math.log(2), 1.05);
    }

    public void advance(int omega) {
        last = angle;
        angle += degreesPerTick(omega);
        if (angle >= 360) {
            angle -= 360;
            last -= 360;
        }
    }

    public float degrees(float partialTick) {
        return Mth.lerp(partialTick, last, angle);
    }
}
