/*
 * In-world tests of the processing machines
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.machine.CoolingFinBlock;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.processing.AutoCrafterBlock;
import dev.execant.torsion.processing.AutoCrafterBlockEntity;
import dev.execant.torsion.processing.CompactorBlock;
import dev.execant.torsion.processing.CompactorBlockEntity;
import dev.execant.torsion.processing.BigFurnaceBlockEntity;
import dev.execant.torsion.processing.CrystallizerBlock;
import dev.execant.torsion.processing.CrystallizerBlockEntity;
import dev.execant.torsion.processing.DropProcessorBlock;
import dev.execant.torsion.processing.DropProcessorBlockEntity;
import dev.execant.torsion.processing.ExtractorOre;
import dev.execant.torsion.processing.FermenterBlock;
import dev.execant.torsion.processing.GrindstoneBlock;
import dev.execant.torsion.processing.GrindstoneBlockEntity;
import dev.execant.torsion.processing.FermenterBlockEntity;
import dev.execant.torsion.processing.FractionatorBlockEntity;
import dev.execant.torsion.processing.FrictionHeaterBlock;
import dev.execant.torsion.processing.FrictionHeaterBlockEntity;
import dev.execant.torsion.processing.GrinderBlock;
import dev.execant.torsion.processing.GrinderBlockEntity;
import dev.execant.torsion.processing.HeaterBlockEntity;
import dev.execant.torsion.processing.MagnetizerBlock;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.processing.ObsidianMakerBlockEntity;
import dev.execant.torsion.processing.RockMelterBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.transmission.GearboxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

final class ProcessingTests {
    static final int MAX_TICKS = 400;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("magnetizer_charges_a_core", ProcessingTests::magnetizerCharges),
            Map.entry("magnetizer_needs_an_alternating_signal", ProcessingTests::magnetizerSteady),
            Map.entry("magnetizer_holds_a_tier_2_upgrade_to_its_speed", ProcessingTests::magnetizerUpgrade),
            Map.entry("grinder_grinds_cobblestone_into_gravel", ProcessingTests::grinderGrinds),
            Map.entry("grinder_grinds_an_ore_into_three_flakes", ProcessingTests::grinderOre),
            Map.entry("grinder_needs_power", ProcessingTests::grinderWeak),
            Map.entry("grinder_hurts_what_stands_on_it", ProcessingTests::grinderHurts),
            Map.entry("grinder_takes_only_what_it_grinds_from_hoppers", ProcessingTests::grinderHopper),
            Map.entry("fractionator_makes_jet_fuel", ProcessingTests::fractionatorFuel),
            Map.entry("fractionator_needs_a_solvent", ProcessingTests::fractionatorDry),
            Map.entry("fractionator_holds_one_stack_of_each_ingredient", ProcessingTests::fractionatorSlots),
            Map.entry("fermenter_grows_yeast", ProcessingTests::fermenterYeast),
            Map.entry("fermenter_makes_sludge_from_leaves", ProcessingTests::fermenterSludge),
            Map.entry("fermenter_kills_yeast_when_too_hot", ProcessingTests::fermenterHot),
            Map.entry("fermenter_hoppers_follow_redstone", ProcessingTests::fermenterHopper),
            Map.entry("grinder_presses_canola_into_lubricant", ProcessingTests::grinderCanola),
            Map.entry("grinder_presses_more_lubricant_with_fortune", ProcessingTests::grinderFortune),
            Map.entry("cooling_fin_cools_a_fermenter", ProcessingTests::coolingFin),
            Map.entry("compactor_presses_blaze_powder_into_glowstone", ProcessingTests::compactorGlowstone),
            Map.entry("compactor_needs_heat", ProcessingTests::compactorCold),
            Map.entry("friction_heater_heats_a_compactor", ProcessingTests::frictionCompactor),
            Map.entry("friction_heater_smelts_in_a_furnace", ProcessingTests::frictionFurnace),
            Map.entry("obsidian_maker_quenches_lava_into_obsidian", ProcessingTests::obsidianWarm),
            Map.entry("obsidian_maker_makes_cobblestone_cold", ProcessingTests::obsidianCold),
            Map.entry("rock_melter_melts_netherrack_into_lava", ProcessingTests::meltNetherrack),
            Map.entry("rock_melter_needs_its_heat", ProcessingTests::meltCold),
            Map.entry("heater_burns_coal_and_heats_a_compactor", ProcessingTests::heaterCompactor),
            Map.entry("crystallizer_sets_lava_into_stone", ProcessingTests::crystallizeLava),
            Map.entry("crystallizer_freezes_water_when_chilled", ProcessingTests::crystallizeWater),
            Map.entry("honing_wheel_hones_a_worn_pickaxe", ProcessingTests::hone),
            Map.entry("honing_wheel_stops_at_a_tools_floor", ProcessingTests::honeFloor),
            Map.entry("lava_furnace_smelts_a_load_at_once", ProcessingTests::lavaFurnace),
            Map.entry("lava_furnace_needs_its_heat", ProcessingTests::lavaFurnaceCold),
            Map.entry("drop_processor_breaks_stone_into_cobblestone", ProcessingTests::dropsStone),
            Map.entry("drop_processor_holds_back_what_does_not_fit", ProcessingTests::dropsOverflow),
            Map.entry("drop_processor_takes_fortune_and_efficiency", ProcessingTests::dropsEnchanted),
            Map.entry("auto_crafter_makes_what_it_lacks_from_other_patterns", ProcessingTests::crafterChains),
            Map.entry("auto_crafter_keeps_what_ingredients_leave", ProcessingTests::crafterLeftovers),
            Map.entry("auto_crafter_crafts_without_stopping", ProcessingTests::crafterContinuous));

    private ProcessingTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /*
     * A performance engine overdriven to 2048 rad/s into a magnetizer at (3, 2)
     * holding a tungsten core, which takes a charge every operation
     */
    private static MagnetizerBlockEntity magnetizer(GameTestHelper h) {
        h.setBlock(at(1, 2), TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(at(1, 2), EngineBlockEntity.class);
        for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                new ItemStack(Items.WATER_BUCKET)}) {
            engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 4));
        TransmissionTests.gearbox(h, at(2, 2), 2, Direction.EAST);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        BlockPos box = h.absolutePos(at(2, 2));
        block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        h.setBlock(at(3, 2), TorsionBlocks.MAGNETIZER.get().defaultBlockState()
                .setValue(MagnetizerBlock.FACING, Direction.WEST));
        MagnetizerBlockEntity be = h.getBlockEntity(at(3, 2), MagnetizerBlockEntity.class);
        Item core = TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.TUNGSTEN).get();
        be.slot().setItem(0, new ItemStack(core));
        return be;
    }

    /* A performance engine at (1, 2) driving east at 1024 rad/s */
    private static void engine(GameTestHelper h) {
        engine(h, at(1, 2));
    }

    static void engine(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(pos, EngineBlockEntity.class);
        for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                new ItemStack(Items.WATER_BUCKET)}) {
            engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 4));
    }

    /* The engine turning a grinder at (2, 2): 240 ticks an operation */
    private static GrinderBlockEntity grinder(GameTestHelper h, ItemStack input) {
        engine(h);
        return idleGrinder(h, input);
    }

    /* The engine turning a fermenter at (2, 2) at {@code t} °C, with a bucket of water */
    private static FermenterBlockEntity fermenter(GameTestHelper h, int t, ItemStack culture, ItemStack feed) {
        engine(h);
        h.setBlock(at(2, 2), TorsionBlocks.FERMENTER.get().defaultBlockState()
                .setValue(FermenterBlock.FACING, Direction.WEST));
        FermenterBlockEntity be = h.getBlockEntity(at(2, 2), FermenterBlockEntity.class);
        be.use(new ItemStack(Items.WATER_BUCKET), h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        be.setTemperature(t);
        be.setItem(FermenterBlockEntity.CULTURE, culture);
        be.setItem(FermenterBlockEntity.FEED, feed);
        return be;
    }

    private static void fermenterYeast(GameTestHelper h) {
        FermenterBlockEntity be = fermenter(h, 25, new ItemStack(Items.SUGAR, 4), new ItemStack(Items.DIRT, 4));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(FermenterBlockEntity.OUTPUT).is(TorsionItems.YEAST.get()), "yeast made");
            h.assertValueEqual(be.getItem(FermenterBlockEntity.CULTURE).getCount(), 3, "sugar left");
            h.assertValueEqual(be.water(), 950, "water left");
        });
    }

    private static void fermenterSludge(GameTestHelper h) {
        FermenterBlockEntity be = fermenter(h, 35, new ItemStack(TorsionItems.YEAST.get(), 4),
                new ItemStack(Items.OAK_LEAVES, 4));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(FermenterBlockEntity.OUTPUT).is(TorsionItems.SLUDGE.get()), "sludge made");
            h.assertValueEqual(be.getItem(FermenterBlockEntity.OUTPUT).getCount(), 2, "sludge from a leaf block");
        });
    }

    /* Lava beside it keeps it at its hottest, where the yeast dies */
    private static void fermenterHot(GameTestHelper h) {
        FermenterBlockEntity be = fermenter(h, FermenterBlockEntity.MAX_TEMPERATURE,
                new ItemStack(TorsionItems.YEAST.get(), 8), new ItemStack(Items.OAK_LEAVES, 4));
        h.setBlock(at(2, 3), Blocks.LAVA);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(FermenterBlockEntity.CULTURE).getCount() < 6, "yeast killed");
            h.assertTrue(be.getItem(FermenterBlockEntity.OUTPUT).isEmpty(), "sludge made");
        });
    }

    private static void fermenterHopper(GameTestHelper h) {
        h.setBlock(at(2, 2), TorsionBlocks.FERMENTER.get());
        FermenterBlockEntity be = h.getBlockEntity(at(2, 2), FermenterBlockEntity.class);
        ItemStack sugar = new ItemStack(Items.SUGAR);
        ItemStack yeast = new ItemStack(TorsionItems.YEAST.get());
        ItemStack leaves = new ItemStack(Items.OAK_LEAVES);
        h.assertTrue(be.canPlaceItem(FermenterBlockEntity.CULTURE, sugar), "sugar unpowered");
        h.assertTrue(be.canPlaceItem(FermenterBlockEntity.FEED, new ItemStack(Items.DIRT)), "dirt unpowered");
        h.assertFalse(be.canPlaceItem(FermenterBlockEntity.CULTURE, yeast), "yeast unpowered");
        h.assertFalse(be.canPlaceItem(FermenterBlockEntity.FEED, leaves), "leaves unpowered");
        h.setBlock(at(2, 3), Blocks.REDSTONE_BLOCK);
        h.assertTrue(be.canPlaceItem(FermenterBlockEntity.CULTURE, yeast), "yeast powered");
        h.assertTrue(be.canPlaceItem(FermenterBlockEntity.FEED, leaves), "leaves powered");
        h.assertFalse(be.canPlaceItem(FermenterBlockEntity.CULTURE, sugar), "sugar powered");
        h.assertFalse(be.canPlaceItem(FermenterBlockEntity.OUTPUT, leaves), "into the output");
        h.succeed();
    }

    private static GrinderBlockEntity idleGrinder(GameTestHelper h, ItemStack input) {
        h.setBlock(at(2, 2), TorsionBlocks.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.WEST));
        GrinderBlockEntity be = h.getBlockEntity(at(2, 2), GrinderBlockEntity.class);
        be.setItem(GrinderBlockEntity.INPUT, input);
        return be;
    }

    private static void grinderGrinds(GameTestHelper h) {
        GrinderBlockEntity be = grinder(h, new ItemStack(Items.COBBLESTONE, 2));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(GrinderBlockEntity.OUTPUT).is(Items.GRAVEL), "gravel out");
            h.assertValueEqual(be.getItem(GrinderBlockEntity.INPUT).getCount(), 1, "cobblestone left");
        });
    }

    private static void grinderOre(GameTestHelper h) {
        GrinderBlockEntity be = grinder(h, new ItemStack(Items.DEEPSLATE_IRON_ORE));
        h.succeedWhen(() -> {
            ItemStack out = be.getItem(GrinderBlockEntity.OUTPUT);
            h.assertTrue(out.is(TorsionItems.extract(ExtractorOre.IRON, ExtractorOre.Stage.FLAKES)), "flakes out");
            h.assertValueEqual(out.getCount(), 3, "flakes");
        });
    }

    /* The engine geared down sixteen times to 4096 N.m at 64 rad/s into a compactor at (3, 2) */
    private static CompactorBlockEntity compactor(GameTestHelper h, int heat) {
        engine(h);
        TransmissionTests.gearbox(h, at(2, 2), 16, Direction.EAST);
        h.setBlock(at(3, 2), TorsionBlocks.COMPACTOR.get().defaultBlockState()
                .setValue(CompactorBlock.FACING, Direction.WEST));
        CompactorBlockEntity be = h.getBlockEntity(at(3, 2), CompactorBlockEntity.class);
        for (int i = 0; i < CompactorBlockEntity.INPUTS; i++) {
            be.setItem(i, new ItemStack(Items.BLAZE_POWDER, 2));
        }
        be.addTemperature(heat);
        return be;
    }

    /* Blaze powder wants 2000 kPa, two seconds of this torque, and 600 degrees */
    private static void compactorGlowstone(GameTestHelper h) {
        CompactorBlockEntity be = compactor(h, 700);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(CompactorBlockEntity.OUTPUT).is(Items.GLOWSTONE), "glowstone made");
            h.assertTrue(be.pressure() > 2000, "pressure " + be.pressure());
        });
    }

    private static void compactorCold(GameTestHelper h) {
        CompactorBlockEntity be = compactor(h, 0);
        h.runAfterDelay(300, () -> {
            h.assertTrue(be.getItem(CompactorBlockEntity.OUTPUT).isEmpty(), "glowstone made cold");
            h.succeed();
        });
    }

    /* The engine at (1, 2) driving a friction heater at (2, 2) that faces what is at (3, 2) */
    private static FrictionHeaterBlockEntity heater(GameTestHelper h) {
        engine(h);
        h.setBlock(at(2, 2), TorsionBlocks.FRICTION_HEATER.get().defaultBlockState()
                .setValue(FrictionHeaterBlock.FACING, Direction.EAST));
        return h.getBlockEntity(at(2, 2), FrictionHeaterBlockEntity.class);
    }

    /* 240 degrees a second, settling near 1230: the compactor follows it up to its own limit */
    private static void frictionCompactor(GameTestHelper h) {
        FrictionHeaterBlockEntity be = heater(h);
        h.setBlock(at(3, 2), TorsionBlocks.COMPACTOR.get());
        CompactorBlockEntity press = h.getBlockEntity(at(3, 2), CompactorBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertTrue(be.temperature() > 600, "heater " + be.temperature());
            h.assertTrue(press.temperature() > 600, "compactor " + press.temperature());
        });
    }

    private static void frictionFurnace(GameTestHelper h) {
        heater(h);
        h.setBlock(at(3, 2), Blocks.FURNACE);
        FurnaceBlockEntity furnace = h.getBlockEntity(at(3, 2), FurnaceBlockEntity.class);
        furnace.setItem(0, new ItemStack(Items.RAW_IRON, 4));
        h.succeedWhen(() -> {
            h.assertTrue(furnace.getItem(2).is(Items.IRON_INGOT), "iron smelted");
            h.assertBlockProperty(at(3, 2), AbstractFurnaceBlock.LIT, true);
            h.assertTrue(furnace.dataAccess.get(2) > 0 || furnace.getItem(0).isEmpty(), "no progress shown");
            h.assertEntityPresent(EntityTypes.EXPERIENCE_ORB);
        });
    }

    /*
     * The engine geared up twice to 2048 rad/s and turned up into an obsidian
     * maker at (3, 2, 2) at {@code t} degrees, lava and water piped in at its sides
     */
    private static ObsidianMakerBlockEntity obsidianMaker(GameTestHelper h, int t) {
        engine(h);
        TransmissionTests.gearbox(h, at(2, 2), 2, Direction.EAST);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        BlockPos box = h.absolutePos(at(2, 2));
        block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        TransmissionTests.bevel(h, at(3, 2), Direction.WEST, Direction.UP);
        BlockPos pos = at(3, 2).above();
        h.setBlock(pos, TorsionBlocks.OBSIDIAN_MAKER.get());
        ObsidianMakerBlockEntity be = h.getBlockEntity(pos, ObsidianMakerBlockEntity.class);
        be.addTemperature(t);
        h.setBlock(pos.north(), TorsionBlocks.PIPE.get());
        h.getBlockEntity(pos.north(), FluidPipeBlockEntity.class).fill(Fluids.LAVA, 4000);
        h.setBlock(pos.south(), TorsionBlocks.PIPE.get());
        h.getBlockEntity(pos.south(), FluidPipeBlockEntity.class).fill(Fluids.WATER, 8000);
        return be;
    }

    private static boolean holds(ObsidianMakerBlockEntity be, Item item) {
        for (int i = 0; i < ObsidianMakerBlockEntity.SLOTS; i++) {
            if (be.getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    private static void obsidianWarm(GameTestHelper h) {
        ObsidianMakerBlockEntity be = obsidianMaker(h, 620);
        h.succeedWhen(() -> h.assertTrue(holds(be, Items.OBSIDIAN), "obsidian made"));
    }

    private static void obsidianCold(GameTestHelper h) {
        ObsidianMakerBlockEntity be = obsidianMaker(h, 0);
        h.succeedWhen(() -> {
            h.assertTrue(holds(be, Items.COBBLESTONE), "cobblestone made");
            h.assertFalse(holds(be, Items.OBSIDIAN), "obsidian made cold");
        });
    }

    /* The engine turned up into a rock melter at (2, 2, 2) at {@code t} degrees */
    private static RockMelterBlockEntity melter(GameTestHelper h, int t) {
        engine(h);
        TransmissionTests.bevel(h, at(2, 2), Direction.WEST, Direction.UP);
        BlockPos pos = at(2, 2).above();
        h.setBlock(pos, TorsionBlocks.ROCK_MELTER.get());
        RockMelterBlockEntity be = h.getBlockEntity(pos, RockMelterBlockEntity.class);
        be.addTemperature(t);
        be.setItem(0, new ItemStack(Items.NETHERRACK, 4));
        return be;
    }

    /* Netherrack melts at 600 degrees, 9.6 MW-ticks an item: under 40 ticks at 262 kW */
    private static void meltNetherrack(GameTestHelper h) {
        RockMelterBlockEntity be = melter(h, 700);
        h.succeedWhen(() -> {
            h.assertTrue(be.amount() >= 4000, "lava " + be.amount());
            h.assertTrue(be.fluid().isSame(Fluids.LAVA), "lava made");
        });
    }

    private static void meltCold(GameTestHelper h) {
        RockMelterBlockEntity be = melter(h, 0);
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(be.amount(), 0, "lava made cold");
            h.succeed();
        });
    }

    /* Coal is worth 64 degrees, 96 burnt; one goes every 100 ticks at 1024 rad/s while short of 400 */
    private static void heaterCompactor(GameTestHelper h) {
        engine(h);
        TransmissionTests.bevel(h, at(2, 2), Direction.WEST, Direction.UP);
        BlockPos pos = at(2, 2).above();
        h.setBlock(pos, TorsionBlocks.HEATER.get());
        HeaterBlockEntity be = h.getBlockEntity(pos, HeaterBlockEntity.class);
        be.setItem(0, new ItemStack(Items.COAL, 16));
        h.setBlock(pos.above(), TorsionBlocks.COMPACTOR.get());
        CompactorBlockEntity press = h.getBlockEntity(pos.above(), CompactorBlockEntity.class);
        be.setTarget(400);
        h.succeedWhen(() -> {
            h.assertTrue(be.temperature() > 150, "heater " + be.temperature());
            h.assertTrue(be.getItem(0).getCount() < 16, "coal burnt");
            h.assertTrue(press.temperature() > 60, "compactor " + press.temperature());
        });
    }

    /* The engine at 1024 rad/s into a crystallizer at (2, 2), fed {@code fluid} from the north */
    private static CrystallizerBlockEntity crystallizer(GameTestHelper h, Fluid fluid) {
        engine(h);
        h.setBlock(at(2, 2), TorsionBlocks.CRYSTALLIZER.get().defaultBlockState()
                .setValue(CrystallizerBlock.FACING, Direction.WEST));
        h.setBlock(at(2, 1), TorsionBlocks.PIPE.get());
        h.getBlockEntity(at(2, 1), FluidPipeBlockEntity.class).fill(fluid, 4000);
        return h.getBlockEntity(at(2, 2), CrystallizerBlockEntity.class);
    }

    /* Lava freezes at 897 degrees, far above the air */
    private static void crystallizeLava(GameTestHelper h) {
        CrystallizerBlockEntity be = crystallizer(h, Fluids.LAVA);
        h.succeedWhen(() -> h.assertTrue(be.getItem(CrystallizerBlockEntity.OUTPUT).is(Items.STONE), "stone"));
    }

    /* Water freezes at -3: ice beside it and dry ice in it take it there */
    private static void crystallizeWater(GameTestHelper h) {
        CrystallizerBlockEntity be = crystallizer(h, Fluids.WATER);
        h.setBlock(at(2, 3), Blocks.PACKED_ICE);
        be.setItem(CrystallizerBlockEntity.COOLANT, new ItemStack(TorsionItems.DRY_ICE.get(), 16));
        h.succeedWhen(() -> {
            h.assertTrue(be.temperature() <= -3, "temperature " + be.temperature());
            h.assertTrue(be.getItem(CrystallizerBlockEntity.OUTPUT).is(Items.ICE), "ice");
        });
    }

    /* The engine into a honing wheel at (2, 2) with a full tank and {@code tool} on it */
    private static GrindstoneBlockEntity wheel(GameTestHelper h, ItemStack tool) {
        engine(h);
        h.setBlock(at(2, 2), TorsionBlocks.GRINDSTONE.get().defaultBlockState()
                .setValue(GrindstoneBlock.FACING, Direction.WEST));
        h.setBlock(at(2, 1), TorsionBlocks.PIPE.get());
        h.getBlockEntity(at(2, 1), FluidPipeBlockEntity.class).fill(Fluids.WATER, 1000);
        GrindstoneBlockEntity be = h.getBlockEntity(at(2, 2), GrindstoneBlockEntity.class);
        be.setItem(0, tool);
        return be;
    }

    /* A point every 20 ticks at 1024 rad/s, 100 mB each; two points honed raise the floor to 1 */
    private static void hone(GameTestHelper h) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(3);
        GrindstoneBlockEntity be = wheel(h, pick);
        h.succeedWhen(() -> {
            ItemStack held = be.getItem(0);
            h.assertTrue(held.getDamageValue() == 1, "damage " + held.getDamageValue());
            h.assertTrue(GrindstoneBlockEntity.honesLeft(held) == 2 * held.getMaxDamage() - 2, "hones left");
            h.assertTrue(be.water() <= 800, "water " + be.water());
        });
    }

    /* Ten points of honing left only take it down to 245 */
    private static void honeFloor(GameTestHelper h) {
        ItemStack pick = new ItemStack(Items.IRON_PICKAXE);
        pick.setDamageValue(247);
        pick.set(TorsionComponents.HONES_LEFT.get(), 10);
        GrindstoneBlockEntity be = wheel(h, pick);
        h.runAfterDelay(200, () -> {
            ItemStack held = be.getItem(0);
            h.assertTrue(held.getDamageValue() == 245, "damage " + held.getDamageValue());
            h.assertTrue(be.water() > 0, "water");
            h.succeed();
        });
    }

    /* The engine turned up into a lava furnace at (2, 1, 2), {@code degrees} hot with lava piped in */
    private static BigFurnaceBlockEntity lavaFurnace(GameTestHelper h, int degrees) {
        engine(h);
        TransmissionTests.bevel(h, at(2, 2), Direction.WEST, Direction.UP);
        BlockPos pos = at(2, 2).above();
        h.setBlock(pos, TorsionBlocks.BIG_FURNACE.get());
        BigFurnaceBlockEntity be = h.getBlockEntity(pos, BigFurnaceBlockEntity.class);
        be.addTemperature(degrees);
        be.setItem(0, new ItemStack(Items.RAW_IRON, 3));
        be.setItem(5, new ItemStack(Items.SAND, 2));
        h.setBlock(pos.north(), TorsionBlocks.PIPE.get());
        h.getBlockEntity(pos.north(), FluidPipeBlockEntity.class).fill(Fluids.LAVA, 1000);
        return be;
    }

    /* 200 ticks a load below 600 degrees, every slot at once */
    private static void lavaFurnace(GameTestHelper h) {
        BigFurnaceBlockEntity be = lavaFurnace(h, 450);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(BigFurnaceBlockEntity.INPUTS).is(Items.IRON_INGOT), "iron");
            h.assertTrue(be.getItem(BigFurnaceBlockEntity.INPUTS + 5).is(Items.GLASS), "glass");
            h.assertTrue(be.lava() > 0, "lava");
        });
    }

    private static void lavaFurnaceCold(GameTestHelper h) {
        BigFurnaceBlockEntity be = lavaFurnace(h, 300);
        h.runAfterDelay(MAX_TICKS - 50, () -> {
            h.assertTrue(be.getItem(BigFurnaceBlockEntity.INPUTS).isEmpty(), "smelted at " + be.temperature());
            h.succeed();
        });
    }

    private static DropProcessorBlockEntity dropProcessor(GameTestHelper h, ItemStack in) {
        engine(h);
        h.setBlock(at(2, 2), TorsionBlocks.DROP_PROCESSOR.get().defaultBlockState()
                .setValue(DropProcessorBlock.FACING, Direction.WEST));
        DropProcessorBlockEntity be = h.getBlockEntity(at(2, 2), DropProcessorBlockEntity.class);
        be.setItem(DropProcessorBlockEntity.INPUT, in);
        return be;
    }

    /* 300 - 20 * 10 = 100 ticks a block at 1024 rad/s */
    private static void dropsStone(GameTestHelper h) {
        DropProcessorBlockEntity be = dropProcessor(h, new ItemStack(Items.STONE, 2));
        h.succeedWhen(() -> h.assertTrue(be.getItem(DropProcessorBlockEntity.OUTPUT).is(Items.COBBLESTONE)
                && be.getItem(DropProcessorBlockEntity.OUTPUT).getCount() == 2, "cobblestone"));
    }

    /*
     * Efficiency X cuts its 100 ticks a block to 7, so 16 ores take 112 ticks. Fortune III gives each ore a
     * single diamond two times in five: all 16 doing so is 1 in 2 million
     */
    private static void dropsEnchanted(GameTestHelper h) {
        DropProcessorBlockEntity be = dropProcessor(h, new ItemStack(Items.DIAMOND_ORE, 16));
        DefenceTests.enchant(h, at(2, 2), Enchantments.FORTUNE, 3);
        DefenceTests.enchant(h, at(2, 2), Enchantments.EFFICIENCY, 10);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(DropProcessorBlockEntity.INPUT).isEmpty(), "ore left");
            ItemStack out = be.getItem(DropProcessorBlockEntity.OUTPUT);
            h.assertTrue(out.is(Items.DIAMOND) && out.getCount() > 16, "diamonds " + out);
        });
    }

    /* A full output of something else leaves the glowstone dust waiting */
    private static void dropsOverflow(GameTestHelper h) {
        DropProcessorBlockEntity be = dropProcessor(h, new ItemStack(Items.GLOWSTONE, 2));
        be.setItem(DropProcessorBlockEntity.OUTPUT, new ItemStack(Items.DIRT, 10));
        h.runAfterDelay(MAX_TICKS - 50, () -> {
            h.assertTrue(be.getItem(DropProcessorBlockEntity.INPUT).getCount() == 1, "glowstone");
            h.assertTrue(be.getItem(DropProcessorBlockEntity.OUTPUT).is(Items.DIRT), "dirt");
            h.succeed();
        });
    }

    /* Two idle fermenters cooling from 60 degrees, one with a fin on top */
    private static void coolingFin(GameTestHelper h) {
        FermenterBlockEntity[] vats = new FermenterBlockEntity[2];
        for (int i = 0; i < 2; i++) {
            h.setBlock(at(1 + 2 * i, 2), TorsionBlocks.FERMENTER.get());
            vats[i] = h.getBlockEntity(at(1 + 2 * i, 2), FermenterBlockEntity.class);
            vats[i].setTemperature(FermenterBlockEntity.MAX_TEMPERATURE);
        }
        h.setBlock(at(1, 2).above(), TorsionBlocks.COOLING_FIN.get().defaultBlockState()
                .setValue(CoolingFinBlock.FACING, Direction.DOWN));
        h.runAfterDelay(120, () -> {
            h.assertTrue(vats[0].temperature() < vats[1].temperature(),
                    "finned " + vats[0].temperature() + " vs bare " + vats[1].temperature());
            h.succeed();
        });
    }

    /* The lubricant goes out to a hose at the side */
    private static void grinderCanola(GameTestHelper h) {
        GrinderBlockEntity be = grinder(h, new ItemStack(TorsionItems.CANOLA_SEEDS.get(), 4));
        h.setBlock(at(2, 3), TorsionBlocks.HOSE.get());
        FluidPipeBlockEntity hose = h.getBlockEntity(at(2, 3), FluidPipeBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(GrinderBlockEntity.OUTPUT).is(TorsionItems.CANOLA_HUSKS.get()), "husks out");
            h.assertTrue(be.lubricant() + hose.amount() >= 64, "lubricant pressed");
            h.assertTrue(hose.amount() > 0, "lubricant in the hose");
        });
    }

    /* Fortune XX presses a seed into three to five times its 64 to 160 mB, so past 160 */
    private static void grinderFortune(GameTestHelper h) {
        GrinderBlockEntity be = grinder(h, new ItemStack(TorsionItems.CANOLA_SEEDS.get()));
        DefenceTests.enchant(h, at(2, 2), Enchantments.FORTUNE, 20);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(GrinderBlockEntity.INPUT).isEmpty(), "seed left");
            h.assertTrue(be.lubricant() > 160, "lubricant " + be.lubricant());
        });
    }

    /* A DC engine's 1024 W is a quarter of what the grinder needs */
    private static void grinderWeak(GameTestHelper h) {
        h.setBlock(at(1, 2), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(at(0, 2), Blocks.REDSTONE_BLOCK);
        GrinderBlockEntity be = idleGrinder(h, new ItemStack(Items.COBBLESTONE));
        h.runAfterDelay(100, () -> {
            h.assertTrue(be.input().omega() > 0, "grinder turns");
            h.assertFalse(be.running(), "grinder runs");
            h.assertValueEqual(be.getItem(GrinderBlockEntity.INPUT).getCount(), 1, "cobblestone left");
            h.succeed();
        });
    }

    private static void grinderHurts(GameTestHelper h) {
        grinder(h, ItemStack.EMPTY);
        Zombie zombie = h.spawn(EntityTypes.ZOMBIE, at(2, 2).above());
        h.succeedWhen(() -> h.assertTrue(zombie.getHealth() < zombie.getMaxHealth(), "zombie hurt"));
    }

    private static void grinderHopper(GameTestHelper h) {
        GrinderBlockEntity be = idleGrinder(h, ItemStack.EMPTY);
        h.assertFalse(be.canPlaceItemThroughFace(GrinderBlockEntity.INPUT, new ItemStack(Items.DIRT), Direction.UP),
                "hopper puts in dirt");
        h.assertTrue(be.canPlaceItemThroughFace(GrinderBlockEntity.INPUT, new ItemStack(Items.NETHERRACK),
                Direction.UP), "hopper puts in netherrack");
        h.assertFalse(be.canPlaceItemThroughFace(GrinderBlockEntity.OUTPUT, new ItemStack(Items.NETHERRACK),
                Direction.UP), "hopper puts into the output");
        h.succeed();
    }

    /*
     * A performance engine geared up to 8192 rad/s at 32 N.m, turned upward into
     * a fractionator at (3, 2, 2): 280 ticks a batch. A fuel line at its side
     * brings ethanol and one on top takes the jet fuel.
     */
    private static FractionatorBlockEntity fractionator(GameTestHelper h, boolean solvent) {
        h.setBlock(at(1, 2), TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(at(1, 2), EngineBlockEntity.class);
        for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                new ItemStack(Items.WATER_BUCKET)}) {
            engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 4));
        TransmissionTests.gearbox(h, at(2, 2), 8, Direction.EAST);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        BlockPos box = h.absolutePos(at(2, 2));
        block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        TransmissionTests.bevel(h, at(3, 2), Direction.WEST, Direction.UP);
        BlockPos pos = at(3, 2).above();
        h.setBlock(pos, TorsionBlocks.FRACTIONATOR.get());
        FractionatorBlockEntity be = h.getBlockEntity(pos, FractionatorBlockEntity.class);
        Item[] ingredients = {Items.BLAZE_POWDER, TorsionItems.COAL_DUST.get(), Items.MAGMA_CREAM, Items.DYE.pink(),
                TorsionItems.NETHERRACK_DUST.get(), TorsionItems.TAR.get()};
        for (int i = 0; i < ingredients.length; i++) {
            be.setItem(i, new ItemStack(ingredients[i], 4));
        }
        if (solvent) {
            be.setItem(FractionatorBlockEntity.SOLVENT, new ItemStack(Items.GHAST_TEAR));
        }
        h.setBlock(pos.south(), TorsionBlocks.FUEL_LINE.get());
        h.getBlockEntity(pos.south(), FluidPipeBlockEntity.class).fill(TorsionFluids.ETHANOL.source().get(), 2000);
        h.setBlock(pos.above(), TorsionBlocks.FUEL_LINE.get());
        return be;
    }

    private static int ingredients(FractionatorBlockEntity be) {
        int n = 0;
        for (int i = 0; i < FractionatorBlockEntity.INGREDIENTS; i++) {
            n += be.getItem(i).getCount();
        }
        return n;
    }

    private static void fractionatorFuel(GameTestHelper h) {
        FractionatorBlockEntity be = fractionator(h, true);
        FluidPipeBlockEntity line = h.getBlockEntity(at(3, 2).above(2), FluidPipeBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertTrue(be.fuel() + line.amount() > 0, "jet fuel made");
            h.assertTrue(ingredients(be) < 24, "ingredients used");
            h.assertValueEqual(be.getItem(FractionatorBlockEntity.SOLVENT).getCount(), 1, "ghast tears");
        });
    }

    private static void fractionatorDry(GameTestHelper h) {
        FractionatorBlockEntity be = fractionator(h, false);
        h.runAfterDelay(340, () -> {
            h.assertTrue(be.input().omega() >= 8192, "fractionator turns fast enough");
            h.assertTrue(be.ethanol() > 1000, "ethanol came in");
            h.assertValueEqual(be.fuel(), 0, "jet fuel");
            h.assertValueEqual(ingredients(be), 24, "ingredients");
            h.succeed();
        });
    }

    private static void fractionatorSlots(GameTestHelper h) {
        h.setBlock(at(2, 2), TorsionBlocks.FRACTIONATOR.get());
        FractionatorBlockEntity be = h.getBlockEntity(at(2, 2), FractionatorBlockEntity.class);
        ItemStack blaze = new ItemStack(Items.BLAZE_POWDER);
        h.assertTrue(be.canPlaceItemThroughFace(0, blaze, Direction.UP), "blaze powder into an empty slot");
        be.setItem(0, blaze.copy());
        h.assertTrue(be.canPlaceItemThroughFace(0, blaze, Direction.UP), "blaze powder onto blaze powder");
        h.assertFalse(be.canPlaceItemThroughFace(1, blaze, Direction.UP), "blaze powder into a second slot");
        h.assertFalse(be.canPlaceItemThroughFace(1, new ItemStack(Items.DIRT), Direction.UP), "dirt");
        h.assertTrue(be.canPlaceItemThroughFace(FractionatorBlockEntity.SOLVENT, new ItemStack(Items.GHAST_TEAR),
                Direction.UP), "ghast tear");
        h.assertFalse(be.canTakeItemThroughFace(0, blaze, Direction.DOWN), "hopper takes an ingredient");
        h.succeed();
    }

    private static void magnetizerCharges(GameTestHelper h) {
        MagnetizerBlockEntity be = magnetizer(h);
        BlockPos clock = at(3, 3);
        h.onEachTick(() -> h.setBlock(clock, h.getTick() / 2 % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.AIR));
        h.succeedWhen(() -> h.assertTrue(MagnetizerBlockEntity.magnetization(be.slot().getItem(0)) > 0,
                "core magnetized"));
    }

    private static void magnetizerSteady(GameTestHelper h) {
        MagnetizerBlockEntity be = magnetizer(h);
        h.setBlock(at(3, 3), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(260, () -> {
            h.assertValueEqual(MagnetizerBlockEntity.magnetization(be.slot().getItem(0)), 0, "magnetization");
            h.succeed();
        });
    }

    /* Upgrades stack where cores do not, and take no charge below 32768 rad/s */
    private static void magnetizerUpgrade(GameTestHelper h) {
        MagnetizerBlockEntity be = magnetizer(h);
        Container slot = be.slot();
        h.assertValueEqual(slot.getMaxStackSize(slot.getItem(0)), 1, "cores to a slot");
        ItemStack upgrades = new ItemStack(TorsionItems.magnetostaticUpgrade(2), 4);
        h.assertTrue(slot.canPlaceItem(0, upgrades), "tier 2 upgrade refused");
        h.assertValueEqual(slot.getMaxStackSize(upgrades), 16, "upgrades to a slot");
        h.assertFalse(slot.canPlaceItem(0, new ItemStack(TorsionItems.magnetostaticUpgrade(3))),
                "tier 3 upgrade taken");
        slot.setItem(0, upgrades);
        BlockPos clock = at(3, 3);
        h.onEachTick(() -> h.setBlock(clock, h.getTick() / 2 % 2 == 0 ? Blocks.REDSTONE_BLOCK : Blocks.AIR));
        h.runAfterDelay(260, () -> {
            h.assertValueEqual(MagnetizerBlockEntity.magnetization(slot.getItem(0)), 0, "magnetization");
            h.succeed();
        });
    }

    /* A crafting table pattern for {@code item} in {@code slots}, its output read from the recipe */
    static ItemStack recipe(ServerLevel level, Item item, int... slots) {
        CraftingPattern p = CraftingPattern.of(BenchTests.pattern(CraftingPattern.Mode.CRAFTING, 1, item, slots));
        ItemStack out = CraftingPattern.result(CraftingPattern.Mode.CRAFTING, level, p.items());
        ItemStack stack = new ItemStack(TorsionItems.CRAFTING_PATTERN.get());
        stack.set(TorsionComponents.CRAFTING_PATTERN.get(), new CraftingPattern(p.mode(), p.limit(), p.grid(),
                Optional.of(ItemStackTemplate.fromNonEmptyStack(out))));
        return stack;
    }

    /* An auto crafter at (2, 2) turned by an engine to its west, a chest on top holding {@code stock} */
    private static AutoCrafterBlockEntity crafter(GameTestHelper h, boolean powered, ItemStack... stock) {
        h.setBlock(at(2, 2), TorsionBlocks.AUTO_CRAFTER.get());
        if (powered) {
            engine(h, at(1, 2));
        }
        h.setBlock(at(2, 2).above(), Blocks.CHEST);
        ChestBlockEntity chest = h.getBlockEntity(at(2, 2).above(), ChestBlockEntity.class);
        for (int i = 0; i < stock.length; i++) {
            chest.setItem(i, stock[i]);
        }
        return h.getBlockEntity(at(2, 2), AutoCrafterBlockEntity.class);
    }

    private static void whenPowered(GameTestHelper h, AutoCrafterBlockEntity be, Runnable then) {
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(be.input().power() >= 1024, "crafter unpowered"))
                .thenExecuteAfter(1, then)
                .thenSucceed();
    }

    private static ItemStack chest(GameTestHelper h, int slot) {
        return h.getBlockEntity(at(2, 2).above(), ChestBlockEntity.class).getItem(slot);
    }

    /* With no planks in the chest, a crafting table takes the planks its other pattern makes from a log */
    private static void crafterChains(GameTestHelper h) {
        AutoCrafterBlockEntity be = crafter(h, true, new ItemStack(Items.OAK_LOG, 2));
        h.assertFalse(be.canPlaceItem(0, BenchTests.pattern(CraftingPattern.Mode.CRAFTING, 1, Items.OAK_LOG, 0)),
                "pattern without an output taken");
        h.assertFalse(be.canPlaceItem(0, BenchTests.pattern(CraftingPattern.Mode.BENCH, 1, Items.OAK_LOG, 0)),
                "bench pattern taken");
        be.setItem(0, recipe(h.getLevel(), Items.OAK_LOG, 0));
        be.setItem(1, recipe(h.getLevel(), Items.OAK_PLANKS, 0, 1, 3, 4));
        h.assertFalse(be.request(h.getLevel(), 1), "crafted before it had power");
        whenPowered(h, be, () -> {
            h.assertTrue(be.request(h.getLevel(), 1), "crafting table not crafted");
            h.assertTrue(be.getItem(AutoCrafterBlockEntity.OUTPUTS + 1).is(Items.CRAFTING_TABLE), "no table");
            h.assertTrue(be.getItem(AutoCrafterBlockEntity.OUTPUTS).isEmpty(), "planks left over");
            h.assertValueEqual(chest(h, 0).getCount(), 1, "logs left in the chest");
            h.assertTrue(be.request(h.getLevel(), 0), "planks not crafted");
            h.assertTrue(be.request(h.getLevel(), 1), "table not crafted from stored planks");
            h.assertTrue(chest(h, 0).isEmpty(), "log not taken");
            h.assertFalse(be.request(h.getLevel(), 1), "crafted without a log");
            h.assertValueEqual(be.getItem(AutoCrafterBlockEntity.OUTPUTS + 1).getCount(), 2, "tables");
            h.assertTrue(be.getItem(AutoCrafterBlockEntity.OUTPUTS).isEmpty(), "failed craft left planks");
        });
    }

    /* A honey bottle leaves its glass bottle in the pattern's leftover slot, which must be empty to craft */
    private static void crafterLeftovers(GameTestHelper h) {
        AutoCrafterBlockEntity be = crafter(h, true, new ItemStack(Items.HONEY_BOTTLE, 2));
        be.setItem(3, recipe(h.getLevel(), Items.HONEY_BOTTLE, 4));
        whenPowered(h, be, () -> {
            h.assertTrue(be.request(h.getLevel(), 3), "sugar not crafted");
            h.assertValueEqual(be.getItem(AutoCrafterBlockEntity.OUTPUTS + 3).getCount(), 3, "sugar");
            h.assertTrue(be.getItem(AutoCrafterBlockEntity.LEFTOVERS + 3).is(Items.GLASS_BOTTLE), "no bottle");
            h.assertFalse(be.request(h.getLevel(), 3), "crafted over a full leftover slot");
            be.removeItem(AutoCrafterBlockEntity.LEFTOVERS + 3, 1);
            h.assertTrue(be.request(h.getLevel(), 3), "sugar not crafted again");
            h.assertTrue(chest(h, 0).isEmpty(), "honey left");
        });
    }

    /* Switched to continuous by screwdriver, it crafts every pattern each tick until the chest runs out */
    private static void crafterContinuous(GameTestHelper h) {
        AutoCrafterBlockEntity be = crafter(h, true, new ItemStack(Items.OAK_LOG, 3));
        be.setItem(5, recipe(h.getLevel(), Items.OAK_LOG, 2));
        BlockState state = h.getBlockState(at(2, 2));
        ((AutoCrafterBlock) state.getBlock()).switchMode(h.getLevel(), h.absolutePos(at(2, 2)), state);
        h.assertTrue(be.continuous(), "screwdriver left it on request");
        h.succeedWhen(() -> {
            h.assertTrue(chest(h, 0).isEmpty(), "logs left");
            h.assertValueEqual(be.getItem(AutoCrafterBlockEntity.OUTPUTS + 5).getCount(), 12, "planks");
        });
    }
}
