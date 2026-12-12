/*
 * Mob effect registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.defence.FrozenEffect;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT,
            Torsion.MODID);

    public static final DeferredHolder<MobEffect, FrozenEffect> FROZEN = EFFECTS.register("frozen",
            FrozenEffect::new);

    private TorsionEffects() {
    }
}
