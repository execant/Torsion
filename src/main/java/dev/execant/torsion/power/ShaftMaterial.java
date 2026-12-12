/*
 * Shaft and gear materials and their failure limits
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import java.util.Locale;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/**
 * Failure model for a solid shaft of radius 1/16 m: it bursts when the hoop
 * stress at its rim, rho * (omega^k)^2 * r^2 / 2, passes the tensile
 * strength, and twists apart when the shear stress tau * r / J passes 1/16 of
 * the shear strength. The exponent k softens the speed limit of the stronger
 * materials so that each tier stays useful.
 */
public enum ShaftMaterial implements StringRepresentable {
    WOOD(800, 20e6, 11.6e6, 1.0),
    STONE(3000, 100e6, 40e6, 0.89),
    STEEL(7800, 400e6, 280e6, 0.78),
    /* Iron-tungsten alloy, densities mixed 80/20 */
    TUNGSTEN(0.8 * 7800 + 0.2 * 19300, 980e6, 400e6, 0.70),
    DIAMOND(3500, 5e9, 2.9e9, 0.67),
    BEDROCK(7800, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, 1.0);

    public static final Codec<ShaftMaterial> CODEC = StringRepresentable.fromEnum(ShaftMaterial::values);
    public static final StreamCodec<ByteBuf, ShaftMaterial> STREAM_CODEC =
            ByteBufCodecs.idMapper(ByIdMap.continuous(Enum::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
                    Enum::ordinal);

    private static final double RADIUS = 0.0625;

    private final double density;
    private final double tensile;
    private final double shear;
    private final double speedExponent;

    ShaftMaterial(double density, double tensile, double shear, double speedExponent) {
        this.density = density;
        this.tensile = tensile;
        this.shear = shear;
        this.speedExponent = speedExponent;
    }

    public boolean isUnbreakable() {
        return this == BEDROCK;
    }

    public boolean failsBySpeed(int omega) {
        double w = Math.pow(omega, speedExponent);
        return density * w * w * RADIUS * RADIUS / 2 > tensile;
    }

    public boolean failsByTorque(int torque) {
        double j = Math.PI / 2 * Math.pow(RADIUS, 4);
        return torque * RADIUS / j > shear / 16;
    }

    /** Largest torque that does not fail. */
    public double maxTorque() {
        return Math.PI / 2 * Math.pow(RADIUS, 3) * shear / 16;
    }

    /** Largest speed that does not fail. */
    public double maxOmega() {
        return Math.pow(Math.sqrt(2 * tensile / (density * RADIUS * RADIUS)), 1 / speedExponent);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
