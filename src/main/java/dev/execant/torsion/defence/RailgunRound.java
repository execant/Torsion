/*
 * Railgun round, class 0 to 15. Each class is twice the mass of the one
 * before; the railgun needs the square root of 512 times that mass in
 * N·m to fire it.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import net.minecraft.world.item.Item;

public final class RailgunRound extends Item {
    public static final int CLASSES = 16;
    public static final int HEAVIEST = CLASSES - 1;

    private final int weight;

    public RailgunRound(Properties p, int weight) {
        super(p);
        this.weight = weight;
    }

    /** Its class: its mass is 2 to this power. */
    public int weight() {
        return weight;
    }

    public static int torque(int weight) {
        return (int) Math.sqrt(512.0 * (1 << weight));
    }

    /** What it deals to each thing it strikes; the heaviest kills outright. */
    public static float damage(int weight) {
        return weight == HEAVIEST ? Float.MAX_VALUE : (int) (1 + weight + Math.pow(4, weight) / 16384);
    }
}
