/*
 * In-world tests of the refrigerator, which turns slowly with its torque
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.processing.RefrigeratorBlock;
import dev.execant.torsion.processing.RefrigeratorBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

final class RefrigeratorTests {
    static final int MAX_TICKS = 1200;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "refrigerator_chills_ice_into_liquid_nitrogen", RefrigeratorTests::chills,
            "refrigerator_needs_its_torque", RefrigeratorTests::weak);

    private RefrigeratorTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /* A performance engine at (1, 2) geared down {@code ratio} times into a refrigerator at (3, 2) */
    private static RefrigeratorBlockEntity fridge(GameTestHelper h, int ratio) {
        h.setBlock(at(1, 2), TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(at(1, 2), EngineBlockEntity.class);
        for (int i = 0; i < 4; i++) {
            for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                    new ItemStack(Items.WATER_BUCKET)}) {
                engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
            }
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 16));
        TransmissionTests.gearbox(h, at(2, 2), ratio, Direction.EAST);
        h.setBlock(at(3, 2), TorsionBlocks.REFRIGERATOR.get().defaultBlockState()
                .setValue(RefrigeratorBlock.FACING, Direction.WEST));
        RefrigeratorBlockEntity be = h.getBlockEntity(at(3, 2), RefrigeratorBlockEntity.class);
        be.setItem(RefrigeratorBlockEntity.ICE, new ItemStack(Items.ICE, 8));
        return be;
    }

    /* 4096 N·m at 64 rad/s: 400 mB a block every 520 ticks, piped out */
    private static void chills(GameTestHelper h) {
        RefrigeratorBlockEntity be = fridge(h, 16);
        h.setBlock(at(3, 3), TorsionBlocks.PIPE.get());
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(RefrigeratorBlockEntity.ICE).getCount() == 7, "ice");
            FluidPipeBlockEntity pipe = h.getBlockEntity(at(3, 3), FluidPipeBlockEntity.class);
            h.assertTrue(be.nitrogen() + pipe.amount() == 400, "nitrogen " + be.nitrogen());
            h.assertTrue(pipe.fluid().isSame(TorsionFluids.LIQUID_NITROGEN.source().get()), "piped");
        });
    }

    /* 1024 N·m is half what it needs */
    private static void weak(GameTestHelper h) {
        RefrigeratorBlockEntity be = fridge(h, 4);
        h.runAfterDelay(MAX_TICKS - 100, () -> {
            h.assertTrue(be.getItem(RefrigeratorBlockEntity.ICE).getCount() == 8, "ice");
            h.assertTrue(be.nitrogen() == 0, "nitrogen");
            h.succeed();
        });
    }
}
