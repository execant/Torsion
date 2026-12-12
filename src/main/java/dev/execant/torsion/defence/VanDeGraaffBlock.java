/*
 * Van de Graaff generator block: driven from below, discharging from
 * its dome
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import com.mojang.serialization.MapCodec;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.world.level.block.BaseEntityBlock;

public final class VanDeGraaffBlock extends DriveBlock {
    public static final MapCodec<VanDeGraaffBlock> CODEC = simpleCodec(VanDeGraaffBlock::new);

    public VanDeGraaffBlock(Properties props) {
        super(props, TorsionBlockEntities.VAN_DE_GRAAFF);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }
}
