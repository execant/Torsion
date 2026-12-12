/*
 * In-world tests of the engines past the DC engine
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.engine.EngineControlUnitBlockEntity;
import dev.execant.torsion.engine.EngineSound;
import dev.execant.torsion.engine.EthanolMinecart;
import dev.execant.torsion.engine.GasTurbineBlockEntity;
import dev.execant.torsion.engine.IntegratedGearboxItem;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

final class EngineTests {
    static final int MAX_TICKS = 400;
    private static final Drive STEAM = new Drive(EngineType.STEAM.torque(), EngineType.STEAM.omega());
    private static final Drive AC = new Drive(EngineType.AC.torque(), EngineType.AC.omega());
    private static final Drive GASOLINE = new Drive(EngineType.GASOLINE.torque(), EngineType.GASOLINE.omega());
    private static final Drive PERFORMANCE =
            new Drive(EngineType.PERFORMANCE.torque(), EngineType.PERFORMANCE.omega());

    /* Built on the quarry, which has room for a run of rail */
    static final Map<String, Consumer<GameTestHelper>> QUARRY = Map.of(
            "ethanol_minecart_outruns_a_plain_cart", EngineTests::cart);

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("steam_engine_runs_over_fire", EngineTests::steamOverFire),
            Map.entry("steam_engine_needs_heat", EngineTests::steamCold),
            Map.entry("steam_engine_bursts_past_its_limit", EngineTests::steamBursts),
            Map.entry("wind_engine_turns_in_open_air", EngineTests::windOpen),
            Map.entry("wind_engine_stops_when_jammed", EngineTests::windJammed),
            Map.entry("gasoline_engine_burns_crystals", EngineTests::gasolineCrystals),
            Map.entry("gasoline_engine_drowns", EngineTests::gasolineDrowns),
            Map.entry("performance_upgrade_keeps_the_engines_fuel", EngineTests::performanceUpgrade),
            Map.entry("dc_engine_runs_unpowered_on_a_redstone_upgrade", EngineTests::dcClock),
            Map.entry("integrated_gearbox_with_lubricant_multiplies_torque", EngineTests::gearedTorque),
            Map.entry("integrated_gearbox_with_liquid_nitrogen_multiplies_speed", EngineTests::gearedSpeed),
            Map.entry("integrated_gearbox_waits_for_the_engine_to_stop", EngineTests::gearedRunning),
            Map.entry("ac_engine_runs_on_its_own_clock_until_powered", EngineTests::acClock),
            Map.entry("performance_engine_needs_additives", EngineTests::performanceAdditives),
            Map.entry("ac_engine_runs_on_alternating_signal", EngineTests::acAlternating),
            Map.entry("ac_engine_turns_as_a_magnetized_core_passes", EngineTests::acInduced),
            Map.entry("hydrokinetic_engine_turns_in_falling_water", EngineTests::hydroWater),
            Map.entry("hydrokinetic_engine_needs_lubricant", EngineTests::hydroDry),
            Map.entry("hydrokinetic_engine_drains_into_a_reservoir", EngineTests::hydroReservoir),
            Map.entry("hydrokinetic_engine_bursts_in_lava", EngineTests::hydroLava),
            Map.entry("microturbine_burns_jet_fuel", EngineTests::microturbine),
            Map.entry("gas_turbine_chokes_on_a_blocked_intake", EngineTests::turbineChoked),
            Map.entry("gas_turbine_grinds_cobblestone_into_gravel", EngineTests::turbineCobblestone),
            Map.entry("gas_turbine_swallows_mobs", EngineTests::turbineMobs),
            Map.entry("gas_turbine_barely_pulls_bedrock_boots", EngineTests::turbineBoots),
            Map.entry("engine_sound_is_muffled_by_wool", EngineTests::muffled),
            Map.entry("gas_turbine_is_repaired_with_parts", EngineTests::turbineRepair),
            Map.entry("gas_turbine_doubles_its_torque_with_an_afterburner", EngineTests::turbineAfterburner),
            Map.entry("engine_control_unit_halves_the_speed", EngineTests::ecuMedium),
            Map.entry("engine_control_unit_shuts_down_on_full_signal", EngineTests::ecuRedstone),
            Map.entry("engine_control_unit_feeds_its_fuel_up", EngineTests::ecuFuel));

    private EngineTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /* An engine at y = 2 over {@code below} on netherrack, which keeps a fire burning, heated to {@code t} */
    private static EngineBlockEntity steam(GameTestHelper h, BlockPos pos, Block below, int water, int t) {
        h.setBlock(pos.below(2), Blocks.NETHERRACK);
        h.setBlock(pos.below(), below);
        h.setBlock(pos, TorsionBlocks.STEAM_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity be = h.getBlockEntity(pos, EngineBlockEntity.class);
        for (int i = 0; i < water; i++) {
            be.use(new ItemStack(Items.WATER_BUCKET), h.makeMockPlayer(GameType.SURVIVAL),
                    InteractionHand.MAIN_HAND);
        }
        be.addTemperature(0);
        be.addTemperature(Math.max(0, t - be.temperature()));
        return be;
    }

    private static void steamOverFire(GameTestHelper h) {
        EngineBlockEntity be = steam(h, at(2, 2).above(), Blocks.FIRE, 4, 104);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.output(), STEAM, "steam engine output");
            h.assertTrue(be.water() < 4000, "water boiled off");
        });
    }

    private static void steamCold(GameTestHelper h) {
        EngineBlockEntity be = steam(h, at(2, 2).above(), Blocks.AIR, 4, 0);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.output(), Drive.NONE, "cold steam engine output");
            h.assertValueEqual(be.water(), 4000, "water");
            h.succeed();
        });
    }

    /* Over lava an engine at 149 degrees gains a degree a second and bursts at 151 */
    private static void steamBursts(GameTestHelper h) {
        BlockPos pos = at(2, 2).above();
        steam(h, pos, Blocks.LAVA, 4, 149);
        h.succeedWhen(() -> h.assertBlockNotPresent(TorsionBlocks.STEAM_ENGINE.get(), pos));
    }

    /*
     * At the east end of the bench, blowing down its length; the floor under the
     * blades comes out, as the bench is only three blocks high
     */
    private static EngineBlockEntity wind(GameTestHelper h, BlockPos pos) {
        for (int z = -1; z <= 1; z++) {
            h.setBlock(pos.west().below().south(z), Blocks.AIR);
        }
        h.setBlock(pos, TorsionBlocks.WIND_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        return h.getBlockEntity(pos, EngineBlockEntity.class);
    }

    /* The bench's west wall cuts the wind, so only check that it turns */
    private static void windOpen(GameTestHelper h) {
        EngineBlockEntity be = wind(h, at(6, 2));
        h.succeedWhen(() -> {
            h.assertTrue(be.output().omega() > 0, "wind engine turns");
            h.assertValueEqual(be.output().torque(), EngineType.WIND.torque(), "wind engine torque");
        });
    }

    private static void windJammed(GameTestHelper h) {
        BlockPos pos = at(6, 2);
        EngineBlockEntity be = wind(h, pos);
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.output().omega() > 0, "wind engine turns before it is jammed");
            h.setBlock(pos.west().above(), Blocks.STONE);
        });
        h.runAfterDelay(42, () -> {
            h.assertValueEqual(be.output(), Drive.NONE, "jammed wind engine output");
            h.succeed();
        });
    }

    static EngineBlockEntity engine(GameTestHelper h, BlockPos pos, Block block) {
        h.setBlock(pos, block.defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
        return h.getBlockEntity(pos, EngineBlockEntity.class);
    }

    static void pour(GameTestHelper h, EngineBlockEntity be, Item bucket) {
        be.use(new ItemStack(bucket), h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
    }

    /** Uses {@code stack} on the block at {@code pos} as {@code player} would, item first. */
    static InteractionResult useFirst(GameTestHelper h, Player player, ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(pos);
        return stack.onItemUseFirst(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
    }

    private static void performanceUpgrade(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.GASOLINE_ENGINE.get());
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        pour(h, be, TorsionFluids.ETHANOL.bucket().get());
        be.items().setItem(0, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 5));
        ItemStack upgrade = new ItemStack(TorsionItems.PERFORMANCE_UPGRADE.get(), 2);
        h.assertTrue(useFirst(h, player, upgrade, at(2, 2)).consumesAction(), "upgrade not taken");
        h.assertValueEqual(upgrade.getCount(), 1, "upgrades left");
        h.assertBlockPresent(TorsionBlocks.PERFORMANCE_ENGINE.get(), at(2, 2));
        EngineBlockEntity after = h.getBlockEntity(at(2, 2), EngineBlockEntity.class);
        h.assertValueEqual(after.fuel(), Tank.BUCKET, "fuel");
        h.assertValueEqual(after.items().getItem(0).getCount(), 5, "crystals");
        h.assertValueEqual(h.getBlockState(at(2, 2)).getValue(EngineBlock.FACING), Direction.EAST, "facing");
        h.assertFalse(useFirst(h, player, upgrade, at(2, 2)).consumesAction(), "upgraded twice");
        h.assertValueEqual(upgrade.getCount(), 1, "upgrades left");
        h.succeed();
    }

    private static void gasolineCrystals(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.GASOLINE_ENGINE.get());
        be.items().setItem(0, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 2));
        h.succeedWhen(() -> {
            h.assertValueEqual(be.output(), GASOLINE, "gasoline engine output");
            h.assertTrue(be.items().isEmpty(), "crystals taken in");
            h.assertTrue(be.fuel() < 2000, "fuel burnt");
        });
    }

    /* A gasoline engine with a bucket of ethanol over a control unit */
    private static EngineControlUnitBlockEntity controlled(GameTestHelper h, EngineBlockEntity[] engine) {
        BlockPos pos = at(2, 2).above();
        h.setBlock(pos.below(), TorsionBlocks.ENGINE_CONTROL_UNIT.get());
        engine[0] = engine(h, pos, TorsionBlocks.GASOLINE_ENGINE.get());
        pour(h, engine[0], TorsionFluids.ETHANOL.bucket().get());
        return h.getBlockEntity(pos.below(), EngineControlUnitBlockEntity.class);
    }

    private static void ecuMedium(GameTestHelper h) {
        EngineBlockEntity[] engine = new EngineBlockEntity[1];
        controlled(h, engine).select(EngineControlUnitBlockEntity.Setting.MEDIUM);
        h.succeedWhen(() -> h.assertValueEqual(engine[0].output(),
                new Drive(EngineType.GASOLINE.torque(), EngineType.GASOLINE.omega() / 2), "throttled output"));
    }

    /* Redstone control reads the signal at once and then holds it for three seconds */
    private static void ecuRedstone(GameTestHelper h) {
        EngineBlockEntity[] engine = new EngineBlockEntity[1];
        EngineControlUnitBlockEntity ecu = controlled(h, engine);
        ecu.toggleRedstone();
        h.runAfterDelay(40, () -> {
            h.assertTrue(engine[0].output().omega() > 0, "engine runs before the signal");
            h.setBlock(at(2, 1), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(43, () -> {
            h.assertValueEqual(ecu.setting(), EngineControlUnitBlockEntity.Setting.SHUTDOWN, "setting");
            h.assertValueEqual(engine[0].output(), Drive.NONE, "shut down output");
            h.succeed();
        });
    }

    private static void ecuFuel(GameTestHelper h) {
        EngineBlockEntity[] engine = new EngineBlockEntity[1];
        EngineControlUnitBlockEntity ecu = controlled(h, engine);
        h.setBlock(at(2, 3), TorsionBlocks.FUEL_LINE.get());
        h.getBlockEntity(at(2, 3), FluidPipeBlockEntity.class).fill(TorsionFluids.ETHANOL.source().get(), 2000);
        h.succeedWhen(() -> {
            h.assertTrue(engine[0].fuel() > 2000, "fuel came up: " + engine[0].fuel());
            h.assertTrue(ecu.amount() < 1500, "fuel left in the unit");
        });
    }

    private static void gasolineDrowns(GameTestHelper h) {
        BlockPos pos = at(2, 2);
        EngineBlockEntity be = engine(h, pos, TorsionBlocks.GASOLINE_ENGINE.get());
        pour(h, be, TorsionFluids.ETHANOL.bucket().get());
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN) {
                h.setBlock(pos.relative(d), Blocks.WATER);
            }
        }
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(be.output(), Drive.NONE, "drowned engine output");
            h.assertValueEqual(be.fuel(), 1000, "fuel");
            h.succeed();
        });
    }

    /* Without additives it runs at the gasoline engine's rating; redstone lifts it to its own */
    private static void performanceAdditives(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.PERFORMANCE_ENGINE.get());
        pour(h, be, TorsionFluids.ETHANOL.bucket().get());
        pour(h, be, Items.WATER_BUCKET);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.output(), GASOLINE, "output without additives");
            h.assertTrue(be.water() < 1000, "water boiled off to cool it");
            be.items().setItem(1, new ItemStack(Items.REDSTONE, 4));
        });
        h.succeedWhen(() -> {
            h.assertValueEqual(be.output(), PERFORMANCE, "output with additives");
            h.assertTrue(be.additives() > 0, "additives taken in");
        });
    }

    private static void dcClock(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.DC_ENGINE.get());
        ItemStack upgrade = new ItemStack(TorsionItems.REDSTONE_UPGRADE.get());
        h.assertTrue(useFirst(h, h.makeMockPlayer(GameType.SURVIVAL), upgrade, at(2, 2)).consumesAction(),
                "redstone upgrade not taken");
        h.succeedWhen(() -> h.assertValueEqual(be.output().omega(), EngineType.DC.omega(), "speed"));
    }

    private static ItemStack integratedGearbox(Item item, Fluid fluid) {
        ItemStack stack = new ItemStack(item);
        FuelHolder.fill(stack, fluid, IntegratedGearboxItem.CAPACITY);
        return stack;
    }

    /* A stopped DC engine takes in a full gearbox, then runs geared once powered */
    private static void geared(GameTestHelper h, ItemStack gearbox, Drive expected) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.DC_ENGINE.get());
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        h.assertTrue(useFirst(h, player, gearbox, at(2, 2)).consumesAction(), "gearbox not taken");
        h.assertTrue(gearbox.isEmpty(), "gearbox not used up");
        h.setBlock(at(2, 1), Blocks.REDSTONE_BLOCK);
        h.succeedWhen(() -> h.assertValueEqual(be.output(), expected, "geared output"));
    }

    private static void gearedTorque(GameTestHelper h) {
        ItemStack dry = new ItemStack(TorsionItems.INTEGRATED_GEARBOX_4.get());
        engine(h, at(4, 2), TorsionBlocks.DC_ENGINE.get());
        h.assertFalse(useFirst(h, h.makeMockPlayer(GameType.SURVIVAL), dry, at(4, 2)).consumesAction(),
                "dry gearbox taken");
        geared(h, integratedGearbox(TorsionItems.INTEGRATED_GEARBOX_4.get(), TorsionFluids.LUBRICANT.source().get()),
                new Drive(4 * EngineType.DC.torque(), EngineType.DC.omega() / 4));
    }

    private static void gearedSpeed(GameTestHelper h) {
        geared(h, integratedGearbox(TorsionItems.INTEGRATED_GEARBOX_4.get(),
                TorsionFluids.LIQUID_NITROGEN.source().get()), new Drive(1, 4 * EngineType.DC.omega()));
    }

    private static void gearedRunning(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.DC_ENGINE.get());
        h.setBlock(at(2, 1), Blocks.REDSTONE_BLOCK);
        ItemStack gearbox = integratedGearbox(TorsionItems.INTEGRATED_GEARBOX_2.get(),
                TorsionFluids.LUBRICANT.source().get());
        h.runAfterDelay(10, () -> {
            h.assertTrue(be.output().omega() > 0, "engine not running");
            h.assertFalse(useFirst(h, h.makeMockPlayer(GameType.SURVIVAL), gearbox, at(2, 2)).consumesAction(),
                    "gearbox taken by a running engine");
            h.succeed();
        });
    }

    /* A redstone upgrade's clock stands in for an alternating signal, and a steady one stops it */
    private static void acClock(GameTestHelper h) {
        BlockPos pos = at(2, 2);
        EngineBlockEntity be = engine(h, pos, TorsionBlocks.AC_ENGINE.get());
        ItemStack core = new ItemStack(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.STEEL).get());
        MagnetizerBlockEntity.magnetize(core, 5);
        be.items().setItem(0, core);
        ItemStack upgrade = new ItemStack(TorsionItems.REDSTONE_UPGRADE.get());
        h.assertTrue(useFirst(h, h.makeMockPlayer(GameType.SURVIVAL), upgrade, pos).consumesAction(),
                "redstone upgrade not taken");
        h.runAfterDelay(50, () -> {
            h.assertValueEqual(be.output(), AC, "output on its own clock");
            h.setBlock(pos.north(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(70, () -> {
            h.assertTrue(be.output().omega() < EngineType.AC.omega(), "coasting on a steady signal");
            h.succeed();
        });
    }

    /* Runs under a fast clock, and coasts once the clock stops */
    private static void acAlternating(GameTestHelper h) {
        BlockPos pos = at(2, 2);
        EngineBlockEntity be = engine(h, pos, TorsionBlocks.AC_ENGINE.get());
        ItemStack core = new ItemStack(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.STEEL).get());
        MagnetizerBlockEntity.magnetize(core, 5);
        be.items().setItem(0, core);
        BlockPos clock = pos.north();
        h.onEachTick(() -> {
            if (h.getTick() < 60) {
                h.setBlock(clock, h.getTick() / 2 % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.AIR);
            }
        });
        h.runAfterDelay(50, () -> h.assertValueEqual(be.output(), AC, "output under a clock"));
        h.runAfterDelay(70, () -> {
            h.assertTrue(be.output().omega() < EngineType.AC.omega(), "coasting on a steady signal");
            h.succeed();
        });
    }

    /* A 1024 uT core carried two blocks east of an empty AC engine, with no signal */
    private static void acInduced(GameTestHelper h) {
        BlockPos pos = at(2, 2);
        EngineBlockEntity be = engine(h, pos, TorsionBlocks.AC_ENGINE.get());
        ItemStack core = new ItemStack(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.STEEL).get());
        MagnetizerBlockEntity.magnetize(core, 1024);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        Vec3 by = Vec3.atLowerCornerOf(h.absolutePos(pos.east(2)));
        p.setPos(by.x + 0.5, by.y, by.z + 0.5);
        core.inventoryTick(h.getLevel(), p, null);
        h.assertFalse(be.running(), "running");
        h.assertTrue(be.output().torque() > 0 && be.output().omega() > 0, "stirred " + be.output());
        h.assertTrue(be.output().omega() < EngineType.AC.omega() / 4, "faster than a stir " + be.output());
        h.succeed();
    }

    /*
     * An engine at (2, 1, 2) facing east, the fluid column south of it two blocks
     * high, as high as the bench allows; the floor under the wheel's sweep is
     * replaced with the same fluid so the wheel turns freely
     */
    private static EngineBlockEntity hydro(GameTestHelper h, Block fluid, boolean lubricated) {
        BlockPos pos = at(2, 2);
        for (int d = -1; d <= 1; d++) {
            h.setBlock(pos.below().north(d), fluid);
        }
        h.setBlock(pos.south(), fluid);
        h.setBlock(pos.south().above(), fluid);
        EngineBlockEntity be = engine(h, pos, TorsionBlocks.HYDROKINETIC_ENGINE.get());
        if (lubricated) {
            pour(h, be, TorsionFluids.LUBRICANT.bucket().get());
        }
        return be;
    }

    /* Two blocks of water: 2 rad/s and 91 N·m by the formula in power.md */
    private static void hydroWater(GameTestHelper h) {
        EngineBlockEntity be = hydro(h, Blocks.WATER, true);
        h.succeedWhen(() -> h.assertValueEqual(be.output(), new Drive(91, 2), "hydrokinetic engine output"));
    }

    private static void hydroDry(GameTestHelper h) {
        EngineBlockEntity be = hydro(h, Blocks.WATER, false);
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(be.output(), Drive.NONE, "unlubricated engine output");
            h.succeed();
        });
    }

    /* A reservoir behind it, in line with its shaft, takes its whole bucket of lubricant */
    private static void hydroReservoir(GameTestHelper h) {
        EngineBlockEntity be = hydro(h, Blocks.WATER, true);
        h.setBlock(at(2, 2).west(), TorsionBlocks.RESERVOIR.get());
        ReservoirBlockEntity r = h.getBlockEntity(at(2, 2).west(), ReservoirBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertValueEqual(r.amount(), 1000, "lubricant in the reservoir");
            h.assertTrue(r.fluid().isSame(TorsionFluids.LUBRICANT.source().get()), "reservoir holds lubricant");
            h.assertValueEqual(be.output(), Drive.NONE, "engine running dry");
        });
    }

    /* Lava is hot enough to burst it, one tick in fifty on average */
    private static void hydroLava(GameTestHelper h) {
        hydro(h, Blocks.LAVA, true);
        h.succeedWhen(() -> h.assertBlockNotPresent(TorsionBlocks.HYDROKINETIC_ENGINE.get(), at(2, 2)));
    }

    /*
     * It takes over a minute and a half to reach 131 072 rad/s, burning four
     * times as fast meanwhile: 10 mB every 12 ticks
     */
    private static void microturbine(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(2, 2), TorsionBlocks.MICROTURBINE.get());
        pour(h, be, TorsionFluids.JET_FUEL.bucket().get());
        h.runAfterDelay(121, () -> {
            h.assertValueEqual(be.output().torque(), EngineType.MICROTURBINE.torque(), "microturbine torque");
            h.assertTrue(be.output().omega() > 100 * EngineType.spinUpStep(EngineType.MICROTURBINE.omega()),
                    "microturbine spinning up");
            h.assertValueEqual(be.fuel(), 900, "jet fuel left");
            h.succeed();
        });
    }

    /* A turbine at (4, 1, 2) facing east, its intake at (3, 1, 2), with a bucket of fuel */
    private static GasTurbineBlockEntity turbine(GameTestHelper h) {
        EngineBlockEntity be = engine(h, at(4, 2), TorsionBlocks.GAS_TURBINE.get());
        pour(h, be, TorsionFluids.JET_FUEL.bucket().get());
        return (GasTurbineBlockEntity) be;
    }

    /* A fence leaves three quarters of the intake open, stone none of it */
    private static void turbineChoked(GameTestHelper h) {
        GasTurbineBlockEntity be = turbine(h);
        h.setBlock(at(3, 2), Blocks.OAK_FENCE);
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.output().omega() > 0, "fenced turbine stopped");
            h.setBlock(at(3, 2), Blocks.STONE);
        });
        h.runAfterDelay(41, () -> {
            h.assertValueEqual(be.output().torque(), EngineType.GAS_TURBINE.torque(), "fenced turbine torque");
        });
        h.succeedWhen(() -> h.assertValueEqual(be.output(), Drive.NONE, "choked turbine output"));
    }

    private static void turbineCobblestone(GameTestHelper h) {
        GasTurbineBlockEntity be = turbine(h);
        h.spawnItem(Items.COBBLESTONE, at(2, 2));
        h.succeedWhen(() -> {
            h.assertValueEqual(be.damage(), 2, "turbine damage");
            h.assertItemEntityPresent(Items.GRAVEL);
            h.assertValueEqual(be.output().torque(), EngineType.GAS_TURBINE.torque() / 4, "damaged turbine torque");
        });
    }

    private static void turbineMobs(GameTestHelper h) {
        GasTurbineBlockEntity be = turbine(h);
        h.spawn(EntityTypes.ZOMBIE, at(2, 2));
        h.succeedWhen(() -> {
            h.assertEntityNotPresent(EntityTypes.ZOMBIE);
            h.assertTrue(be.damage() > 0, "zombie did no damage");
        });
    }

    private static void turbineBoots(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        h.assertValueEqual(GasTurbineBlockEntity.suction(p), 1.0, "bare feet");
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(TorsionItems.BEDROCK_BOOTS.get()));
        h.assertValueEqual(GasTurbineBlockEntity.suction(p), 0.1, "bedrock boots");
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(TorsionItems.BEDROCK_SPRING_BOOTS.get()));
        h.assertValueEqual(GasTurbineBlockEntity.suction(p), 0.1, "bedrock spring boots");
        h.assertValueEqual(GasTurbineBlockEntity.suction(h.makeMockPlayer(GameType.CREATIVE)), 0.0, "creative");
        h.succeed();
    }

    /* Wool above and below, or above and on both sides off the shaft, muffles an engine */
    private static void muffled(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(at(2, 2));
        h.setBlock(at(2, 2).above(), Blocks.WOOL.white());
        h.assertFalse(EngineSound.muffled(level, pos, Direction.EAST), "wool above only");
        h.setBlock(at(2, 2).north(), Blocks.WOOL.red());
        h.setBlock(at(2, 2).south(), Blocks.WOOL.red());
        h.assertTrue(EngineSound.muffled(level, pos, Direction.EAST), "wool above and off the shaft");
        h.assertFalse(EngineSound.muffled(level, pos, Direction.NORTH), "wool along the shaft");
        h.setBlock(at(2, 2).below(), TorsionBlocks.ENGINE_CONTROL_UNIT.get());
        h.assertTrue(EngineSound.muffled(level, pos, Direction.NORTH), "control unit below");
        h.succeed();
    }

    private static void turbineRepair(GameTestHelper h) {
        GasTurbineBlockEntity be = turbine(h);
        ItemStack damaged = new ItemStack(TorsionItems.GAS_TURBINE.get());
        damaged.set(TorsionComponents.TURBINE_DAMAGE, 3);
        be.applyComponentsFromItemStack(damaged);
        h.assertValueEqual(be.damage(), 3, "damage from the item");
        be.use(new ItemStack(TorsionItems.COMPRESSOR.get()), h.makeMockPlayer(GameType.SURVIVAL),
                InteractionHand.MAIN_HAND);
        h.assertValueEqual(be.damage(), 2, "damage after a compressor");
        be.use(new ItemStack(TorsionItems.TURBINE.get()), h.makeMockPlayer(GameType.SURVIVAL),
                InteractionHand.MAIN_HAND);
        h.assertValueEqual(be.damage(), 0, "damage after a turbine");
        h.succeed();
    }

    private static void turbineAfterburner(GameTestHelper h) {
        GasTurbineBlockEntity be = turbine(h);
        spunUp(h, be);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack upgrade = new ItemStack(TorsionItems.AFTERBURNER_UPGRADE.get(), 2);
        h.assertTrue(useFirst(h, player, upgrade, at(4, 2)).consumesAction(), "afterburner not taken");
        h.assertFalse(useFirst(h, player, upgrade, at(4, 2)).consumesAction(), "second afterburner taken");
        h.assertValueEqual(upgrade.getCount(), 1, "upgrades left");
        h.assertTrue(be.collectComponents().has(TorsionComponents.AFTERBURNER.get()), "item loses the afterburner");
        h.assertFalse(be.afterburning(), "burning before it is switched on");
        be.switchBurner();
        h.succeedWhen(() -> {
            h.assertTrue(be.afterburning(), "afterburner off");
            h.assertValueEqual(be.output().torque(), 2 * EngineType.GAS_TURBINE.torque(), "torque");
        });
    }

    /* Loads {@code be} as if saved running at full speed, skipping the minute and a half of spin-up */
    static void spunUp(GameTestHelper h, EngineBlockEntity be) {
        CompoundTag tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
        EngineType type = ((EngineBlock) be.getBlockState().getBlock()).type();
        tag.putIntArray("output", new int[] {type.torque(), type.omega()});
        be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(), tag));
    }

    /*
     * Rail along z 4 from x 0 to 11. A crystal and a use from the west send the cart east, gaining until it
     * covers more than a plain cart's top speed of 0.4 blocks in a tick.
     */
    private static void cart(GameTestHelper h) {
        for (int x = 0; x < 12; x++) {
            h.setBlock(new BlockPos(x, 0, 4), Blocks.STONE);
            h.setBlock(new BlockPos(x, 1, 4), Blocks.RAIL);
        }
        EthanolMinecart cart = h.spawn(TorsionEntities.ETHANOL_MINECART.get(), new Vec3(1.5, 1, 4.5));
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_driver"));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 2));
        Vec3 at = h.absoluteVec(new Vec3(0.5, 1, 4.5));
        p.snapTo(at.x, at.y, at.z, -90, 0);
        cart.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
        h.assertValueEqual(p.getMainHandItem().getCount(), 1, "crystals left");
        h.assertValueEqual(cart.fuel(), EthanolMinecart.TICKS_PER_CRYSTAL, "fuel");
        h.succeedWhen(() -> {
            double step = cart.getX() - cart.xo;
            h.assertTrue(step > 0.45, "cart ran " + step + " blocks in a tick");
            cart.discard();
        });
    }
}
