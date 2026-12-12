/*
 * In-world tests of the transmission machines past the first milestone
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.AccumulatorBlock;
import dev.execant.torsion.transmission.AccumulatorBlockEntity;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.BevelGearBlockEntity;
import dev.execant.torsion.transmission.BevelGearMenu;
import dev.execant.torsion.transmission.BusControllerBlock;
import dev.execant.torsion.transmission.BusControllerBlockEntity;
import dev.execant.torsion.transmission.CvtBlock;
import dev.execant.torsion.transmission.CvtBlockEntity;
import dev.execant.torsion.transmission.DistributionClutchBlock;
import dev.execant.torsion.transmission.DistributionClutchBlockEntity;
import dev.execant.torsion.transmission.DynamometerBlock;
import dev.execant.torsion.transmission.FlywheelBlock;
import dev.execant.torsion.transmission.FlywheelMaterial;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.HighRatioGearboxBlock;
import dev.execant.torsion.transmission.HighRatioGearboxBlockEntity;
import dev.execant.torsion.transmission.PowerBusBlockEntity;
import dev.execant.torsion.transmission.PulleyBlock;
import dev.execant.torsion.transmission.PulleyBlockEntity;
import dev.execant.torsion.transmission.SelectorClutchBlock;
import dev.execant.torsion.transmission.SelectorClutchBlockEntity;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.transmission.ShaftBlockEntity;
import dev.execant.torsion.transmission.SplitterBlock;
import dev.execant.torsion.transmission.SplitterBlockEntity;
import dev.execant.torsion.transmission.WinderBlock;
import dev.execant.torsion.transmission.WinderBlockEntity;
import dev.execant.torsion.transmission.WormGearboxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.RepeaterBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class TransmissionTests {
    static final int MAX_TICKS = 200;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("bevel_gears_take_their_sides_from_the_screen", TransmissionTests::bevelScreen),
            Map.entry("flywheel_spins_up", TransmissionTests::flywheelSpinsUp),
            Map.entry("flywheel_coasts_without_load", TransmissionTests::flywheelCoasts),
            Map.entry("flywheel_needs_its_minimum_torque", TransmissionTests::flywheelNeedsMinimum),
            Map.entry("flywheel_cannot_drive_a_heavier_one", TransmissionTests::flywheelCannotDriveHeavier),
            Map.entry("splitter_shares_torque", TransmissionTests::splitterShares),
            Map.entry("splitter_adds_matched_inputs", TransmissionTests::splitterAdds),
            Map.entry("splitter_fights_mismatched_inputs", TransmissionTests::splitterFights),
            Map.entry("splitter_fails_on_a_loop", TransmissionTests::splitterLoops),
            Map.entry("splitter_strains_under_five_engines", h -> fiveEngines(h, false)),
            Map.entry("bedrock_splitter_takes_five_engines", h -> fiveEngines(h, true)),
            Map.entry("selector_clutch_passes_straight_through", TransmissionTests::selectorStraight),
            Map.entry("selector_clutch_follows_redstone", TransmissionTests::selectorTurns),
            Map.entry("distribution_clutch_serves_requests", TransmissionTests::distributionServes),
            Map.entry("distribution_clutch_follows_redstone", TransmissionTests::distributionRedstone),
            Map.entry("worm_gearbox_reduces_with_losses", TransmissionTests::wormGearbox),
            Map.entry("high_ratio_gearbox_runs_on_lubricant", TransmissionTests::highRatioLubricant),
            Map.entry("high_ratio_gearbox_speed_mode", TransmissionTests::highRatioSpeed),
            Map.entry("cvt_needs_lubricant_and_last_belt", TransmissionTests::cvtReady),
            Map.entry("cvt_ratio_limited_by_belts", TransmissionTests::cvtBelts),
            Map.entry("cvt_holds_a_target_torque", TransmissionTests::cvtAuto),
            Map.entry("cvt_follows_redstone", TransmissionTests::cvtRedstone),
            Map.entry("accumulator_winds_until_too_tight", TransmissionTests::accumulatorWinds),
            Map.entry("accumulator_releases_on_redstone", TransmissionTests::accumulatorReleases),
            Map.entry("pulley_carries_power", TransmissionTests::pulleyCarries),
            Map.entry("split_pulley_shares_power", TransmissionTests::pulleySplits),
            Map.entry("pulley_link_costs_belts", TransmissionTests::pulleyCost),
            Map.entry("pulley_coasts_when_unlinked", TransmissionTests::pulleyCoasts),
            Map.entry("takeoff_pulley_moves_64", TransmissionTests::takeoff),
            Map.entry("winder_winds_as_far_as_the_torque_pulls", TransmissionTests::winderWinds),
            Map.entry("winder_unwinds_a_coil", TransmissionTests::winderUnwinds),
            Map.entry("dynamometer_passes_and_signals", TransmissionTests::dynamometer),
            Map.entry("power_bus_shares_over_its_sides", TransmissionTests::powerBus),
            Map.entry("power_bus_needs_lubricant", TransmissionTests::powerBusDry));

    /* Far-off chunks in two dimensions can take a while to start ticking */
    static final int PORTAL_TICKS = 600;
    static final Map<String, Consumer<GameTestHelper>> PORTAL_TESTS = Map.of(
            "shaft_drives_through_a_portal", TransmissionTests::portalShaft);

    private TransmissionTests() {
    }

    static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    static void engine(GameTestHelper h, BlockPos pos, Direction out) {
        h.setBlock(pos, TorsionBlocks.DC_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, out));
        h.setBlock(pos.relative(out.getOpposite()), Blocks.REDSTONE_BLOCK);
    }

    /* Lubricated, so the test does not depend on how fast a dry gearbox wears */
    static void gearbox(GameTestHelper h, BlockPos pos, int ratio, Direction out) {
        gearbox(h, pos, ratio, out, ShaftMaterial.STEEL);
    }

    static void gearbox(GameTestHelper h, BlockPos pos, int ratio, Direction out, ShaftMaterial m) {
        h.setBlock(pos, TorsionBlocks.GEARBOXES.get(m).get().defaultBlockState().setValue(GearboxBlock.FACING, out));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
        stack.set(TorsionComponents.RATIO, ratio);
        stack.set(TorsionComponents.LUBRICANT, 1000);
        h.getBlockEntity(pos, GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
    }

    static void shaft(GameTestHelper h, BlockPos pos, Direction out) {
        h.setBlock(pos, TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(ShaftBlock.FACING, out));
    }

    static void flywheel(GameTestHelper h, BlockPos pos, FlywheelMaterial m, Direction out) {
        h.setBlock(pos, TorsionBlocks.FLYWHEELS.get(m).get().defaultBlockState().setValue(FlywheelBlock.FACING, out));
    }

    static void splitter(GameTestHelper h, BlockPos pos, Direction out, Direction bend, boolean split) {
        h.setBlock(pos, TorsionBlocks.SPLITTER.get().defaultBlockState().setValue(SplitterBlock.FACING, out)
                .setValue(SplitterBlock.BEND, bend).setValue(SplitterBlock.SPLIT, split));
    }

    static void bevel(GameTestHelper h, BlockPos pos, Direction in, Direction out) {
        h.setBlock(pos, TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, in).setValue(BevelGearBlock.FACING, out));
    }

    static Drive output(GameTestHelper h, BlockPos pos) {
        return h.getBlockEntity(pos, DriveBlockEntity.class).output();
    }

    /* A DC engine through a 16:1 gearbox gives 64 N·m at 16 rad/s */
    private static void geared(GameTestHelper h, FlywheelMaterial m) {
        engine(h, at(1, 2), Direction.EAST);
        gearbox(h, at(2, 2), 16, Direction.EAST);
        flywheel(h, at(3, 2), m, Direction.EAST);
        shaft(h, at(4, 2), Direction.EAST);
    }

    /* 64 N·m on a 99.4 kg·m² rotor: 1 rad/s every 2 ticks, capped at 16 N·m */
    private static void flywheelSpinsUp(GameTestHelper h) {
        geared(h, FlywheelMaterial.WOOD);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(output(h, at(4, 2)).omega() > 0, "rotor still"))
                .thenExecute(() -> h.assertTrue(output(h, at(4, 2)).omega() < 16, "spun up at once"))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(4, 2)), new Drive(16, 16), "flywheel output"))
                .thenSucceed();
    }

    private static void flywheelCoasts(GameTestHelper h) {
        geared(h, FlywheelMaterial.WOOD);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(4, 2)), new Drive(16, 16), "flywheel output"))
                .thenExecute(() -> h.setBlock(at(2, 2), Blocks.AIR))
                .thenExecuteAfter(40, () -> h.assertValueEqual(output(h, at(4, 2)), new Drive(16, 16),
                        "unloaded flywheel after 40 ticks"))
                .thenSucceed();
    }

    private static void flywheelNeedsMinimum(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST);
        flywheel(h, at(2, 2), FlywheelMaterial.STONE, Direction.EAST);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(output(h, at(2, 2)), Drive.NONE, "stone flywheel on 4 N·m");
            h.succeed();
        });
    }

    /* The iron rotor holds back its rated 512 N·m against the wooden one */
    private static void flywheelCannotDriveHeavier(GameTestHelper h) {
        geared(h, FlywheelMaterial.WOOD);
        flywheel(h, at(4, 2), FlywheelMaterial.IRON, Direction.EAST);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "wooden flywheel under an iron one");
            h.succeed();
        });
    }

    /* 64 N·m at 16 rad/s shared evenly, then 3:1 toward the line */
    private static void splitterShares(GameTestHelper h) {
        engine(h, at(0, 2), Direction.EAST);
        gearbox(h, at(1, 2), 16, Direction.EAST);
        splitter(h, at(2, 2), Direction.EAST, Direction.NORTH, true);
        shaft(h, at(3, 2), Direction.EAST);
        shaft(h, at(2, 1), Direction.NORTH);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(32, 16), "in-line output"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 1)), new Drive(32, 16), "branch output"))
                .thenExecute(() -> h.getBlockEntity(at(2, 2), SplitterBlockEntity.class).setRatio(4))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(48, 16), "3:1 in line"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 1)), new Drive(16, 16), "3:1 branch"))
                .thenSucceed();
    }

    private static void splitterAdds(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST);
        engine(h, at(2, 1), Direction.SOUTH);
        splitter(h, at(2, 2), Direction.EAST, Direction.NORTH, false);
        shaft(h, at(3, 2), Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(8, 256), "merged output"))
                .thenSucceed();
    }

    /* 4 N·m at 256 rad/s against 64 N·m at 16 rad/s: never more than the weaker torque */
    private static void splitterFights(GameTestHelper h) {
        engine(h, at(0, 2), Direction.EAST);
        gearbox(h, at(1, 2), 16, Direction.EAST);
        engine(h, at(2, 1), Direction.SOUTH);
        splitter(h, at(2, 2), Direction.EAST, Direction.NORTH, false);
        h.runAfterDelay(40, () -> {
            Drive d = h.getBlockEntity(at(2, 2), SplitterBlockEntity.class).output();
            h.assertTrue(d.torque() <= 4 && d.omega() <= 256, "mismatched inputs gave " + d);
            h.succeed();
        });
    }

    /* Buttons 0 to 5 pick the input, 6 to 11 the output; an output in line with the input is refused */
    private static void bevelScreen(GameTestHelper h) {
        BlockPos pos = at(1, 1);
        bevel(h, pos, Direction.SOUTH, Direction.EAST);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        AbstractContainerMenu menu = h.getBlockEntity(pos, BevelGearBlockEntity.class)
                .createMenu(0, player.getInventory(), player);
        BlockState state = h.getBlockState(pos);
        menu.clickMenuButton(player, BevelGearMenu.OUTPUTS + Direction.UP.ordinal());
        h.assertValueEqual(h.getBlockState(pos).getValue(BevelGearBlock.FACING), Direction.UP, "output");
        menu.clickMenuButton(player, BevelGearMenu.OUTPUTS + Direction.NORTH.ordinal());
        h.assertValueEqual(h.getBlockState(pos).getValue(BevelGearBlock.FACING), Direction.UP, "output in line");
        menu.clickMenuButton(player, Direction.EAST.ordinal());
        h.assertValueEqual(h.getBlockState(pos).getValue(BevelGearBlock.INPUT), Direction.EAST, "input");
        h.assertValueEqual(h.getBlockState(pos).getValue(BevelGearBlock.FACING), Direction.UP, "kept output");
        menu.clickMenuButton(player, Direction.DOWN.ordinal());
        h.assertTrue(BevelGearBlock.turns(Direction.DOWN, h.getBlockState(pos).getValue(BevelGearBlock.FACING)),
                "output moved off the input's axis");
        h.assertFalse(menu.clickMenuButton(player, 2 * BevelGearMenu.OUTPUTS), "button past the outputs");
        h.assertFalse(state == h.getBlockState(pos), "state unchanged");
        h.succeed();
    }

    /* The output comes round through three bevel gears into the branch */
    private static void splitterLoops(GameTestHelper h) {
        engine(h, at(1, 3), Direction.EAST);
        splitter(h, at(2, 3), Direction.EAST, Direction.NORTH, false);
        bevel(h, at(3, 3), Direction.WEST, Direction.NORTH);
        bevel(h, at(3, 2), Direction.SOUTH, Direction.WEST);
        bevel(h, at(2, 2), Direction.EAST, Direction.SOUTH);
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(
                        h.getBlockEntity(at(2, 3), SplitterBlockEntity.class).failed(), "looped splitter intact"))
                .thenSucceed();
    }

    /* Two engines from the west, three from the north, merged at (4, 4) */
    private static void fiveEngines(GameTestHelper h, boolean bedrock) {
        engine(h, at(2, 4), Direction.EAST);
        engine(h, at(3, 3), Direction.SOUTH);
        splitter(h, at(3, 4), Direction.EAST, Direction.NORTH, false);
        engine(h, at(4, 1), Direction.SOUTH);
        engine(h, at(5, 2), Direction.WEST);
        splitter(h, at(4, 2), Direction.SOUTH, Direction.EAST, false);
        engine(h, at(5, 3), Direction.WEST);
        splitter(h, at(4, 3), Direction.SOUTH, Direction.EAST, false);
        splitter(h, at(4, 4), Direction.EAST, Direction.NORTH, false);
        shaft(h, at(5, 4), Direction.EAST);
        SplitterBlockEntity last = h.getBlockEntity(at(4, 4), SplitterBlockEntity.class);
        if (bedrock) {
            ItemStack stack = new ItemStack(TorsionItems.SPLITTER.get());
            stack.set(TorsionComponents.BEDROCK_GEARS, Unit.INSTANCE);
            last.applyComponentsFromItemStack(stack);
            h.startSequence()
                    .thenWaitUntil(() -> h.assertValueEqual(output(h, at(5, 4)), new Drive(20, 256), "five engines"))
                    .thenExecuteAfter(40, () -> h.assertFalse(last.failed(), "bedrock splitter failed"))
                    .thenSucceed();
        } else {
            h.startSequence()
                    .thenWaitUntil(() -> h.assertTrue(last.failed(), "steel splitter took five engines"))
                    .thenSucceed();
        }
    }

    private static SelectorClutchBlockEntity selector(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST);
        h.setBlock(at(2, 2), TorsionBlocks.SELECTOR_CLUTCH.get().defaultBlockState()
                .setValue(SelectorClutchBlock.INPUT, Direction.WEST));
        shaft(h, at(3, 2), Direction.EAST);
        shaft(h, at(2, 1), Direction.NORTH);
        return h.getBlockEntity(at(2, 2), SelectorClutchBlockEntity.class);
    }

    private static void selectorStraight(GameTestHelper h) {
        selector(h);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(4, 256), "in-line output"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 1)), Drive.NONE, "north output"))
                .thenSucceed();
    }

    /* Level 15 from a repeater turns the output from east to north */
    private static void selectorTurns(GameTestHelper h) {
        SelectorClutchBlockEntity be = selector(h);
        while (be.side(15) != Direction.NORTH) {
            be.cycle(15);
        }
        h.setBlock(at(2, 3), Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.SOUTH));
        h.setBlock(at(2, 4), Blocks.REDSTONE_BLOCK);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(2, 1)), new Drive(4, 256), "north output"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "in-line output"))
                .thenSucceed();
    }

    /* 64 N·m at 16 rad/s from the west, shafts on the other three faces */
    private static DistributionClutchBlockEntity distribution(GameTestHelper h) {
        engine(h, at(0, 2), Direction.EAST);
        gearbox(h, at(1, 2), 16, Direction.EAST);
        h.setBlock(at(2, 2), TorsionBlocks.DISTRIBUTION_CLUTCH.get().defaultBlockState()
                .setValue(DistributionClutchBlock.INPUT, Direction.WEST));
        shaft(h, at(3, 2), Direction.EAST);
        shaft(h, at(2, 1), Direction.NORTH);
        shaft(h, at(2, 3), Direction.SOUTH);
        return h.getBlockEntity(at(2, 2), DistributionClutchBlockEntity.class);
    }

    private static void distributionServes(GameTestHelper h) {
        DistributionClutchBlockEntity be = distribution(h);
        be.toggle(Direction.NORTH);
        be.toggle(Direction.SOUTH);
        be.setRequest(Direction.NORTH, 20);
        be.setRequest(Direction.SOUTH, 30);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(14, 16), "in-line rest"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 1)), new Drive(20, 16), "north"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 3)), new Drive(30, 16), "south"))
                .thenExecute(() -> be.setRequest(Direction.SOUTH, 60))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(2, 3)), new Drive(44, 16), "south short"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 1)), new Drive(20, 16), "north first"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "nothing left"))
                .thenSucceed();
    }

    /* Level 15 from a repeater on the south face opens every side; without a signal none is open,
     * the in-line output included */
    private static void distributionRedstone(GameTestHelper h) {
        DistributionClutchBlockEntity be = distribution(h);
        be.toggleRedstone();
        be.setRequest(Direction.NORTH, 10);
        h.setBlock(at(2, 3), Blocks.REPEATER.defaultBlockState().setValue(RepeaterBlock.FACING, Direction.SOUTH));
        h.startSequence()
                .thenExecuteAfter(20, () -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "unpowered"))
                .thenExecute(() -> h.setBlock(at(2, 4), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(54, 16), "in line"))
                .thenExecute(() -> h.assertValueEqual(output(h, at(2, 1)), new Drive(10, 16), "north"))
                .thenSucceed();
    }

    private static void wormGearbox(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST);
        h.setBlock(at(2, 2), TorsionBlocks.WORM_GEARBOX.get().defaultBlockState()
                .setValue(WormGearboxBlock.FACING, Direction.EAST));
        shaft(h, at(3, 2), Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(256, 3), "worm output"))
                .thenSucceed();
    }

    private static HighRatioGearboxBlockEntity highRatio(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, TorsionBlocks.HIGH_RATIO_GEARBOX.get().defaultBlockState()
                .setValue(HighRatioGearboxBlock.FACING, Direction.EAST));
        return h.getBlockEntity(pos, HighRatioGearboxBlockEntity.class);
    }

    private static void highRatioLubricant(GameTestHelper h) {
        engine(h, at(1, 2), Direction.EAST);
        HighRatioGearboxBlockEntity box = highRatio(h, at(2, 2));
        shaft(h, at(3, 2), Direction.EAST);
        h.startSequence()
                .thenExecuteAfter(20, () -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "dry output"))
                .thenExecute(() -> box.addLubricant(1000))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(1024, 1), "torque mode"))
                .thenExecuteAfter(20, () -> h.assertTrue(box.lubricant() < 1000, "no lubricant drawn"))
                .thenSucceed();
    }

    /* 256 N·m at 3 rad/s from a worm gearbox, back up 256 times */
    private static void highRatioSpeed(GameTestHelper h) {
        engine(h, at(0, 2), Direction.EAST);
        h.setBlock(at(1, 2), TorsionBlocks.WORM_GEARBOX.get().defaultBlockState()
                .setValue(WormGearboxBlock.FACING, Direction.EAST));
        HighRatioGearboxBlockEntity box = highRatio(h, at(2, 2));
        TorsionBlocks.HIGH_RATIO_GEARBOX.get().switchMode(h.getLevel(), h.absolutePos(at(2, 2)),
                h.getBlockState(at(2, 2)));
        box.addLubricant(1000);
        shaft(h, at(3, 2), Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(1, 768), "speed mode"))
                .thenSucceed();
    }

    /* A DC engine into a CVT at (2, 2) with {@code belts} belts in a row and the last belt fitted */
    private static CvtBlockEntity cvt(GameTestHelper h, int belts, boolean ready) {
        engine(h, at(1, 2), Direction.EAST);
        h.setBlock(at(2, 2), TorsionBlocks.CVT.get().defaultBlockState().setValue(CvtBlock.FACING, Direction.EAST));
        shaft(h, at(3, 2), Direction.EAST);
        CvtBlockEntity be = h.getBlockEntity(at(2, 2), CvtBlockEntity.class);
        for (int i = 0; i < belts; i++) {
            be.belts().setItem(i, new ItemStack(TorsionItems.DRIVE_BELT.get()));
        }
        if (ready) {
            be.belts().setItem(CvtBlockEntity.BELTS - 1, new ItemStack(TorsionItems.DRIVE_BELT.get()));
            be.addLubricant(1000);
        }
        return be;
    }

    private static void cvtReady(GameTestHelper h) {
        CvtBlockEntity be = cvt(h, 0, false);
        h.startSequence()
                .thenExecuteAfter(20, () -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "dry, beltless"))
                .thenExecute(() -> be.addLubricant(1000))
                .thenExecuteAfter(20, () -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "no last belt"))
                .thenExecute(() -> be.belts().setItem(CvtBlockEntity.BELTS - 1,
                        new ItemStack(TorsionItems.DRIVE_BELT.get())))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(4, 256), "1:1"))
                .thenSucceed();
    }

    /* Three belts allow 4:1 at most, so 8:1 torque is cut to 4:1 */
    private static void cvtBelts(GameTestHelper h) {
        CvtBlockEntity be = cvt(h, 3, true);
        be.setRatio(-8);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(16, 64), "4:1 torque"))
                .thenExecute(be::flipRatio)
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(1, 1024), "4:1 speed"))
                .thenSucceed();
    }

    private static void cvtAuto(GameTestHelper h) {
        CvtBlockEntity be = cvt(h, 7, true);
        be.cycleMode();
        be.cycleMode();
        be.setTarget(16);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(16, 64), "16 N·m target"))
                .thenSucceed();
    }

    /* Unpowered 1:1, powered 2:1 torque */
    private static void cvtRedstone(GameTestHelper h) {
        CvtBlockEntity be = cvt(h, 1, true);
        be.cycleMode();
        for (int i = 0; i < 7; i++) {
            be.cycleState(true);
        }
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(4, 256), "unpowered"))
                .thenExecute(() -> h.setBlock(at(2, 3), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(8, 128), "powered"))
                .thenSucceed();
    }

    private static AccumulatorBlockEntity accumulator(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, TorsionBlocks.ACCUMULATOR.get().defaultBlockState()
                .setValue(AccumulatorBlock.FACING, Direction.EAST));
        return h.getBlockEntity(pos, AccumulatorBlockEntity.class);
    }

    /* 64 N·m winds it for a tick or two, until past 1280 stored the spring wants 128 N·m */
    private static void accumulatorWinds(GameTestHelper h) {
        engine(h, at(0, 2), Direction.EAST);
        gearbox(h, at(1, 2), 16, Direction.EAST);
        AccumulatorBlockEntity be = accumulator(h, at(2, 2));
        long[] wound = new long[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(be.energy() >= 1280, "spring not wound"))
                .thenExecute(() -> wound[0] = be.energy())
                .thenExecuteAfter(20, () -> h.assertValueEqual(be.energy(), wound[0], "energy after stalling"))
                .thenSucceed();
    }

    /* 1 MJ allows 256 N·m, so a 1000 N·m request is cut */
    private static void accumulatorReleases(GameTestHelper h) {
        AccumulatorBlockEntity be = accumulator(h, at(2, 2));
        ItemStack stack = new ItemStack(TorsionItems.ACCUMULATOR.get());
        stack.set(TorsionComponents.STORED_ENERGY, 20 * 1_000_000L);
        be.applyComponentsFromItemStack(stack);
        be.setRelease(1000, 10);
        shaft(h, at(3, 2), Direction.EAST);
        h.startSequence()
                .thenExecuteAfter(10, () -> h.assertValueEqual(output(h, at(3, 2)), Drive.NONE, "unpowered"))
                .thenExecute(() -> h.setBlock(at(2, 3), Blocks.REDSTONE_BLOCK))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 2)), new Drive(256, 10), "release"))
                .thenExecute(() -> h.assertTrue(be.energy() < 20 * 1_000_000L, "energy not spent"))
                .thenSucceed();
    }

    private static PulleyBlockEntity pulley(GameTestHelper h, BlockPos pos, Block block, Direction axle,
            boolean driven) {
        h.setBlock(pos, block.defaultBlockState().setValue(PulleyBlock.FACING, axle)
                .setValue(PulleyBlock.DRIVEN, driven));
        return h.getBlockEntity(pos, PulleyBlockEntity.class);
    }

    /* Engine into a pulley at (2, 1), belted to a driven pulley at (2, 4) driving a shaft east */
    private static PulleyBlockEntity[] belted(GameTestHelper h, boolean split) {
        engine(h, at(1, 1), Direction.EAST);
        PulleyBlockEntity driver = pulley(h, at(2, 1), TorsionBlocks.PULLEY.get(), Direction.WEST, false);
        if (split) {
            h.setBlock(at(2, 1), h.getBlockState(at(2, 1)).setValue(PulleyBlock.SPLIT, true));
            driver = h.getBlockEntity(at(2, 1), PulleyBlockEntity.class);
            shaft(h, at(3, 1), Direction.EAST);
        }
        PulleyBlockEntity driven = pulley(h, at(2, 4), TorsionBlocks.PULLEY.get(), Direction.EAST, true);
        shaft(h, at(3, 4), Direction.EAST);
        return new PulleyBlockEntity[] {driver, driven};
    }

    private static void pulleyCarries(GameTestHelper h) {
        PulleyBlockEntity[] p = belted(h, false);
        h.assertTrue(p[0].link(p[1]), "pulleys not linked");
        h.succeedWhen(() -> h.assertValueEqual(output(h, at(3, 4)), new Drive(4, 256), "belt output"));
    }

    private static void pulleySplits(GameTestHelper h) {
        PulleyBlockEntity[] p = belted(h, true);
        h.assertTrue(p[0].link(p[1]), "pulleys not linked");
        h.succeedWhen(() -> {
            h.assertValueEqual(output(h, at(3, 1)), new Drive(2, 256), "back output");
            h.assertValueEqual(output(h, at(3, 4)), new Drive(2, 256), "belt output");
        });
    }

    /* Two blocks between the pulleys take two belts, and one belt is not enough */
    private static void pulleyCost(GameTestHelper h) {
        PulleyBlockEntity[] p = belted(h, false);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack one = new ItemStack(TorsionItems.DRIVE_BELT.get());
        p[0].connect(h.absolutePos(at(2, 4)), one, player);
        h.assertTrue(p[0].link() == null, "linked with one belt");
        ItemStack stack = new ItemStack(TorsionItems.DRIVE_BELT.get(), 8);
        p[0].connect(h.absolutePos(at(2, 4)), stack, player);
        h.assertValueEqual(stack.getCount(), 6, "belts left");
        h.assertValueEqual(p[1].link(), h.absolutePos(at(2, 1)), "driven end's link");
        h.succeed();
    }

    /* Breaking the driving end drops the belt and leaves the other end coasting down */
    private static void pulleyCoasts(GameTestHelper h) {
        PulleyBlockEntity[] p = belted(h, false);
        p[0].link(p[1]);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 4)), new Drive(4, 256), "belt output"))
                .thenExecute(() -> h.destroyBlock(at(2, 1)))
                .thenExecuteAfter(2, () -> {
                    h.assertItemEntityCountIs(TorsionItems.DRIVE_BELT.get(), at(2, 1), 2, 2);
                    int omega = output(h, at(2, 4)).omega();
                    h.assertTrue(omega > 0 && omega < 256, "not coasting: " + omega);
                })
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 4)), Drive.NONE, "stopped"))
                .thenSucceed();
    }

    /* 128 N·m in: 64 carry on in line, 64 cross on the belt and come out at half speed */
    private static void takeoff(GameTestHelper h) {
        engine(h, at(1, 1), Direction.EAST);
        gearbox(h, at(2, 1), 16, Direction.EAST);
        gearbox(h, at(3, 1), 2, Direction.EAST);
        Block block = TorsionBlocks.TAKEOFF_PULLEY.get();
        PulleyBlockEntity driver = pulley(h, at(4, 1), block, Direction.WEST, false);
        shaft(h, at(5, 1), Direction.EAST);
        PulleyBlockEntity driven = pulley(h, at(4, 4), block, Direction.WEST, true);
        shaft(h, at(5, 4), Direction.EAST);
        h.assertTrue(driver.link(driven), "pulleys not linked");
        h.succeedWhen(() -> {
            h.assertValueEqual(output(h, at(5, 1)), new Drive(64, 8), "in line");
            h.assertValueEqual(output(h, at(5, 4)), new Drive(64, 4), "taken off");
        });
    }

    private static WinderBlockEntity winder(GameTestHelper h, BlockPos pos, Direction shaft, int charge) {
        h.setBlock(pos, TorsionBlocks.WINDER.get().defaultBlockState().setValue(WinderBlock.FACING, shaft));
        WinderBlockEntity be = h.getBlockEntity(pos, WinderBlockEntity.class);
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, charge);
        be.coil().setItem(0, coil);
        return be;
    }

    /* 4 N·m winds a plain coil to 4 turns and no further */
    private static void winderWinds(GameTestHelper h) {
        engine(h, at(1, 1), Direction.EAST);
        WinderBlockEntity be = winder(h, at(2, 1), Direction.WEST, 0);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(TensionCoilItem.charge(be.coil().getItem(0)), 4, "turns"))
                .thenExecuteAfter(20, () -> h.assertValueEqual(TensionCoilItem.charge(be.coil().getItem(0)), 4,
                        "turns after stalling"))
                .thenSucceed();
    }

    /* Two turns give 8 N·m at 1024 rad/s for 40 ticks */
    private static void winderUnwinds(GameTestHelper h) {
        WinderBlockEntity be = winder(h, at(2, 1), Direction.EAST, 2);
        be.toggle();
        shaft(h, at(3, 1), Direction.EAST);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 1)), new Drive(8, 1024), "unwinding"))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(3, 1)), Drive.NONE, "run down"))
                .thenExecute(() -> h.assertValueEqual(TensionCoilItem.charge(be.coil().getItem(0)), 0, "turns left"))
                .thenSucceed();
    }

    /* 1024 W through the dynamometer: the shaft after it turns as before, a comparator reads 1 */
    private static void dynamometer(GameTestHelper h) {
        engine(h, at(1, 1), Direction.EAST);
        h.setBlock(at(2, 1), TorsionBlocks.DYNAMOMETER.get().defaultBlockState()
                .setValue(DynamometerBlock.FACING, Direction.EAST));
        shaft(h, at(3, 1), Direction.EAST);
        h.setBlock(at(2, 2), Blocks.COMPARATOR.defaultBlockState()
                .setValue(ComparatorBlock.FACING, Direction.NORTH));
        h.succeedWhen(() -> {
            h.assertValueEqual(output(h, at(3, 1)), new Drive(4, 256), "after the dynamometer");
            h.assertValueEqual(h.getBlockEntity(at(2, 2), ComparatorBlockEntity.class).getOutputSignal(), 1,
                    "comparator signal");
        });
    }

    /* 64 N·m at 16 rad/s into a controller at (3, 1), two bus blocks east and south-east of it */
    private static BusControllerBlockEntity bus(GameTestHelper h, boolean lubricated) {
        engine(h, at(1, 1), Direction.EAST);
        gearbox(h, at(2, 1), 16, Direction.EAST);
        h.setBlock(at(3, 1), TorsionBlocks.BUS_CONTROLLER.get().defaultBlockState()
                .setValue(BusControllerBlock.FACING, Direction.WEST));
        BusControllerBlockEntity c = h.getBlockEntity(at(3, 1), BusControllerBlockEntity.class);
        if (lubricated) {
            c.addLubricant(1000);
        }
        h.setBlock(at(4, 1), TorsionBlocks.POWER_BUS.get());
        h.setBlock(at(4, 2), TorsionBlocks.POWER_BUS.get());
        busGear(h, at(4, 1), Direction.NORTH, 2, true);
        busGear(h, at(4, 1), Direction.EAST, 2, false);
        busGear(h, at(4, 2), Direction.EAST, 4, false);
        shaft(h, at(4, 0), Direction.NORTH);
        shaft(h, at(5, 1), Direction.EAST);
        shaft(h, at(5, 2), Direction.EAST);
        return c;
    }

    private static void busGear(GameTestHelper h, BlockPos pos, Direction side, int ratio, boolean speed) {
        PowerBusBlockEntity be = h.getBlockEntity(pos, PowerBusBlockEntity.class);
        be.insert(side, new ItemStack(TorsionItems.part(GearPart.unit(ratio), ShaftMaterial.STEEL)));
        if (speed) {
            be.toggleMode(side);
        }
    }

    /* Three output sides share 64 N·m, 21 each, then each gear unit works on its share */
    private static void powerBus(GameTestHelper h) {
        bus(h, true);
        h.succeedWhen(() -> {
            h.assertValueEqual(output(h, at(4, 0)), new Drive(10, 32), "north, speed 2:1");
            h.assertValueEqual(output(h, at(5, 1)), new Drive(42, 8), "east, torque 2:1");
            h.assertValueEqual(output(h, at(5, 2)), new Drive(84, 4), "second block, torque 4:1");
        });
    }

    private static void powerBusDry(GameTestHelper h) {
        BusControllerBlockEntity c = bus(h, false);
        h.startSequence()
                .thenExecuteAfter(30, () -> h.assertValueEqual(output(h, at(5, 1)), Drive.NONE, "dry"))
                .thenExecute(() -> c.addLubricant(1000))
                .thenWaitUntil(() -> h.assertValueEqual(output(h, at(5, 1)), new Drive(42, 8), "lubricated"))
                .thenSucceed();
    }

    /*
     * Far from the bench, as the nether has no room at the bench's height: an engine drives a shaft
     * into a nether portal block, and the shaft beside the block at an eighth of its coordinates in
     * the nether turns. The chunks are forced as a player standing there would keep them, and each line
     * is cased in obsidian first: a frameless portal block turns to air when the block above or below it
     * changes, and what the nether generates round the far one is not the test's to choose.
     */
    private static void portalShaft(GameTestHelper h) {
        ServerLevel over = h.getLevel();
        ServerLevel nether = over.getServer().getLevel(Level.NETHER);
        BlockPos portal = new BlockPos(8004, 100, 8004);
        BlockPos far = new BlockPos(1000, 100, 1000);
        over.setChunkForced(portal.getX() >> 4, portal.getZ() >> 4, true);
        nether.setChunkForced(far.getX() >> 4, far.getZ() >> 4, true);
        h.startSequence()
                /* Blocks set into a chunk before it ticks may never tick themselves */
                .thenWaitUntil(() -> {
                    h.assertTrue(over.shouldTickBlocksAt(portal), "near chunk ticking");
                    h.assertTrue(nether.shouldTickBlocksAt(far), "far chunk ticking");
                })
                .thenExecute(() -> portalShafts(over, nether, portal, far))
                .thenWaitUntil(() -> {
                    ShaftBlockEntity out = (ShaftBlockEntity) nether.getBlockEntity(far.south());
                    h.assertValueEqual(out.output(), new Drive(4, 256), "far shaft");
                    h.assertTrue(out.anchored(), "far shaft keeps its chunk loaded");
                    h.assertValueEqual(((ShaftBlockEntity) over.getBlockEntity(portal.south())).output(),
                            Drive.NONE, "shaft reading from the near portal");
                })
                .thenExecute(() -> {
                    over.setChunkForced(portal.getX() >> 4, portal.getZ() >> 4, false);
                    nether.setChunkForced(far.getX() >> 4, far.getZ() >> 4, false);
                })
                .thenSucceed();
    }

    private static void portalShafts(ServerLevel over, ServerLevel nether, BlockPos portal, BlockPos far) {
        BlockState shaft = TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(ShaftBlock.FACING, Direction.SOUTH);
        for (ServerLevel level : List.of(over, nether)) {
            BlockPos p = level == over ? portal : far;
            for (BlockPos b : BlockPos.betweenClosed(p.offset(-1, -1, -2), p.offset(1, 1, 2))) {
                level.setBlockAndUpdate(b, Blocks.OBSIDIAN.defaultBlockState());
            }
            level.setBlockAndUpdate(p, Blocks.NETHER_PORTAL.defaultBlockState());
            level.setBlockAndUpdate(p.south(), shaft);
            level.setBlockAndUpdate(p.north(), shaft);
        }
        over.setBlockAndUpdate(portal.north(2), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.SOUTH));
        over.setBlockAndUpdate(portal.north(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }
}
