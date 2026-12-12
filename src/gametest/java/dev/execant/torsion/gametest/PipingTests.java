/*
 * In-world tests of pipes, fuel lines and hoses
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlock;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.PumpBlock;
import dev.execant.torsion.piping.PumpBlockEntity;
import dev.execant.torsion.piping.ReservoirBlock;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.piping.SpillerBlockEntity;
import dev.execant.torsion.piping.SpillwayBlock;
import dev.execant.torsion.piping.SpillwayBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.BusControllerBlockEntity;
import dev.execant.torsion.transmission.CvtBlockEntity;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class PipingTests {
    static final int MAX_TICKS = 600;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("pipes_level_out", PipingTests::levelOut),
            Map.entry("pipe_feeds_a_steam_engine_from_behind", PipingTests::steamWater),
            Map.entry("fuel_line_feeds_a_microturbine_from_below", PipingTests::fuelLine),
            Map.entry("hose_fills_a_gearbox", PipingTests::hose),
            Map.entry("hose_fills_a_cvt_and_a_bus_controller", PipingTests::hoseCvtBus),
            Map.entry("pipes_refuse_what_they_cannot_carry", PipingTests::refuse),
            Map.entry("pipe_bursts_over_pressure", PipingTests::burst),
            Map.entry("bedrock_pipe_holds_any_pressure", PipingTests::bedrockPressure),
            Map.entry("bedrock_pipe_carries_fuel_and_joins_steel_pipes", PipingTests::bedrockJoins),
            Map.entry("pump_draws_a_pool_into_a_pipe", PipingTests::pump),
            Map.entry("pump_wears_out_on_a_creature_in_its_intake", PipingTests::pumpWear),
            Map.entry("reservoirs_level_out", PipingTests::reservoirsLevel),
            Map.entry("reservoirs_of_different_liquids_keep_a_wall", PipingTests::reservoirsApart),
            Map.entry("reservoir_takes_in_at_its_sides_and_gives_out_below", PipingTests::reservoirPipes),
            Map.entry("reservoir_keeps_its_liquid_and_lid_when_broken", PipingTests::reservoirDrops),
            Map.entry("reservoir_of_liquid_nitrogen_freezes_water_beside_it", PipingTests::reservoirFreezes),
            Map.entry("reservoir_of_lava_sets_what_stands_in_it_alight", PipingTests::reservoirBurns),
            Map.entry("valve_draws_only_with_a_signal", PipingTests::valve),
            Map.entry("separator_gives_downward", PipingTests::separatorDown),
            Map.entry("separator_gives_upward_with_a_signal", PipingTests::separatorUp),
            Map.entry("suction_pipe_draws_but_feeds_only_pipes", PipingTests::suction),
            Map.entry("bypass_joins_only_the_bypass_it_was_placed_against", PipingTests::bypass),
            Map.entry("spiller_fills_a_pit_from_the_bottom", PipingTests::spiller),
            Map.entry("spiller_needs_power", PipingTests::spillerIdle),
            Map.entry("spillway_drains_a_pool_until_full", PipingTests::spillwayFull),
            Map.entry("spillway_drains_a_pool_into_a_pipe", PipingTests::spillwayPiped),
            Map.entry("spillway_takes_from_a_waterfall", PipingTests::waterfall));

    private PipingTests() {
    }

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(x, y, z);
    }

    private static FluidPipeBlockEntity pipe(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block);
        return h.getBlockEntity(pos, FluidPipeBlockEntity.class);
    }

    private static FluidPipeBlockEntity filled(GameTestHelper h, BlockPos pos, Block block, Fluid f, int n) {
        FluidPipeBlockEntity be = pipe(h, pos, block);
        h.assertTrue(be.fill(f, n), "pipe takes the fluid");
        return be;
    }

    /*
     * A pool of lava three wide under (2, 2, 2) in a stone rim, the engine at
     * (1, 2, 2) turning a pump over it, a pipe on the pump's south side
     */
    private static PumpBlockEntity pump(GameTestHelper h, Fluid f) {
        for (int x = 1; x <= 5; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean rim = x == 1 || x == 5 || z == 0 || z == 4;
                h.setBlock(at(x, 1, z), rim ? Blocks.STONE.defaultBlockState()
                        : f.defaultFluidState().createLegacyBlock());
            }
        }
        ProcessingTests.engine(h, at(1, 2, 2));
        h.setBlock(at(2, 2, 2), TorsionBlocks.PUMP.get().defaultBlockState()
                .setValue(PumpBlock.FACING, Direction.WEST));
        return h.getBlockEntity(at(2, 2, 2), PumpBlockEntity.class);
    }

    /* Lava has no infinite source: every block drawn is a bucket gone from the pool */
    private static void pump(GameTestHelper h) {
        PumpBlockEntity be = pump(h, Fluids.LAVA);
        FluidPipeBlockEntity out = pipe(h, at(2, 2, 3), TorsionBlocks.PIPE.get());
        h.succeedWhen(() -> {
            h.assertTrue(out.fluid() == Fluids.LAVA && out.amount() > 0, "lava in the pipe");
            int left = 0;
            for (int x = 2; x <= 4; x++) {
                for (int z = 1; z <= 3; z++) {
                    left += h.getLevel().getFluidState(h.absolutePos(at(x, 1, z))).isSource() ? 1 : 0;
                }
            }
            h.assertValueEqual(left * 1000 + be.amount() + out.amount(), 9000, "lava in all");
            h.assertTrue(!h.getLevel().getFluidState(h.absolutePos(at(4, 1, 3))).isSource(), "furthest first");
        });
    }

    /* A creature that cannot die stays in the intake until the pump gives out */
    private static void pumpWear(GameTestHelper h) {
        PumpBlockEntity be = pump(h, Fluids.WATER);
        Chicken bird = h.spawn(EntityTypes.CHICKEN, at(2, 1, 2));
        bird.setNoAi(true);
        bird.setInvulnerable(true);
        h.succeedWhen(() -> h.assertTrue(be.wrecked(), "pump wrecked"));
    }

    private static ReservoirBlockEntity reservoir(GameTestHelper h, BlockPos pos, Fluid f, int n) {
        h.setBlock(pos, TorsionBlocks.RESERVOIR.get());
        ReservoirBlockEntity be = h.getBlockEntity(pos, ReservoirBlockEntity.class);
        be.fill(f, n);
        return be;
    }

    private static void reservoirsLevel(GameTestHelper h) {
        ReservoirBlockEntity a = reservoir(h, at(1, 1, 2), Fluids.WATER, 10000);
        ReservoirBlockEntity b = reservoir(h, at(2, 1, 2), Fluids.WATER, 0);
        ReservoirBlockEntity c = reservoir(h, at(3, 1, 2), Fluids.WATER, 2000);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(at(2, 1, 2)).getValue(ReservoirBlock.JOINED.get(Direction.EAST)), "joined");
            h.assertValueEqual(a.amount() + b.amount() + c.amount(), 12000, "water in all");
            for (ReservoirBlockEntity r : new ReservoirBlockEntity[] {a, b, c}) {
                h.assertTrue(Math.abs(r.amount() - 4000) <= 2, "reservoir holds a third, not " + r.amount());
            }
        });
    }

    private static void reservoirsApart(GameTestHelper h) {
        ReservoirBlockEntity a = reservoir(h, at(1, 1, 2), Fluids.WATER, 10000);
        ReservoirBlockEntity b = reservoir(h, at(2, 1, 2), Fluids.LAVA, 2000);
        h.runAfterDelay(40, () -> {
            h.assertFalse(h.getBlockState(at(2, 1, 2)).getValue(ReservoirBlock.JOINED.get(Direction.WEST)), "joined");
            h.assertValueEqual(a.amount() * 10 + b.amount() / 1000, 100002, "water and lava apart");
            h.succeed();
        });
    }

    private static void reservoirPipes(GameTestHelper h) {
        ReservoirBlockEntity be = reservoir(h, at(2, 2, 2), Fluids.WATER, 0);
        FluidPipeBlockEntity in = filled(h, at(1, 2, 2), TorsionBlocks.PIPE.get(), Fluids.WATER, 1000);
        FluidPipeBlockEntity out = pipe(h, at(2, 1, 2), TorsionBlocks.PIPE.get());
        h.succeedWhen(() -> {
            h.assertTrue(in.amount() < 10, "side pipe emptied, but for " + in.amount());
            h.assertTrue(out.amount() > 0, "pipe below filled");
            h.assertValueEqual(in.amount() + be.amount() + out.amount(), 1000, "water in all");
        });
    }

    private static void reservoirDrops(GameTestHelper h) {
        BlockPos pos = at(2, 1, 2);
        reservoir(h, pos, Fluids.LAVA, 5000);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_PANE));
        h.useBlock(pos, player);
        h.assertTrue(h.getBlockState(pos).getValue(ReservoirBlock.COVERED), "covered");
        BlockPos abs = h.absolutePos(pos);
        List<ItemStack> drops = Block.getDrops(h.getBlockState(pos), h.getLevel(), abs,
                h.getLevel().getBlockEntity(abs));
        h.assertValueEqual(drops.size(), 1, "drops");
        ItemStack item = drops.getFirst();
        SimpleFluidContent held = item.get(TorsionComponents.STORED_FLUID);
        h.assertTrue(held != null && held.is(Fluids.LAVA) && held.getAmount() == 5000, "lava kept");
        BlockItemStateProperties state = item.get(DataComponents.BLOCK_STATE);
        h.assertTrue(state != null && Boolean.TRUE.equals(state.get(ReservoirBlock.COVERED)), "lid kept");
        h.succeed();
    }

    /* 77 K against some 20 degrees about it: a block away the water sees about -34 */
    private static void reservoirFreezes(GameTestHelper h) {
        reservoir(h, at(2, 1, 2), TorsionFluids.LIQUID_NITROGEN.source().get(), 8000);
        h.setBlock(at(3, 1, 2), Blocks.STONE);
        h.setBlock(at(3, 2, 2), Blocks.WATER);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.ICE, at(3, 2, 2)));
    }

    private static void reservoirBurns(GameTestHelper h) {
        reservoir(h, at(2, 1, 2), Fluids.LAVA, 8000);
        Pig pig = h.spawn(EntityTypes.PIG, at(2, 1, 2));
        pig.setNoAi(true);
        h.succeedWhen(() -> h.assertTrue(pig.isOnFire() || pig.isDeadOrDying(), "pig alight"));
    }

    /* A reservoir of water over (2, 1, 2), where the fitting goes, and a pipe east of it */
    private static FluidPipeBlockEntity underReservoir(GameTestHelper h, Block fitting) {
        reservoir(h, at(2, 2, 2), Fluids.WATER, 8000);
        pipe(h, at(2, 1, 2), fitting);
        return pipe(h, at(3, 1, 2), TorsionBlocks.PIPE.get());
    }

    private static void valve(GameTestHelper h) {
        FluidPipeBlockEntity out = underReservoir(h, TorsionBlocks.VALVE_PIPE.get());
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(out.amount(), 0, "water through a closed valve");
            h.setBlock(at(2, 1, 1), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(80, () -> {
            h.assertTrue(out.amount() > 0, "no water through an open valve");
            h.succeed();
        });
    }

    private static void suction(GameTestHelper h) {
        FluidPipeBlockEntity out = underReservoir(h, TorsionBlocks.SUCTION_PIPE.get());
        ReservoirBlockEntity side = reservoir(h, at(2, 1, 1), Fluids.WATER, 0);
        h.runAfterDelay(60, () -> {
            h.assertTrue(out.amount() > 0, "pipe filled");
            h.assertValueEqual(side.amount(), 0, "reservoir beside it fed");
            h.succeed();
        });
    }

    /* Water in from the west of a separator at (2, 1, 2), pipes below and above it */
    private static void separator(GameTestHelper h, boolean powered) {
        filled(h, at(1, 1, 2), TorsionBlocks.PIPE.get(), Fluids.WATER, 1000);
        pipe(h, at(2, 1, 2), TorsionBlocks.SEPARATOR_PIPE.get());
        FluidPipeBlockEntity below = pipe(h, at(2, 0, 2), TorsionBlocks.PIPE.get());
        FluidPipeBlockEntity above = pipe(h, at(2, 2, 2), TorsionBlocks.PIPE.get());
        if (powered) {
            h.setBlock(at(3, 1, 2), Blocks.REDSTONE_BLOCK);
        }
        h.runAfterDelay(60, () -> {
            FluidPipeBlockEntity on = powered ? above : below;
            FluidPipeBlockEntity off = powered ? below : above;
            h.assertTrue(on.amount() > 0, "nothing given " + (powered ? "up" : "down"));
            h.assertValueEqual(off.amount(), 0, "water the wrong way");
            h.succeed();
        });
    }

    private static void separatorDown(GameTestHelper h) {
        separator(h, false);
    }

    private static void separatorUp(GameTestHelper h) {
        separator(h, true);
    }

    /* Placed against the first, the second joins it; the third, set beside, does not */
    private static void bypass(GameTestHelper h) {
        FluidPipeBlockEntity first = filled(h, at(1, 1, 2), TorsionBlocks.BYPASS_PIPE.get(), Fluids.WATER, 1000);
        Player player = h.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.BYPASS_PIPE.get()));
        BlockPos abs = h.absolutePos(at(1, 1, 2));
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0.5, 0, 0), Direction.EAST, abs, false)));
        FluidPipeBlockEntity second = h.getBlockEntity(at(2, 1, 2), FluidPipeBlockEntity.class);
        FluidPipeBlockEntity third = pipe(h, at(2, 1, 3), TorsionBlocks.BYPASS_PIPE.get());
        ReservoirBlockEntity beside = reservoir(h, at(1, 1, 1), Fluids.WATER, 0);
        h.runAfterDelay(60, () -> {
            h.assertTrue(second.amount() > 0, "placed bypass empty");
            h.assertValueEqual(third.amount(), 0, "water into the bypass beside");
            h.assertValueEqual(beside.amount(), 0, "water into the reservoir beside");
            h.assertValueEqual(first.amount() + second.amount(), 1000, "water in the joined pair");
            h.succeed();
        });
    }

    /* A spiller at (2, 3, 2) over a pit 3 across and 2 deep, holding 4000 mB of water */
    private static SpillerBlockEntity spiller(GameTestHelper h, boolean powered) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                if (x == 0 || x == 4 || z == 0 || z == 4) {
                    h.setBlock(at(x, 1, z), Blocks.STONE);
                    h.setBlock(at(x, 2, z), Blocks.STONE);
                }
            }
        }
        h.setBlock(at(2, 3, 2), TorsionBlocks.SPILLER.get());
        if (powered) {
            ProcessingTests.engine(h, at(1, 3, 2));
        }
        SpillerBlockEntity be = h.getBlockEntity(at(2, 3, 2), SpillerBlockEntity.class);
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.UP).insert(FluidResource.of(Fluids.WATER), 4000, tx);
            tx.commit();
        }
        return be;
    }

    private static int sources(GameTestHelper h, int y) {
        int n = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                n += h.getBlockState(at(x, y, z)).getFluidState().isSource() ? 1 : 0;
            }
        }
        return n;
    }

    private static void spiller(GameTestHelper h) {
        SpillerBlockEntity be = spiller(h, true);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.amount(), 0, "water left");
            h.assertValueEqual(sources(h, 1), 4, "sources on the floor of the pit");
            h.assertValueEqual(sources(h, 2), 0, "sources above them");
            h.assertTrue(h.getBlockState(at(2, 1, 2)).getFluidState().isSource(), "nearest first");
        });
    }

    private static void spillerIdle(GameTestHelper h) {
        SpillerBlockEntity be = spiller(h, false);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.amount(), 4000, "water poured without power");
            h.succeed();
        });
    }

    /* A pool of nine water sources walled in at (1..3, 1, 1..3), a spillway draining it from (2, 1, 4) */
    private static SpillwayBlockEntity spillway(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                boolean wall = x == 0 || x == 4 || z == 0 || z == 4;
                h.setBlock(at(x, 1, z), wall ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState());
            }
        }
        h.setBlock(at(2, 1, 4), TorsionBlocks.SPILLWAY.get().defaultBlockState()
                .setValue(SpillwayBlock.FACING, Direction.NORTH));
        return h.getBlockEntity(at(2, 1, 4), SpillwayBlockEntity.class);
    }

    private static int pool(GameTestHelper h) {
        int n = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                n += h.getBlockState(at(x, 1, z)).getFluidState().isSource() ? 1 : 0;
            }
        }
        return n;
    }

    private static void spillwayFull(GameTestHelper h) {
        SpillwayBlockEntity be = spillway(h);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.amount(), SpillwayBlockEntity.CAPACITY, "water taken");
            h.assertValueEqual(pool(h), 1, "sources left");
            h.assertTrue(h.getBlockState(at(2, 1, 3)).isAir(), "nearest kept dry");
        });
    }

    private static void spillwayPiped(GameTestHelper h) {
        SpillwayBlockEntity be = spillway(h);
        FluidPipeBlockEntity below = pipe(h, at(2, 0, 4), TorsionBlocks.PIPE.get());
        h.succeedWhen(() -> {
            h.assertValueEqual(pool(h), 0, "sources left");
            h.assertValueEqual(be.amount() + below.amount(), 9000, "water between spillway and pipe");
        });
    }

    /* Water poured from (2, 3, 1) falls past the open end of a spillway at (2, 1, 2) */
    private static void waterfall(GameTestHelper h) {
        h.setBlock(at(2, 1, 2), TorsionBlocks.SPILLWAY.get().defaultBlockState()
                .setValue(SpillwayBlock.FACING, Direction.NORTH));
        h.setBlock(at(2, 3, 1), Blocks.WATER);
        SpillwayBlockEntity be = h.getBlockEntity(at(2, 1, 2), SpillwayBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertTrue(be.amount() >= 2000, "water from the fall: " + be.amount());
            h.assertTrue(h.getBlockState(at(2, 3, 1)).getFluidState().isSource(), "the fall's source taken");
        });
    }

    private static void levelOut(GameTestHelper h) {
        FluidPipeBlockEntity a = filled(h, at(1, 1, 2), TorsionBlocks.PIPE.get(), Fluids.WATER, 1200);
        FluidPipeBlockEntity b = pipe(h, at(2, 1, 2), TorsionBlocks.PIPE.get());
        FluidPipeBlockEntity c = pipe(h, at(3, 1, 2), TorsionBlocks.PIPE.get());
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(a.amount() + b.amount() + c.amount(), 1200, "water in the run");
            for (FluidPipeBlockEntity be : new FluidPipeBlockEntity[] {a, b, c}) {
                h.assertTrue(Math.abs(be.amount() - 400) < 20, "pipe holds about a third, not " + be.amount());
            }
            h.succeed();
        });
    }

    private static void steamWater(GameTestHelper h) {
        BlockPos pos = at(3, 1, 2);
        h.setBlock(pos, TorsionBlocks.STEAM_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity be = h.getBlockEntity(pos, EngineBlockEntity.class);
        pipe(h, pos.west(), TorsionBlocks.PIPE.get());
        filled(h, pos.west(2), TorsionBlocks.PIPE.get(), Fluids.WATER, 4000);
        FluidPipeBlockEntity side = filled(h, pos.north(), TorsionBlocks.PIPE.get(), Fluids.WATER, 4000);
        h.succeedWhen(() -> {
            h.assertTrue(be.water() > 1000, "water reached the boiler");
            h.assertValueEqual(side.amount(), 4000, "water beside the boiler");
            h.assertFalse(h.getBlockState(pos.north()).getValue(FluidPipeBlock.SOUTH), "side pipe joined");
        });
    }

    private static void fuelLine(GameTestHelper h) {
        BlockPos pos = at(2, 2, 2);
        h.setBlock(pos, TorsionBlocks.MICROTURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity be = h.getBlockEntity(pos, EngineBlockEntity.class);
        filled(h, pos.below(), TorsionBlocks.FUEL_LINE.get(), TorsionFluids.JET_FUEL.source().get(), 2000);
        h.succeedWhen(() -> h.assertTrue(be.fuel() > 1000, "jet fuel reached the turbine"));
    }

    private static void hose(GameTestHelper h) {
        BlockPos pos = at(2, 1, 2);
        h.setBlock(pos, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        GearboxBlockEntity be = h.getBlockEntity(pos, GearboxBlockEntity.class);
        filled(h, pos.north(), TorsionBlocks.HOSE.get(), TorsionFluids.LUBRICANT.source().get(), 4000);
        pipe(h, pos.above(), TorsionBlocks.HOSE.get());
        h.succeedWhen(() -> {
            h.assertTrue(be.lubricant() > 2000, "lubricant reached the gearbox");
            h.assertFalse(h.getBlockState(pos.above()).getValue(FluidPipeBlock.DOWN), "hose joined on top");
        });
    }

    /* A bus controller takes lubricant only from above and below */
    private static void hoseCvtBus(GameTestHelper h) {
        Fluid lubricant = TorsionFluids.LUBRICANT.source().get();
        BlockPos cvt = at(1, 2, 2);
        BlockPos bus = at(3, 2, 2);
        h.setBlock(cvt, TorsionBlocks.CVT.get());
        h.setBlock(bus, TorsionBlocks.BUS_CONTROLLER.get());
        filled(h, cvt.below(), TorsionBlocks.HOSE.get(), lubricant, 4000);
        filled(h, bus.below(), TorsionBlocks.HOSE.get(), lubricant, 4000);
        FluidPipeBlockEntity side = filled(h, bus.north(), TorsionBlocks.HOSE.get(), lubricant, 4000);
        CvtBlockEntity c = h.getBlockEntity(cvt, CvtBlockEntity.class);
        BusControllerBlockEntity b = h.getBlockEntity(bus, BusControllerBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertTrue(c.lubricant() > 2000, "lubricant reached the CVT");
            h.assertTrue(b.lubricant() > 2000, "lubricant reached the bus controller");
            h.assertValueEqual(side.amount(), 4000, "lubricant beside the bus controller");
        });
    }

    private static void refuse(GameTestHelper h) {
        Fluid jet = TorsionFluids.JET_FUEL.source().get();
        FluidPipeBlockEntity p = pipe(h, at(1, 1, 2), TorsionBlocks.PIPE.get());
        FluidPipeBlockEntity line = pipe(h, at(2, 1, 2), TorsionBlocks.FUEL_LINE.get());
        FluidPipeBlockEntity hose = pipe(h, at(3, 1, 2), TorsionBlocks.HOSE.get());
        h.assertFalse(p.fill(jet, 1000), "pipe takes jet fuel");
        h.assertFalse(line.fill(Fluids.WATER, 1000), "fuel line takes water");
        h.assertFalse(hose.fill(Fluids.WATER, 1000), "hose takes water");
        h.assertTrue(p.fill(Fluids.WATER, 1000), "pipe takes water");
        h.assertFalse(p.fill(Fluids.LAVA, 1000), "pipe holding water takes lava");
        h.assertFalse(h.getBlockState(at(1, 1, 2)).getValue(FluidPipeBlock.EAST), "pipe joined a fuel line");
        h.runAfterDelay(20, () -> {
            h.assertValueEqual(p.amount(), 1000, "water kept in the pipe");
            h.succeed();
        });
    }

    private static void bedrockPressure(GameTestHelper h) {
        BlockPos pos = at(2, 1, 2);
        filled(h, pos, TorsionBlocks.BEDROCK_PIPE.get(), Fluids.WATER, 200_000);
        h.runAfterDelay(20, () -> {
            h.assertBlockPresent(TorsionBlocks.BEDROCK_PIPE.get(), pos);
            h.succeed();
        });
    }

    private static void bedrockJoins(GameTestHelper h) {
        BlockPos pos = at(2, 2, 2);
        h.setBlock(pos, TorsionBlocks.MICROTURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity be = h.getBlockEntity(pos, EngineBlockEntity.class);
        filled(h, pos.below(), TorsionBlocks.BEDROCK_PIPE.get(), TorsionFluids.JET_FUEL.source().get(), 2000);
        pipe(h, pos.below().east(), TorsionBlocks.PIPE.get());
        pipe(h, pos.below().west(), TorsionBlocks.FUEL_LINE.get());
        h.succeedWhen(() -> {
            h.assertTrue(be.fuel() > 1000, "jet fuel reached the turbine");
            h.assertTrue(h.getBlockState(pos.below()).getValue(FluidPipeBlock.EAST), "joined the steel pipe");
            h.assertFalse(h.getBlockState(pos.below()).getValue(FluidPipeBlock.WEST), "joined the fuel line");
            h.assertValueEqual(h.getBlockEntity(pos.below().east(), FluidPipeBlockEntity.class).amount(), 0,
                    "jet fuel in the steel pipe");
        });
    }

    /* 24 Pa a millibucket over the atmosphere passes 2.4 MPa at 95,780 mB */
    private static void burst(GameTestHelper h) {
        BlockPos pos = at(2, 1, 2);
        filled(h, pos, TorsionBlocks.PIPE.get(), Fluids.WATER, 96_000);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.WATER, pos));
    }
}
