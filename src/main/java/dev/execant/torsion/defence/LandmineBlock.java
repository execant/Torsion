/*
 * Landmine block: buried flush with the ground, a plate on top, run off
 * a tension coil
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.machine.SpringBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class LandmineBlock extends SpringBlock {
    public static final MapCodec<LandmineBlock> CODEC = simpleCodec(LandmineBlock::new);

    public LandmineBlock(Properties props) {
        super(props, TorsionBlockEntities.LANDMINE);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
