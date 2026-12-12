/*
 * Liquid spiller block: a tank with a nozzle underneath
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class SpillerBlock extends DriveBlock {
    public static final MapCodec<SpillerBlock> CODEC = simpleCodec(SpillerBlock::new);

    public SpillerBlock(Properties props) {
        super(props, TorsionBlockEntities.SPILLER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
