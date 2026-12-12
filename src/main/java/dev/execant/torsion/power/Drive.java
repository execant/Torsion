/*
 * Torque and angular speed carried between power blocks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

public record Drive(int torque, int omega) {
    public static final Drive NONE = new Drive(0, 0);

    /* Gear output saturates here instead of overflowing on the next stage */
    public static final int LIMIT = (Integer.MAX_VALUE - 1) / 2;

    public long power() {
        return (long) torque * omega;
    }

    public boolean isZero() {
        return power() == 0;
    }

    /** Power taken on several sides at once: torques add while they turn at one speed, else nothing. */
    public static Drive sum(Drive... sides) {
        int torque = 0;
        int omega = 0;
        for (Drive d : sides) {
            if (d.isZero()) {
                continue;
            }
            if (omega != 0 && d.omega() != omega) {
                return NONE;
            }
            omega = d.omega();
            torque = (int) Math.min(LIMIT, (long) torque + d.torque());
        }
        return torque > 0 ? new Drive(torque, omega) : NONE;
    }

    /** Speed divided by {@code n}, torque multiplied by it. */
    public Drive reduced(int n) {
        int t = torque <= LIMIT / n ? torque * n : LIMIT;
        return geared(t, omega / n);
    }

    /** Speed multiplied by {@code n}, torque divided by it. */
    public Drive overdriven(int n) {
        int w = omega <= LIMIT / n ? omega * n : LIMIT;
        return geared(torque / n, w);
    }

    /** True when {@link #reduced} or {@link #overdriven} had to saturate. */
    public boolean saturates(int n, boolean reduce) {
        return (reduce ? torque : omega) > LIMIT / n;
    }

    private static Drive geared(int torque, int omega) {
        return torque > 0 ? new Drive(torque, omega) : NONE;
    }
}
