/*
 * Damage types of Torsion's machines; the types themselves are data
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import dev.execant.torsion.Torsion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;

public final class TorsionDamage {
    public static final ResourceKey<DamageType> TURBINE_INTAKE = key("turbine_intake");
    public static final ResourceKey<DamageType> TURBINE_EXHAUST = key("turbine_exhaust");
    public static final ResourceKey<DamageType> GRINDER = key("grinder");
    public static final ResourceKey<DamageType> LASER = key("laser");
    public static final ResourceKey<DamageType> TURRET = key("turret");
    public static final ResourceKey<DamageType> FLAK = key("flak");
    public static final ResourceKey<DamageType> RAILGUN = key("railgun");
    public static final ResourceKey<DamageType> FLAME = key("flame");
    public static final ResourceKey<DamageType> SONIC = key("sonic");
    public static final ResourceKey<DamageType> SHOCK = key("shock");
    public static final ResourceKey<DamageType> GRAVEL_GUN = key("gravel_gun");

    private TorsionDamage() {
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, Torsion.id(name));
    }
}
