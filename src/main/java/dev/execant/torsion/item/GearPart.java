/*
 * Drivetrain parts made in each shaft material
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import dev.execant.torsion.power.ShaftMaterial;

public enum GearPart {
    ROD("rod"),
    GEAR("gear"),
    UNIT_2("gear_unit_2"),
    UNIT_4("gear_unit_4"),
    UNIT_8("gear_unit_8"),
    UNIT_16("gear_unit_16"),
    BEARING("bearing"),
    SHAFT_CORE("shaft_core");

    private final String suffix;

    GearPart(String suffix) {
        this.suffix = suffix;
    }

    public String id(ShaftMaterial m) {
        return m.getSerializedName() + "_" + suffix;
    }

    /** Wood has no bearing, and its rod is the vanilla stick. */
    public boolean registered(ShaftMaterial m) {
        return m != ShaftMaterial.WOOD || (this != ROD && this != BEARING);
    }

    public static GearPart unit(int ratio) {
        return switch (ratio) {
            case 2 -> UNIT_2;
            case 4 -> UNIT_4;
            case 8 -> UNIT_8;
            case 16 -> UNIT_16;
            default -> throw new IllegalArgumentException("no gear unit for ratio " + ratio);
        };
    }
}
