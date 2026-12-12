/*
 * In-world tests of the extractor, slower than most
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.ExtractorBlockEntity;
import dev.execant.torsion.processing.ExtractorOre;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.GearboxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;

final class ExtractorTests {
    static final int MAX_TICKS = 1200;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "extractor_drills_ore_into_dust", ExtractorTests::dust,
            "extractor_needs_water_for_slurry", ExtractorTests::slurry,
            "extractor_refines_solution_into_flakes", ExtractorTests::flakes,
            "extractor_with_a_bedrock_drill_doubles_all_dust", ExtractorTests::bedrockDrill);

    private ExtractorTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /*
     * A performance engine at (1, 2) through a gearbox at (2, 2) set to
     * {@code ratio}, in speed mode if {@code fast}, then bevel gears turning the
     * drive up into an extractor at (3, 2, 2)
     */
    private static ExtractorBlockEntity extractor(GameTestHelper h, int ratio, boolean fast) {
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
        if (fast) {
            GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
            BlockPos box = h.absolutePos(at(2, 2));
            block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        }
        TransmissionTests.bevel(h, at(3, 2), Direction.WEST, Direction.UP);
        h.setBlock(at(3, 2).above(), TorsionBlocks.EXTRACTOR.get());
        return h.getBlockEntity(at(3, 2).above(), ExtractorBlockEntity.class);
    }

    private static int count(ExtractorBlockEntity be, ExtractorOre.Stage stage) {
        int n = 0;
        for (int i = 0; i <= ExtractorBlockEntity.BONUS; i++) {
            if (be.getItem(i).is(TorsionItems.extract(ExtractorOre.IRON, stage))) {
                n += be.getItem(i).getCount();
            }
        }
        return n;
    }

    /* 512 N.m at 512 rad/s: 360 ticks an operation */
    private static void dust(GameTestHelper h) {
        ExtractorBlockEntity be = extractor(h, 2, false);
        be.setItem(0, new ItemStack(Items.IRON_ORE, 2));
        h.succeedWhen(() -> h.assertTrue(count(be, ExtractorOre.Stage.DUST) >= 1, "iron ore dust"));
    }

    /* 128 N.m at 2048 rad/s: 180 ticks an operation, once water comes */
    private static void slurry(GameTestHelper h) {
        ExtractorBlockEntity be = extractor(h, 2, true);
        be.setItem(1, new ItemStack(TorsionItems.extract(ExtractorOre.IRON, ExtractorOre.Stage.DUST), 2));
        h.runAfterDelay(300, () -> {
            h.assertValueEqual(count(be, ExtractorOre.Stage.SLURRY), 0, "slurry made dry");
            h.setBlock(at(3, 3).above(), TorsionBlocks.PIPE.get());
            h.getBlockEntity(at(3, 3).above(), FluidPipeBlockEntity.class).fill(Fluids.WATER, 4000);
        });
        h.runAfterDelay(301, () -> h.succeedWhen(() -> {
            h.assertTrue(count(be, ExtractorOre.Stage.SLURRY) >= 1, "iron ore slurry");
            h.assertTrue(be.water() < 4000, "water used");
        }));
    }

    /* 256 N.m at 1024 rad/s: 400 ticks an operation */
    private static void flakes(GameTestHelper h) {
        ExtractorBlockEntity be = extractor(h, 1, false);
        be.setItem(3, new ItemStack(TorsionItems.extract(ExtractorOre.IRON, ExtractorOre.Stage.SOLUTION), 2));
        h.succeedWhen(() -> h.assertTrue(count(be, ExtractorOre.Stage.FLAKES) >= 1, "iron ore flakes"));
    }

    /* Fitted once, the bedrock drill makes two dust of every ore, and drops when the extractor is broken */
    private static void bedrockDrill(GameTestHelper h) {
        ExtractorBlockEntity be = extractor(h, 2, false);
        ItemStack bit = new ItemStack(TorsionItems.named("bedrock_drill_bit"));
        h.assertFalse(be.upgrade(h.getLevel(), new ItemStack(TorsionItems.named("drill_bit"))), "steel bit fitted");
        h.assertTrue(be.upgrade(h.getLevel(), bit), "bedrock bit refused");
        h.assertFalse(be.upgrade(h.getLevel(), bit), "bedrock bit fitted twice");
        be.setItem(0, new ItemStack(Items.IRON_ORE, 2));
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(count(be, ExtractorOre.Stage.DUST), 4, "dust"))
                .thenExecute(() -> {
                    h.destroyBlock(at(3, 2).above());
                    h.assertItemEntityPresent(TorsionItems.named("bedrock_drill_bit"));
                })
                .thenSucceed();
    }
}
