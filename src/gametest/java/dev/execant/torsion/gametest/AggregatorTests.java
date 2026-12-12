/*
 * In-world tests of the aggregator, which first has to cool below the air,
 * and the wetter, both turned from below
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.piping.BucketFillerBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.PipePumpBlock;
import dev.execant.torsion.processing.AggregatorBlockEntity;
import dev.execant.torsion.processing.WetterBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.transmission.GearboxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class AggregatorTests {
    static final int MAX_TICKS = 400;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "aggregator_condenses_water_from_the_air", AggregatorTests::condenses,
            "aggregator_needs_its_speed", AggregatorTests::slow,
            "wetter_soaks_sand_in_lubricant", AggregatorTests::soulSand,
            "wetter_takes_only_fluids_for_its_item", AggregatorTests::wrongFluid,
            "pipe_pump_drives_water_on", AggregatorTests::pipePump,
            "pipe_pump_needs_its_speed", AggregatorTests::pipePumpSlow,
            "bucket_filler_fills_buckets", AggregatorTests::fillsBuckets,
            "bucket_filler_empties_buckets_into_its_tank", AggregatorTests::emptiesBuckets,
            "bucket_filler_needs_its_speed", AggregatorTests::bucketFillerSlow);

    private AggregatorTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /*
     * A performance engine at 1024 rad/s through a 4:1 gearbox, geared up when
     * {@code fast} and down otherwise, turned up into an aggregator at (3, 2, 2)
     */
    private static AggregatorBlockEntity aggregator(GameTestHelper h, boolean fast) {
        turnedUp(h, fast, TorsionBlocks.AGGREGATOR.get());
        return h.getBlockEntity(at(3, 2).above(), AggregatorBlockEntity.class);
    }

    static void turnedUp(GameTestHelper h, boolean fast, Block machine) {
        h.setBlock(at(1, 2), TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(at(1, 2), EngineBlockEntity.class);
        for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                new ItemStack(Items.WATER_BUCKET)}) {
            engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 4));
        TransmissionTests.gearbox(h, at(2, 2), 4, Direction.EAST);
        if (fast) {
            BlockPos box = h.absolutePos(at(2, 2));
            GearboxBlock block = (GearboxBlock) h.getBlockState(at(2, 2)).getBlock();
            block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        }
        TransmissionTests.bevel(h, at(3, 2), Direction.WEST, Direction.UP);
        h.setBlock(at(3, 2).above(), machine);
    }

    /* Turned from below, a pipe pump at (3, 2, 2) driving east from a pipe of water to an empty one */
    private static FluidPipeBlockEntity[] pipePump(GameTestHelper h, boolean fast) {
        turnedUp(h, fast, TorsionBlocks.PIPE_PUMP.get());
        BlockPos pos = at(3, 2).above();
        h.setBlock(pos, TorsionBlocks.PIPE_PUMP.get().defaultBlockState().setValue(PipePumpBlock.FACING,
                Direction.EAST));
        h.setBlock(pos.west(), TorsionBlocks.PIPE.get());
        h.setBlock(pos.east(), TorsionBlocks.PIPE.get());
        FluidPipeBlockEntity from = h.getBlockEntity(pos.west(), FluidPipeBlockEntity.class);
        from.fill(Fluids.WATER, 2000);
        return new FluidPipeBlockEntity[] {from, h.getBlockEntity(pos.east(), FluidPipeBlockEntity.class)};
    }

    /* 4096 rad/s moves 1024 mB a tick */
    private static void pipePump(GameTestHelper h) {
        FluidPipeBlockEntity[] pipes = pipePump(h, true);
        h.succeedWhen(() -> {
            h.assertValueEqual(pipes[0].amount(), 0, "water behind");
            h.assertValueEqual(pipes[1].amount(), 2000, "water ahead");
        });
    }

    private static void pipePumpSlow(GameTestHelper h) {
        FluidPipeBlockEntity[] pipes = pipePump(h, false);
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(pipes[1].amount(), 0, "water ahead at 256 rad/s");
            h.succeed();
        });
    }

    /* Turned from below, a bucket filler at (3, 2, 2) holding {@code stack} */
    private static BucketFillerBlockEntity bucketFiller(GameTestHelper h, boolean fast, ItemStack stack) {
        turnedUp(h, fast, TorsionBlocks.BUCKET_FILLER.get());
        BucketFillerBlockEntity be = h.getBlockEntity(at(3, 2).above(), BucketFillerBlockEntity.class);
        be.setItem(0, stack);
        return be;
    }

    private static int count(BucketFillerBlockEntity be, Item item) {
        return be.items().stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void fillsBuckets(GameTestHelper h) {
        BucketFillerBlockEntity be = bucketFiller(h, true, new ItemStack(Items.BUCKET, 4));
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.NORTH).insert(FluidResource.of(Fluids.WATER), 3000, tx);
            tx.commit();
        }
        h.succeedWhen(() -> {
            h.assertValueEqual(count(be, Items.WATER_BUCKET), 3, "water buckets");
            h.assertValueEqual(count(be, Items.BUCKET), 1, "empty buckets");
            h.assertValueEqual(be.amount(), 0, "water left");
        });
    }

    private static void emptiesBuckets(GameTestHelper h) {
        BucketFillerBlockEntity be = bucketFiller(h, true, new ItemStack(Items.LAVA_BUCKET));
        be.setItem(1, new ItemStack(Items.LAVA_BUCKET));
        be.setItem(2, new ItemStack(Items.WATER_BUCKET));
        be.toggleMode();
        h.succeedWhen(() -> {
            h.assertValueEqual(be.amount(), 2000, "lava in the tank");
            h.assertTrue(be.fluid().isSame(Fluids.LAVA), "tank holds " + be.fluid());
            h.assertValueEqual(count(be, Items.BUCKET), 2, "empty buckets");
            h.assertValueEqual(count(be, Items.WATER_BUCKET), 1, "water bucket kept");
        });
    }

    private static void bucketFillerSlow(GameTestHelper h) {
        BucketFillerBlockEntity be = bucketFiller(h, false, new ItemStack(Items.LAVA_BUCKET));
        be.toggleMode();
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(be.amount(), 0, "lava taken at 256 rad/s");
            h.succeed();
        });
    }

    /* At 4096 rad/s: 13 a tick against 200 - 15 = 185 */
    private static void soulSand(GameTestHelper h) {
        turnedUp(h, true, TorsionBlocks.WETTER.get());
        BlockPos pos = at(3, 2).above();
        WetterBlockEntity be = h.getBlockEntity(pos, WetterBlockEntity.class);
        be.setItem(0, new ItemStack(Items.SAND));
        h.setBlock(pos.north(), TorsionBlocks.HOSE.get());
        h.getBlockEntity(pos.north(), FluidPipeBlockEntity.class).fill(TorsionFluids.LUBRICANT.source().get(), 600);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).is(Items.SOUL_SAND), "soul sand");
            h.assertTrue(be.amount() < 200, "lubricant " + be.amount());
        });
    }

    private static void wrongFluid(GameTestHelper h) {
        turnedUp(h, true, TorsionBlocks.WETTER.get());
        BlockPos pos = at(3, 2).above();
        WetterBlockEntity be = h.getBlockEntity(pos, WetterBlockEntity.class);
        be.setItem(0, new ItemStack(Items.SAND));
        h.setBlock(pos.north(), TorsionBlocks.FUEL_LINE.get());
        h.getBlockEntity(pos.north(), FluidPipeBlockEntity.class).fill(TorsionFluids.JET_FUEL.source().get(), 600);
        h.runAfterDelay(MAX_TICKS - 50, () -> {
            h.assertTrue(be.amount() == 0, "jet fuel " + be.amount());
            h.assertTrue(be.getItem(0).is(Items.SAND), "sand");
            h.succeed();
        });
    }

    private static void condenses(GameTestHelper h) {
        AggregatorBlockEntity be = aggregator(h, true);
        BlockPos pipe = at(3, 2).above().north();
        h.setBlock(pipe, TorsionBlocks.PIPE.get());
        h.succeedWhen(() -> {
            FluidPipeBlockEntity p = h.getBlockEntity(pipe, FluidPipeBlockEntity.class);
            h.assertTrue(p.fluid().isSame(Fluids.WATER) && be.water() + p.amount() > 1000, "water " + be.water());
        });
    }

    /* 256 rad/s, however much torque */
    private static void slow(GameTestHelper h) {
        AggregatorBlockEntity be = aggregator(h, false);
        h.runAfterDelay(MAX_TICKS - 50, () -> {
            h.assertTrue(be.water() == 0, "water " + be.water());
            h.succeed();
        });
    }
}
