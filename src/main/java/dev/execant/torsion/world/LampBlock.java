/*
 * Lamp block: a glass lantern lit off a tension coil
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.machine.SpringBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class LampBlock extends SpringBlock {
    public static final MapCodec<LampBlock> CODEC = simpleCodec(LampBlock::new);

    public LampBlock(Properties props) {
        super(props, TorsionBlockEntities.LAMP);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
