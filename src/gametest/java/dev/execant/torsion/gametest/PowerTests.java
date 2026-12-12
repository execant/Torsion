/*
 * In-world tests of drive propagation through the power train
 *
 * Every test is built on torsion:bench: a stone floor at y = 0, machines
 * at y = 1 and 2, the main line along z = 2.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.ClutchBlock;
import dev.execant.torsion.transmission.CrossShaftBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.transmission.ShaftBlockEntity;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

final class PowerTests {
    /* A DC engine coasts for 255 ticks; leave room for spin-up and travel */
    static final int MAX_TICKS = 400;
    private static final Drive DC = new Drive(EngineType.DC.torque(), EngineType.DC.omega());

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "engine_drives_shaft_line", PowerTests::engineDrivesShaftLine,
            "engine_coasts_down", PowerTests::engineCoastsDown,
            "gearbox_reduces_speed", PowerTests::gearboxReducesSpeed,
            "gearbox_overdrives", PowerTests::gearboxOverdrives,
            "clutch_needs_signal", PowerTests::clutchNeedsSignal,
            "bevel_gears_turn_upward", PowerTests::bevelGearsTurnUpward,
            "cross_shaft_keeps_paths_apart", PowerTests::crossShaftKeepsPathsApart,
            "wood_shaft_snaps_under_torque", PowerTests::woodShaftSnapsUnderTorque,
            "snapped_shaft_mends_with_rod", PowerTests::snappedShaftMendsWithRod,
            "shaft_tells_clients_the_face_it_reads", PowerTests::shaftReads);

    private PowerTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    private static void engine(GameTestHelper h, BlockPos pos, Direction out, boolean powered) {
        h.setBlock(pos, TorsionBlocks.DC_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, out));
        if (powered) {
            h.setBlock(pos.relative(out.getOpposite()), Blocks.REDSTONE_BLOCK);
        }
    }

    private static void shaft(GameTestHelper h, BlockPos pos, ShaftMaterial m, Direction out) {
        h.setBlock(pos, TorsionBlocks.SHAFTS.get(m).get().defaultBlockState().setValue(ShaftBlock.FACING, out));
    }

    /* Through the item component, as when a player places a gearbox */
    private static void gearbox(GameTestHelper h, BlockPos pos, int ratio, Direction out) {
        ShaftMaterial m = ShaftMaterial.STEEL;
        h.setBlock(pos, TorsionBlocks.GEARBOXES.get(m).get().defaultBlockState().setValue(GearboxBlock.FACING, out));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
        stack.set(TorsionComponents.RATIO, ratio);
        h.getBlockEntity(pos, GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
    }

    private static Drive output(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos, DriveBlockEntity.class).output();
    }

    private static void assertOutput(GameTestHelper h, BlockPos pos, Drive expected) {
        h.assertValueEqual(output(h, pos), expected, "drive out of " + pos.toShortString());
    }

    private static void engineDrivesShaftLine(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        for (int x = 2; x <= 6; x++) {
            shaft(h, at(x, 2), ShaftMaterial.STEEL, Direction.EAST);
        }
        h.succeedWhen(() -> assertOutput(h, at(6, 2), DC));
    }

    private static void engineCoastsDown(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        shaft(h, at(2, 2), ShaftMaterial.STEEL, Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> assertOutput(h, at(2, 2), DC))
                .thenExecute(() -> h.setBlock(at(0, 2), Blocks.AIR))
                .thenExecuteAfter(10, () -> {
                    Drive d = output(h, at(2, 2));
                    h.assertValueEqual(d.torque(), DC.torque(), "torque while coasting");
                    h.assertTrue(d.omega() > 0 && d.omega() < DC.omega(), "speed while coasting: " + d.omega());
                })
                .thenWaitUntil(() -> assertOutput(h, at(2, 2), Drive.NONE))
                .thenSucceed();
    }

    private static void gearboxReducesSpeed(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        gearbox(h, at(2, 2), 4, Direction.EAST);
        shaft(h, at(3, 2), ShaftMaterial.STEEL, Direction.EAST);
        h.succeedWhen(() -> assertOutput(h, at(3, 2), new Drive(16, 64)));
    }

    private static void gearboxOverdrives(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        gearbox(h, at(2, 2), 4, Direction.EAST);
        shaft(h, at(3, 2), ShaftMaterial.STEEL, Direction.EAST);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        BlockPos box = h.absolutePos(at(2, 2));
        block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        h.succeedWhen(() -> assertOutput(h, at(3, 2), new Drive(1, 1024)));
    }

    private static void clutchNeedsSignal(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        shaft(h, at(2, 2), ShaftMaterial.STEEL, Direction.EAST);
        h.setBlock(at(3, 2), TorsionBlocks.CLUTCH.get().defaultBlockState()
                .setValue(ClutchBlock.FACING, Direction.EAST));
        shaft(h, at(4, 2), ShaftMaterial.STEEL, Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> assertOutput(h, at(2, 2), DC))
                .thenExecuteFor(5, () -> assertOutput(h, at(4, 2), Drive.NONE))
                .thenExecute(() -> h.setBlock(at(3, 3), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> assertOutput(h, at(4, 2), DC))
                .thenSucceed();
    }

    private static void bevelGearsTurnUpward(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        h.setBlock(at(2, 2), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST)
                .setValue(BevelGearBlock.FACING, Direction.UP));
        BlockPos above = at(2, 2).above();
        shaft(h, above, ShaftMaterial.STEEL, Direction.UP);
        h.succeedWhen(() -> assertOutput(h, above, DC));
    }

    /* Path A runs west to east, path B north to south through the same block */
    private static void crossShaftKeepsPathsApart(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        engine(h, at(2, 1), Direction.SOUTH, false);
        h.setBlock(at(2, 2), TorsionBlocks.CROSS_SHAFT.get().defaultBlockState()
                .setValue(CrossShaftBlock.FACING, Direction.EAST));
        shaft(h, at(3, 2), ShaftMaterial.STEEL, Direction.EAST);
        shaft(h, at(2, 3), ShaftMaterial.STEEL, Direction.SOUTH);
        h.startSequence()
                .thenWaitUntil(() -> assertOutput(h, at(3, 2), DC))
                .thenExecute(() -> assertOutput(h, at(2, 3), Drive.NONE))
                .thenExecute(() -> h.setBlock(at(2, 0), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> assertOutput(h, at(2, 3), DC))
                .thenExecute(() -> assertOutput(h, at(3, 2), DC))
                .thenSucceed();
    }

    /* Two 16:1 reductions put 1024 N·m on a shaft rated for 278 */
    private static void woodShaftSnapsUnderTorque(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        gearbox(h, at(2, 2), 16, Direction.EAST);
        gearbox(h, at(3, 2), 16, Direction.EAST);
        shaft(h, at(4, 2), ShaftMaterial.WOOD, Direction.EAST);
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockEntity(at(4, 2), ShaftBlockEntity.class).failed(), "wood shaft still whole");
            assertOutput(h, at(4, 2), Drive.NONE);
        });
    }

    private static void snappedShaftMendsWithRod(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST, true);
        gearbox(h, at(2, 2), 16, Direction.EAST);
        gearbox(h, at(3, 2), 16, Direction.EAST);
        shaft(h, at(4, 2), ShaftMaterial.WOOD, Direction.EAST);
        ShaftBlockEntity be = h.getBlockEntity(at(4, 2), ShaftBlockEntity.class);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(be.failed(), "wood shaft still whole"))
                .thenExecute(() -> {
                    h.setBlock(at(3, 2), Blocks.AIR);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.OAK_PLANKS));
                    h.useBlock(at(4, 2), player);
                    h.assertTrue(be.failed(), "mended by planks");
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
                    h.useBlock(at(4, 2), player);
                    h.assertFalse(be.failed(), "still failed after a stick");
                })
                .thenSucceed();
    }

    /* What IO goggles show: a shaft facing east reads its west face alone, once a second */
    private static void shaftReads(GameTestHelper h) {
        shaft(h, at(2, 2), ShaftMaterial.STEEL, Direction.EAST);
        ShaftBlockEntity s = h.getBlockEntity(at(2, 2), ShaftBlockEntity.class);
        h.succeedWhen(() -> {
            for (Direction d : Direction.values()) {
                h.assertValueEqual(s.reads(d), d == Direction.WEST, d + " face read");
            }
        });
    }
}
