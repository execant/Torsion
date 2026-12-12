/*
 * Sound event registrations; assets/torsion/sounds.json points them at vanilla sounds
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import dev.execant.torsion.Torsion;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT,
            Torsion.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> ELECTRIC_ENGINE = sound("engine.electric");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMBUSTION_ENGINE = sound("engine.combustion");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_ENGINE = sound("engine.steam");
    public static final DeferredHolder<SoundEvent, SoundEvent> HYDROKINETIC_ENGINE = sound("engine.hydrokinetic");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIND_ENGINE = sound("engine.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> MICROTURBINE = sound("engine.microturbine");
    public static final DeferredHolder<SoundEvent, SoundEvent> GAS_TURBINE = sound("engine.gas_turbine");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNETOSTATIC_ENGINE = sound("engine.magnetostatic");

    private TorsionSounds() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(Torsion.id(name)));
    }
}
