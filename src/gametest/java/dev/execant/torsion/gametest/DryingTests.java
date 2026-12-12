/*
 * In-world tests of the drying bed, which takes twenty seconds a batch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.processing.DryingBedBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluids;

final class DryingTests {
    static final int MAX_TICKS = 600;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "drying_bed_dries_water_into_salt", DryingTests::salt);

    private DryingTests() {
    }

    /* A thousand millibuckets dry at once into four salt */
    private static void salt(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, TorsionBlocks.DRYING_BED.get());
        DryingBedBlockEntity be = h.getBlockEntity(pos, DryingBedBlockEntity.class);
        h.setBlock(pos.north(), TorsionBlocks.PIPE.get());
        h.getBlockEntity(pos.north(), FluidPipeBlockEntity.class).fill(Fluids.WATER, 1000);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).is(TorsionItems.SALT.get()), "salt");
            h.assertTrue(be.getItem(0).getCount() >= 3, "salt " + be.getItem(0).getCount());
        });
    }
}
