/*
 * In-world tests of the engines that trade shaft power with Forge Energy
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.convert.DynamoBlock;
import dev.execant.torsion.convert.DynamoBlockEntity;
import dev.execant.torsion.convert.MagnetostaticEngineBlock;
import dev.execant.torsion.convert.MagnetostaticEngineBlockEntity;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class ConverterTests {
    static final int MAX_TICKS = 400;
    private static final BlockPos ENGINE = new BlockPos(2, 1, 2);

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "magnetostatic_engine_turns_energy_into_power", ConverterTests::runs,
            "magnetostatic_engine_takes_energy_at_its_back", ConverterTests::back,
            "magnetostatic_engine_stops_on_its_redstone_mode", ConverterTests::mode,
            "magnetostatic_engine_stays_cool_on_nitrogen", ConverterTests::cooled,
            "magnetostatic_engine_blows_up_dry", ConverterTests::dry,
            "magnetostatic_engine_takes_its_tiers_in_order", ConverterTests::tiers,
            "dynamo_feeds_a_magnetostatic_engine", ConverterTests::dynamo,
            "dynamo_caps_torque_and_speed", ConverterTests::dynamoCaps);

    private ConverterTests() {
    }

    /* An engine giving power east, taking energy in from the west */
    private static MagnetostaticEngineBlockEntity engine(GameTestHelper h, int speed) {
        h.setBlock(ENGINE, TorsionBlocks.MAGNETOSTATIC_ENGINE.get().defaultBlockState()
                .setValue(MagnetostaticEngineBlock.FACING, Direction.EAST));
        MagnetostaticEngineBlockEntity be = h.getBlockEntity(ENGINE, MagnetostaticEngineBlockEntity.class);
        for (int i = 0; i <= speed; i++) {
            be.faster();
        }
        return be;
    }

    private static int insert(GameTestHelper h, Direction side, int amount) {
        EnergyHandler in = h.getLevel().getCapability(Capabilities.Energy.BLOCK, h.absolutePos(ENGINE), side);
        if (in == null) {
            return -1;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int n = in.insert(amount, tx);
            tx.commit();
            return n;
        }
    }

    /* Kept topped up from the back every tick */
    private static void feed(GameTestHelper h) {
        h.onEachTick(() -> insert(h, Direction.WEST, Integer.MAX_VALUE));
    }

    /* Tier 0 at 2^8 rad/s: 8 N·m, 2048 W, drawing 2048 / 100 / 0.9 rounded up */
    private static void runs(GameTestHelper h) {
        MagnetostaticEngineBlockEntity be = engine(h, 8);
        feed(h);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.output(), new Drive(8, 256), "engine output");
            h.assertValueEqual(MagnetostaticEngineBlockEntity.draw(be.output().power(), 0, false), 23, "draw");
        });
    }

    private static void back(GameTestHelper h) {
        MagnetostaticEngineBlockEntity be = engine(h, 8);
        h.assertValueEqual(insert(h, Direction.EAST, 100), -1, "energy through the front");
        h.assertValueEqual(insert(h, Direction.WEST, 1000), MagnetostaticEngineBlockEntity.capacity(0),
                "energy through the back");
        h.assertValueEqual(be.energy(), 201, "energy held");
        h.succeed();
    }

    private static void mode(GameTestHelper h) {
        MagnetostaticEngineBlockEntity be = engine(h, 8);
        be.nextMode();
        h.setBlock(ENGINE.north(), Blocks.REDSTONE_BLOCK);
        feed(h);
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.output().isZero(), "engine runs while powered on unpowered mode");
            h.setBlock(ENGINE.north(), Blocks.AIR);
            h.succeedWhen(() -> h.assertValueEqual(be.output(), new Drive(8, 256), "engine output"));
        });
    }

    /* Tier 5 flat out gives 67 MW: dry it would blow up within a second, cooled it holds steady */
    private static void cooled(GameTestHelper h) {
        ItemStack stack = new ItemStack(TorsionItems.MAGNETOSTATIC_ENGINE.get());
        stack.set(TorsionComponents.CONVERTER_TIER, 5);
        MagnetostaticEngineBlockEntity be = engine(h, -1);
        be.applyComponentsFromItemStack(stack);
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.UP).insert(FluidResource.of(TorsionFluids.LIQUID_NITROGEN.source().get()),
                    MagnetostaticEngineBlockEntity.COOLANT_CAPACITY, tx);
            tx.commit();
        }
        for (int i = 0; i <= MagnetostaticEngineBlockEntity.maxSpeed(5); i++) {
            be.faster();
        }
        feed(h);
        h.runAfterDelay(300, () -> {
            h.assertValueEqual(be.output(), new Drive(8 << 10, 1 << 13), "engine output");
            h.assertTrue(be.temperature() < MagnetostaticEngineBlockEntity.MAX_TEMPERATURE, "engine too hot");
            h.assertTrue(be.coolant() < MagnetostaticEngineBlockEntity.COOLANT_CAPACITY, "coolant used");
            h.succeed();
        });
    }

    private static void dry(GameTestHelper h) {
        ItemStack stack = new ItemStack(TorsionItems.MAGNETOSTATIC_ENGINE.get());
        stack.set(TorsionComponents.CONVERTER_TIER, 5);
        MagnetostaticEngineBlockEntity be = engine(h, -1);
        be.applyComponentsFromItemStack(stack);
        for (int i = 0; i <= MagnetostaticEngineBlockEntity.maxSpeed(5); i++) {
            be.faster();
        }
        h.onEachTick(() -> {
            if (!be.isRemoved()) {
                insert(h, Direction.WEST, Integer.MAX_VALUE);
            }
        });
        h.succeedWhen(() -> h.assertBlockNotPresent(TorsionBlocks.MAGNETOSTATIC_ENGINE.get(), ENGINE));
    }

    private static void tiers(GameTestHelper h) {
        MagnetostaticEngineBlockEntity be = engine(h, -1);
        ServerLevel level = h.getLevel();
        ItemStack second = new ItemStack(TorsionItems.magnetostaticUpgrade(2));
        h.assertFalse(be.upgrade(level, second), "tier 2 fitted first");
        h.assertTrue(be.upgrade(level, new ItemStack(TorsionItems.magnetostaticUpgrade(1))), "tier 1 refused");
        h.assertFalse(be.upgrade(level, second), "tier 2 fitted unmagnetized");
        MagnetizerBlockEntity.magnetize(second, 719);
        h.assertFalse(be.upgrade(level, second), "tier 2 fitted at 719 µT");
        MagnetizerBlockEntity.magnetize(second, 720);
        h.assertTrue(be.upgrade(level, second), "tier 2 refused at 720 µT");
        h.assertTrue(be.upgrade(level, new ItemStack(TorsionItems.magnetostaticUpgrade(3))), "tier 3 refused");
        h.assertTrue(be.upgrade(level, new ItemStack(TorsionItems.EFFICIENCY_UPGRADE.get())), "efficiency refused");
        h.assertFalse(be.upgrade(level, new ItemStack(TorsionItems.EFFICIENCY_UPGRADE.get())), "efficiency twice");
        h.assertValueEqual(be.tier(), 3, "tier");
        h.assertValueEqual(insert(h, Direction.WEST, 186), 0, "energy below tier 3's least current");
        h.assertValueEqual(insert(h, Direction.WEST, 187), 187, "energy at tier 3's least current");
        h.assertValueEqual(MagnetostaticEngineBlockEntity.capacity(3), 1 + 187 * 200, "tier 3 capacity");
        h.succeed();
    }

    /* A powered DC engine's kilowatt makes 10 FE a tick, enough for a tier 0 engine at 2^5 rad/s */
    private static void dynamo(GameTestHelper h) {
        h.setBlock(ENGINE.west(2), Blocks.REDSTONE_BLOCK);
        h.setBlock(ENGINE.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(ENGINE, TorsionBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.EAST));
        DynamoBlockEntity dynamo = h.getBlockEntity(ENGINE, DynamoBlockEntity.class);
        BlockPos at = ENGINE.east();
        h.setBlock(at, TorsionBlocks.MAGNETOSTATIC_ENGINE.get().defaultBlockState()
                .setValue(MagnetostaticEngineBlock.FACING, Direction.EAST));
        MagnetostaticEngineBlockEntity be = h.getBlockEntity(at, MagnetostaticEngineBlockEntity.class);
        for (int i = 0; i <= 5; i++) {
            be.faster();
        }
        h.succeedWhen(() -> {
            h.assertValueEqual(DynamoBlockEntity.energy(dynamo.input(), false), 10, "energy made");
            h.assertValueEqual(be.output(), new Drive(8, 32), "engine output");
        });
    }

    private static void dynamoCaps(GameTestHelper h) {
        h.setBlock(ENGINE, TorsionBlocks.DYNAMO.get().defaultBlockState().setValue(DynamoBlock.FACING, Direction.UP));
        DynamoBlockEntity be = h.getBlockEntity(ENGINE, DynamoBlockEntity.class);
        Drive in = new Drive(4096, 16384);
        h.assertValueEqual(DynamoBlockEntity.energy(in, false), 1024 * 8192 / 100, "energy without flux");
        h.assertValueEqual(DynamoBlockEntity.energy(in, true), 2048 * 8192 / 100, "energy with flux");
        ServerLevel level = h.getLevel();
        h.assertFalse(be.upgrade(level, new ItemStack(TorsionItems.EFFICIENCY_UPGRADE.get())), "efficiency fitted");
        h.assertTrue(be.upgrade(level, new ItemStack(TorsionItems.FLUX_UPGRADE.get())), "flux refused");
        h.assertFalse(be.upgrade(level, new ItemStack(TorsionItems.FLUX_UPGRADE.get())), "flux fitted twice");
        h.assertTrue(be.flux(), "flux");
        BlockPos abs = h.absolutePos(ENGINE);
        h.assertTrue(level.getCapability(Capabilities.Energy.BLOCK, abs, Direction.UP) != null, "no energy face");
        h.assertTrue(level.getCapability(Capabilities.Energy.BLOCK, abs, Direction.DOWN) == null,
                "energy at the shaft");
        h.succeed();
    }
}
