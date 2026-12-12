/*
 * In-world tests of what the power gauge reads off blocks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.convert.DynamoBlock;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.GasEngineBlockEntity;
import dev.execant.torsion.farming.FanBlock;
import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.GrinderBlock;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.DistributionClutchBlock;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.transmission.SplitterBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class GaugeTests {
    static final int MAX_TICKS = 200;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "power_gauge_reads_what_each_block_does_with_power", GaugeTests::power,
            "power_gauge_reads_tanks_and_fuel", GaugeTests::tanks,
            "power_gauge_says_what_a_machine_lacks", GaugeTests::floor,
            "power_gauge_says_how_long_an_operation_takes", GaugeTests::time,
            "power_gauge_says_how_far_a_machine_reaches", GaugeTests::range,
            "power_gauge_reads_sides_springs_and_plants", GaugeTests::sides);

    private GaugeTests() {
    }

    /* The keys of the lines the gauge gives for the block at {@code pos} */
    private static List<String> read(GameTestHelper h, BlockPos pos) {
        List<String> keys = new ArrayList<>();
        PowerGaugeItem.read(h.getBlockEntity(pos, BlockEntity.class), Direction.UP, c -> keys.add(key(c)));
        return keys;
    }

    private static String key(Component c) {
        return ((TranslatableContents) c.getContents()).getKey().replace("message.torsion.power_gauge.", "");
    }

    /* A powered DC engine through a shaft into a dynamo, and a dynamo standing idle */
    private static void power(GameTestHelper h) {
        BlockPos engine = new BlockPos(1, 1, 2);
        BlockPos shaft = engine.east();
        BlockPos dynamo = shaft.east();
        BlockPos idle = new BlockPos(1, 1, 0);
        h.setBlock(engine.west(), Blocks.REDSTONE_BLOCK);
        h.setBlock(engine, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(shaft, TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(ShaftBlock.FACING, Direction.EAST));
        for (BlockPos p : new BlockPos[] {dynamo, idle}) {
            h.setBlock(p, TorsionBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.EAST));
        }
        h.succeedWhen(() -> {
            h.assertValueEqual(read(h, engine).getFirst(), "out", "engine");
            h.assertValueEqual(read(h, shaft), List.of("through"), "shaft");
            h.assertValueEqual(read(h, dynamo), List.of("in", "generating"), "dynamo");
            h.assertValueEqual(read(h, idle), List.of("idle", "generating"), "idle dynamo");
        });
    }

    /* DC engines, 4 N·m at 256 rad/s, into a grinder that needs 128 N·m and 4096 W and a fan that needs 1024 W */
    private static void floor(GameTestHelper h) {
        BlockPos grinder = new BlockPos(2, 1, 1);
        BlockPos fan = new BlockPos(2, 1, 3);
        for (BlockPos p : new BlockPos[] {grinder, fan}) {
            h.setBlock(p.west(2), Blocks.REDSTONE_BLOCK);
            h.setBlock(p.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
        }
        h.setBlock(grinder, TorsionBlocks.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.WEST));
        h.setBlock(fan, TorsionBlocks.FAN.get().defaultBlockState().setValue(FanBlock.FACING, Direction.EAST));
        h.succeedWhen(() -> {
            List<String> lines = read(h, grinder);
            h.assertValueEqual(lines.subList(0, 3), List.of("in", "floor.torque", "floor.power"), "grinder");
            h.assertValueEqual(read(h, fan).stream().filter(k -> k.startsWith("floor")).toList(), List.of(), "fan");
            h.assertValueEqual(read(h, fan).getFirst(), "in", "fan");
        });
    }

    /*
     * A DC engine into a splitter splitting evenly, another into a distribution clutch passing it all in
     * line, a lamp on a coil of 10 turns, and a solar tower with no mirrors
     */
    private static void sides(GameTestHelper h) {
        BlockPos splitter = new BlockPos(2, 1, 0);
        BlockPos clutch = new BlockPos(2, 1, 2);
        BlockPos lamp = new BlockPos(0, 1, 4);
        BlockPos tower = new BlockPos(4, 1, 4);
        for (BlockPos p : new BlockPos[] {splitter, clutch}) {
            h.setBlock(p.west(2), Blocks.REDSTONE_BLOCK);
            h.setBlock(p.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
        }
        h.setBlock(splitter, TorsionBlocks.SPLITTER.get().defaultBlockState().setValue(SplitterBlock.FACING,
                Direction.EAST).setValue(SplitterBlock.BEND, Direction.SOUTH).setValue(SplitterBlock.SPLIT, true));
        h.setBlock(clutch, TorsionBlocks.DISTRIBUTION_CLUTCH.get().defaultBlockState()
                .setValue(DistributionClutchBlock.INPUT, Direction.WEST));
        h.setBlock(lamp, TorsionBlocks.LAMP.get());
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, 10);
        h.getBlockEntity(lamp, SpringBlockEntity.class).items().set(0, coil);
        h.setBlock(tower, TorsionBlocks.SOLAR_TOWER.get());
        h.succeedWhen(() -> {
            h.assertValueEqual(arg(h, splitter, "side.out", 0), PowerGaugeItem.side(Direction.SOUTH), "branch");
            h.assertValueEqual(arg(h, splitter, "side.out", 1), 2, "branch torque");
            h.assertValueEqual(arg(h, clutch, "side.rest", 0), PowerGaugeItem.side(Direction.EAST), "in line");
            h.assertValueEqual(arg(h, clutch, "side.rest", 1), 4, "torque in line");
            h.assertTrue(h.getBlockEntity(lamp, SpringBlockEntity.class).life() > 0, "lamp spent its coil");
            h.assertValueEqual(arg(h, lamp, "spring", 0),
                    PowerGaugeItem.seconds(h.getBlockEntity(lamp, SpringBlockEntity.class).life()), "lamp");
            h.assertTrue(read(h, tower).contains("solar.none"), "plant without mirrors");
        });
    }

    /* The argument of the line {@code key} the gauge gives for the block at {@code pos} */
    private static Object arg(GameTestHelper h, BlockPos pos, String key, int i) {
        List<Component> lines = new ArrayList<>();
        PowerGaugeItem.read(h.getBlockEntity(pos, BlockEntity.class), Direction.UP, lines::add);
        Component line = lines.stream().filter(c -> key(c).equals(key)).findFirst().orElse(null);
        h.assertTrue(line != null, "no " + key + " in " + lines);
        return ((TranslatableContents) line.getContents()).getArgs()[i];
    }

    /* A DC engine gives a fan its least power, 1024 W, which blows 8 of at most 32 blocks */
    private static void range(GameTestHelper h) {
        BlockPos fan = new BlockPos(2, 1, 1);
        h.setBlock(fan.west(2), Blocks.REDSTONE_BLOCK);
        h.setBlock(fan.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(fan, TorsionBlocks.FAN.get().defaultBlockState().setValue(FanBlock.FACING, Direction.EAST));
        h.succeedWhen(() -> {
            h.assertValueEqual(arg(h, fan, "range", 0), 8, "fan range");
            h.assertValueEqual(arg(h, fan, "range", 1), 32, "fan's furthest");
        });
    }

    /* A grinder at 256 rad/s takes 840 - 60·8 ticks an operation; a fan works without operations */
    private static void time(GameTestHelper h) {
        BlockPos grinder = new BlockPos(2, 1, 1);
        BlockPos fan = new BlockPos(2, 1, 3);
        for (BlockPos p : new BlockPos[] {grinder, fan}) {
            h.setBlock(p.west(2), Blocks.REDSTONE_BLOCK);
            h.setBlock(p.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
        }
        h.setBlock(grinder, TorsionBlocks.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.WEST));
        h.setBlock(fan, TorsionBlocks.FAN.get().defaultBlockState().setValue(FanBlock.FACING, Direction.EAST));
        h.succeedWhen(() -> {
            h.assertValueEqual(arg(h, grinder, "time", 0), "18", "grinder seconds");
            h.assertFalse(read(h, fan).contains("time"), "time for the fan");
        });
    }

    /* Fuel for 1000 mB / 10 mB a burn, each burn lasting its engine type's ticks */
    private static void tanks(GameTestHelper h) {
        BlockPos engine = new BlockPos(1, 1, 1);
        BlockPos reservoir = new BlockPos(3, 1, 1);
        h.setBlock(engine, TorsionBlocks.GASOLINE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(reservoir, TorsionBlocks.RESERVOIR.get());
        insert(h, engine, Direction.DOWN, FluidResource.of(TorsionFluids.ETHANOL.source().get()), 1000);
        insert(h, reservoir, Direction.NORTH, FluidResource.of(Fluids.WATER), 2000);
        GasEngineBlockEntity be = h.getBlockEntity(engine, GasEngineBlockEntity.class);
        h.assertValueEqual(be.fuelSeconds(), 100 * be.type().fuelTicks() / 20, "fuel seconds");
        List<String> lines = read(h, engine);
        h.assertTrue(lines.contains("fuel"), "no fuel line in " + lines);
        h.assertTrue(lines.contains("tank"), "no tank line in " + lines);
        h.assertValueEqual(read(h, reservoir), List.of("tank"), "reservoir");
        h.succeed();
    }

    private static void insert(GameTestHelper h, BlockPos pos, Direction side, FluidResource f, int amount) {
        try (Transaction tx = Transaction.openRoot()) {
            h.getLevel().getCapability(Capabilities.Fluid.BLOCK, h.absolutePos(pos), side)
                    .insert(f, amount, tx);
            tx.commit();
        }
    }
}
