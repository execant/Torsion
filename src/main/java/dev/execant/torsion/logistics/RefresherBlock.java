/*
 * Item refresher block: a box that keeps loose items around it from
 * despawning
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class RefresherBlock extends DriveBlock {
    public static final MapCodec<RefresherBlock> CODEC = simpleCodec(RefresherBlock::new);

    public RefresherBlock(Properties props) {
        super(props, TorsionBlockEntities.ITEM_REFRESHER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
