/*
 * Solar tower block: stacked into towers among a plant's mirrors
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.solar;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class SolarTowerBlock extends DriveBlock {
    public static final MapCodec<SolarTowerBlock> CODEC = simpleCodec(SolarTowerBlock::new);

    public SolarTowerBlock(Properties props) {
        super(props, TorsionBlockEntities.SOLAR_TOWER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
