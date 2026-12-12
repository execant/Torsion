/*
 * Spy camera block: opens on its coil and dyes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.machine.SpringBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class SpyCamBlock extends SpringBlock {
    public static final MapCodec<SpyCamBlock> CODEC = simpleCodec(SpyCamBlock::new);

    public SpyCamBlock(Properties props) {
        super(props, TorsionBlockEntities.SPY_CAM);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
