/*
 * The three belt pulleys: plain belt, chain, and power take-off
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import com.mojang.serialization.Codec;

import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;

public enum PulleyKind implements StringRepresentable {
    BELT("belt", 8192, 8192),
    CHAIN("chain", 16384, 65536),
    TAKEOFF("takeoff", 0, 8192);

    public static final Codec<PulleyKind> CODEC = StringRepresentable.fromEnum(PulleyKind::values);

    private final String name;
    private final int torque;
    private final int speed;

    PulleyKind(String name, int torque, int speed) {
        this.name = name;
        this.torque = torque;
        this.speed = speed;
    }

    /** Most torque the strap carries dry; the take-off belt has its own limit. */
    public int torque() {
        return torque;
    }

    /** Speed above which the strap slips, keeping only the root of the excess. */
    public int speed() {
        return speed;
    }

    /** What links two pulleys of this kind, one per block between them. */
    public Item strap() {
        return this == CHAIN ? TorsionItems.DRIVE_CHAIN.get() : TorsionItems.DRIVE_BELT.get();
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
