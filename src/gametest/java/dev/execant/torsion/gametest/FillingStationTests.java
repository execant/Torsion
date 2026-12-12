/*
 * Filling station and fuel tank tests
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.engine.IntegratedGearboxItem;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.item.FuelTankItem;
import dev.execant.torsion.piping.FillingStationBlock;
import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class FillingStationTests {
    static final int MAX_TICKS = 300;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "filling_station_fills_from_crystals", FillingStationTests::crystals,
            "filling_station_moves_full_items_on", FillingStationTests::full,
            "filling_station_keeps_water_out_of_fuel_tanks", FillingStationTests::water,
            "filling_station_pours_by_the_speed", FillingStationTests::rate,
            "fuel_tank_pours_into_engines_and_draws_from_tanks", FillingStationTests::engine,
            "filling_station_fills_an_integrated_gearbox_with_lubricant", FillingStationTests::gearbox);

    private static final BlockPos ENGINE = new BlockPos(1, 1, 2);
    private static final BlockPos STATION = new BlockPos(2, 1, 2);

    /* A performance engine at 1024 rad/s turning a filling station from the west */
    static FillingStationBlockEntity station(GameTestHelper h) {
        h.setBlock(ENGINE, TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(ENGINE, EngineBlockEntity.class);
        for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                new ItemStack(Items.WATER_BUCKET)}) {
            engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 4));
        h.setBlock(STATION, TorsionBlocks.FILLING_STATION.get().defaultBlockState()
                .setValue(FillingStationBlock.FACING, Direction.WEST));
        return h.getBlockEntity(STATION, FillingStationBlockEntity.class);
    }

    private static ItemStack tank(Fluid fluid, int amount) {
        ItemStack stack = new ItemStack(TorsionItems.FUEL_TANK.get());
        FuelHolder.set(stack, fluid, amount);
        return stack;
    }

    static void pipe(FillingStationBlockEntity be, Fluid fluid, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.UP).insert(FluidResource.of(fluid), amount, tx);
            tx.commit();
        }
    }

    /* Two crystals make 2000 mB of ethanol, all of it poured into the waiting tank */
    private static void crystals(GameTestHelper h) {
        FillingStationBlockEntity be = station(h);
        be.setItem(FillingStationBlockEntity.INPUT, new ItemStack(TorsionItems.FUEL_TANK.get()));
        be.setItem(FillingStationBlockEntity.FUEL, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 2));
        h.succeedWhen(() -> {
            ItemStack held = be.getItem(FillingStationBlockEntity.FILLING);
            h.assertValueEqual(FuelHolder.amount(held), 2000, "ethanol in the fuel tank");
            h.assertTrue(FuelHolder.fuel(held).getFluid().isSame(TorsionFluids.ETHANOL.source().get()),
                    "fuel tank holds " + FuelHolder.fuel(held).getFluid());
            h.assertValueEqual(be.amount(), 0, "ethanol left in the station");
            h.assertValueEqual(be.signal(), 15, "signal with nothing to pour");
        });
    }

    private static void full(GameTestHelper h) {
        FillingStationBlockEntity be = station(h);
        Fluid jet = TorsionFluids.JET_FUEL.source().get();
        pipe(be, jet, 100);
        be.setItem(FillingStationBlockEntity.INPUT, tank(jet, 15990));
        h.succeedWhen(() -> {
            h.assertValueEqual(FuelHolder.amount(be.getItem(FillingStationBlockEntity.OUTPUT)),
                    FuelTankItem.CAPACITY, "jet fuel in the finished tank");
            h.assertTrue(be.getItem(FillingStationBlockEntity.FILLING).isEmpty(), "filling bay emptied");
            h.assertValueEqual(be.amount(), 90, "jet fuel left in the station");
        });
    }

    private static void gearbox(GameTestHelper h) {
        FillingStationBlockEntity be = station(h);
        pipe(be, TorsionFluids.LUBRICANT.source().get(), 1000);
        be.setItem(FillingStationBlockEntity.INPUT, new ItemStack(TorsionItems.INTEGRATED_GEARBOX_8.get()));
        h.succeedWhen(() -> h.assertValueEqual(IntegratedGearboxItem.gear(be.getItem(FillingStationBlockEntity.OUTPUT)),
                8, "gear of the filled gearbox"));
    }

    private static void water(GameTestHelper h) {
        FillingStationBlockEntity be = station(h);
        pipe(be, Fluids.WATER, 4000);
        be.setItem(FillingStationBlockEntity.INPUT, new ItemStack(TorsionItems.FUEL_TANK.get()));
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(FuelHolder.amount(be.getItem(FillingStationBlockEntity.FILLING)), 0,
                    "water in the fuel tank");
            h.assertValueEqual(be.amount(), 4000, "water in the station");
            h.assertValueEqual(be.signal(), 15, "signal with nothing it can pour");
            h.succeed();
        });
    }

    private static void rate(GameTestHelper h) {
        h.assertValueEqual(FillingStationBlockEntity.rate(0), 0, "rate at rest");
        h.assertValueEqual(FillingStationBlockEntity.rate(1), 0, "rate at 1 rad/s");
        h.assertValueEqual(FillingStationBlockEntity.rate(1024), 40, "rate at 1024 rad/s");
        h.assertValueEqual(FillingStationBlockEntity.rate(65535), 60, "rate at 65535 rad/s");
        h.succeed();
    }

    /* 1000 mB of ethanol go into an empty gasoline engine; the emptied can then draws a reservoir's */
    private static void engine(GameTestHelper h) {
        h.setBlock(ENGINE, TorsionBlocks.GASOLINE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(ENGINE, EngineBlockEntity.class);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack can = tank(TorsionFluids.ETHANOL.source().get(), 1000);
        BlockPos abs = h.absolutePos(ENGINE);
        UseOnContext ctx = new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, can,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
        can.useOn(ctx);
        h.assertValueEqual(engine.fuel(), 1000, "ethanol poured into the engine");
        h.assertValueEqual(FuelHolder.amount(can), 0, "ethanol left in the can");
        BlockPos reservoir = h.absolutePos(STATION);
        h.setBlock(STATION, TorsionBlocks.RESERVOIR.get());
        try (Transaction tx = Transaction.openRoot()) {
            h.getLevel().getCapability(Capabilities.Fluid.BLOCK, reservoir, Direction.NORTH)
                    .insert(FluidResource.of(TorsionFluids.ETHANOL.source().get()), 3000, tx);
            tx.commit();
        }
        can.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, can,
                new BlockHitResult(Vec3.atCenterOf(reservoir), Direction.UP, reservoir, false)));
        h.assertValueEqual(FuelHolder.amount(can), 3000, "ethanol drawn from the reservoir");
        h.succeed();
    }
}
