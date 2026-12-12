/*
 * Self-destruct block: a charge under a hazard-striped case, driven from
 * any side
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class SelfDestructBlock extends DriveBlock {
    public static final MapCodec<SelfDestructBlock> CODEC = simpleCodec(SelfDestructBlock::new);

    public SelfDestructBlock(Properties props) {
        super(props, TorsionBlockEntities.SELF_DESTRUCT);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
