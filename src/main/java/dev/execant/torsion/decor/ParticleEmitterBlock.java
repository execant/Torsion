/*
 * Particle emitter block: a nozzle head over a fan, run off a tension
 * coil
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.machine.SpringBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class ParticleEmitterBlock extends SpringBlock {
    public static final MapCodec<ParticleEmitterBlock> CODEC = simpleCodec(ParticleEmitterBlock::new);

    public ParticleEmitterBlock(Properties props) {
        super(props, TorsionBlockEntities.PARTICLE_EMITTER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
