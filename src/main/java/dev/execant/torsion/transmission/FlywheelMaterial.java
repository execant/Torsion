/*
 * Flywheel rotor materials
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.Locale;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/**
 * The rotor is a disc of radius 0.75 m and thickness 0.25 m. It bursts when
 * the hoop stress at its rim, rho * omega^2 * r^2 / 2, passes 100 times the
 * material's tensile strength times a per-rotor factor.
 */
public enum FlywheelMaterial implements StringRepresentable {
    WOOD(16, 800, 20e6),
    STONE(128, 3000, 0.9 * 100e6),
    IRON(512, 7800, 5 * 400e6),
    GOLD(4096, 19300, 120e6),
    TUNGSTEN(8192, 0.8 * 7800 + 0.2 * 19300, 8 * 980e6),
    DEPLETED_URANIUM(4096, 19050, 6 * 400e6),
    BEDROCK(Integer.MAX_VALUE, 1.75 * 7800, Double.POSITIVE_INFINITY);

    public static final Codec<FlywheelMaterial> CODEC = StringRepresentable.fromEnum(FlywheelMaterial::values);

    public static final double RADIUS = 0.75;
    public static final double THICKNESS = 0.25;
    /** Input torque below maxTorque / MIN_TORQUE_RATIO does not drive the rotor. */
    public static final int MIN_TORQUE_RATIO = 4;

    private final int maxTorque;
    private final double density;
    private final double strength;
    private final int maxSpeed;

    FlywheelMaterial(int maxTorque, double density, double strength) {
        this.maxTorque = maxTorque;
        this.density = density;
        this.strength = strength;
        this.maxSpeed = (int) Math.min(Integer.MAX_VALUE,
                Math.sqrt(2 * 100 * strength / (density * RADIUS * RADIUS)));
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Most torque the rotor passes on. */
    public int maxTorque() {
        return maxTorque;
    }

    public int minTorque() {
        return this == BEDROCK ? 16384 : maxTorque / MIN_TORQUE_RATIO;
    }

    /** Fastest the rotor turns without bursting, in rad/s. */
    public int maxSpeed() {
        return maxSpeed;
    }

    /** Moment of inertia of the rotor, in kg·m². */
    public double inertia() {
        double mass = THICKNESS * RADIUS * RADIUS * Math.PI * density;
        return mass * RADIUS * RADIUS / 2;
    }

    public boolean bursts(int omega) {
        return omega > maxSpeed;
    }
}
