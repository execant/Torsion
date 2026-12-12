/*
 * Client scene of the processing machines
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.farming.ComposterBlockEntity;
import dev.execant.torsion.machine.CoolingFinBlock;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.AggregatorBlockEntity;
import dev.execant.torsion.processing.BigFurnaceBlockEntity;
import dev.execant.torsion.processing.CentrifugeBlockEntity;
import dev.execant.torsion.processing.CompactorBlock;
import dev.execant.torsion.processing.CompactorBlockEntity;
import dev.execant.torsion.processing.CrystallizerBlockEntity;
import dev.execant.torsion.processing.DropProcessorBlock;
import dev.execant.torsion.processing.DropProcessorBlockEntity;
import dev.execant.torsion.processing.ExtractorBlockEntity;
import dev.execant.torsion.processing.ExtractorOre;
import dev.execant.torsion.processing.FermenterBlock;
import dev.execant.torsion.processing.FermenterBlockEntity;
import dev.execant.torsion.processing.FractionatorBlockEntity;
import dev.execant.torsion.processing.FrictionHeaterBlock;
import dev.execant.torsion.processing.FrictionHeaterBlockEntity;
import dev.execant.torsion.processing.GrinderBlock;
import dev.execant.torsion.processing.GrinderBlockEntity;
import dev.execant.torsion.processing.GrindstoneBlock;
import dev.execant.torsion.processing.GrindstoneBlockEntity;
import dev.execant.torsion.processing.HeaterBlockEntity;
import dev.execant.torsion.processing.ObsidianMakerBlockEntity;
import dev.execant.torsion.processing.PulseJetFurnaceBlockEntity;
import dev.execant.torsion.processing.RefrigeratorBlock;
import dev.execant.torsion.processing.RefrigeratorBlockEntity;
import dev.execant.torsion.processing.RockMelterBlockEntity;
import dev.execant.torsion.processing.WetterBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.material.Fluids;

final class ProcessingScenes {
    private static final int Y = -60;
    private static final int Z = 118;
    private static final BlockPos GRINDER = new BlockPos(3, Y + 1, Z);
    /* Over bevel gears turning the shaft up from a performance engine geared up eight times */
    private static final BlockPos FRACTIONATOR = new BlockPos(8, Y + 2, Z);
    private static final BlockPos FERMENTER = new BlockPos(3, Y + 1, Z + 3);
    private static final BlockPos EXTRACTOR = new BlockPos(9, Y + 2, Z + 4);
    /* Unpowered, to show it with its fuel and water lines and a wall of what it makes */
    private static final BlockPos FURNACE = new BlockPos(12, Y + 1, Z);
    private static final BlockPos CENTRIFUGE = new BlockPos(12, Y + 1, Z + 4);
    private static final BlockPos COMPACTOR = new BlockPos(14, Y + 1, Z + 4);
    /* Driven by a performance engine to its west, heating a furnace to its east */
    private static final BlockPos HEATER = new BlockPos(5, Y + 1, Z - 3);
    private static final BlockPos OBSIDIAN = new BlockPos(9, Y + 1, Z - 3);
    private static final BlockPos MELTER = new BlockPos(11, Y + 1, Z - 3);
    private static final BlockPos HEATER_BOX = new BlockPos(13, Y + 1, Z - 3);
    private static final BlockPos CHILLER = new BlockPos(15, Y + 1, Z - 3);
    private static final BlockPos BED = new BlockPos(15, Y + 1, Z - 6);
    private static final BlockPos BIN = new BlockPos(17, Y + 1, Z - 6);
    private static final BlockPos WHEEL = new BlockPos(20, Y + 1, Z - 6);
    private static final BlockPos FRIDGE = new BlockPos(20, Y + 1, Z - 9);
    private static final BlockPos AGGREGATOR = new BlockPos(17, Y + 2, Z - 9);
    private static final BlockPos WETTER = new BlockPos(14, Y + 2, Z - 9);
    private static final BlockPos LAVA_FURNACE = new BlockPos(11, Y + 2, Z - 9);
    private static final BlockPos DROPS = new BlockPos(20, Y + 1, Z - 12);

    private ProcessingScenes() {
    }

    static void add(Script s) {
        s.command("fill -2 " + Y + " " + (Z - 4) + " 12 " + (Y + 6) + " " + (Z + 6) + " air")
                .server(ProcessingScenes::build)
                .after(300)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.serverNote(level -> {
            GrinderBlockEntity be = (GrinderBlockEntity) level.getBlockEntity(GRINDER);
            return "grinder: " + be.input() + ", " + be.getItem(GrinderBlockEntity.INPUT) + " -> "
                    + be.getItem(GrinderBlockEntity.OUTPUT);
        });
        s.look(GRINDER.getX() + 2.5, Y + 3, GRINDER.getZ() + 2.5, 135, 35).shot("m5_grinder");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (GrinderBlockEntity) level.getBlockEntity(GRINDER))).after(30).shot("m5_grinder_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> {
            FractionatorBlockEntity be = (FractionatorBlockEntity) level.getBlockEntity(FRACTIONATOR);
            return "fractionator: " + be.input() + ", ethanol " + be.ethanol() + ", fuel " + be.fuel()
                    + ", pressure " + be.pressure();
        });
        s.look(FRACTIONATOR.getX() + 2.5, Y + 4, FRACTIONATOR.getZ() + 3.5, 145, 30).shot("m5_fractionator");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (FractionatorBlockEntity) level.getBlockEntity(FRACTIONATOR))).after(30).shot("m5_fractionator_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> {
            FermenterBlockEntity be = (FermenterBlockEntity) level.getBlockEntity(FERMENTER);
            return "fermenter: " + be.input() + ", " + be.temperature() + " C, water " + be.water() + ", "
                    + be.getItem(FermenterBlockEntity.OUTPUT);
        });
        s.look(FERMENTER.getX() + 2.5, Y + 3, FERMENTER.getZ() + 2.5, 135, 35).shot("m5_fermenter");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (FermenterBlockEntity) level.getBlockEntity(FERMENTER))).after(30).shot("m5_fermenter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(FURNACE.getX() + 2.5, Y + 3, FURNACE.getZ() + 3.5, 145, 25).shot("m5_pulse_jet_furnace");
        s.server(level -> MaterialScenes.player(level).openMenu((PulseJetFurnaceBlockEntity) level
                .getBlockEntity(FURNACE))).after(30).shot("m5_pulse_jet_furnace_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((CentrifugeBlockEntity) level
                .getBlockEntity(CENTRIFUGE))).after(30).shot("m5_centrifuge_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "friction heater: " + ((FrictionHeaterBlockEntity) level.getBlockEntity(HEATER))
                .temperature() + " C");
        s.look(HEATER.getX() + 1.5, Y + 3, HEATER.getZ() + 3.5, 160, 30).shot("m5_friction_heater");
        s.server(level -> MaterialScenes.player(level).openMenu((ObsidianMakerBlockEntity) level
                .getBlockEntity(OBSIDIAN))).after(30).shot("m5_obsidian_maker_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(OBSIDIAN.getX() + 2, Y + 3, OBSIDIAN.getZ() + 3.5, 165, 30).shot("m5_obsidian_and_rock_melter");
        s.server(level -> MaterialScenes.player(level).openMenu((RockMelterBlockEntity) level
                .getBlockEntity(MELTER))).after(30).shot("m5_rock_melter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((HeaterBlockEntity) level
                .getBlockEntity(HEATER_BOX))).after(30).shot("m5_heater_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((CrystallizerBlockEntity) level
                .getBlockEntity(CHILLER))).after(30).shot("m5_crystallizer_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(BED.getX() + 2.5, Y + 3, BED.getZ() + 3.5, 150, 35).shot("m5_crystallizer_and_drying_bed");
        s.server(level -> MaterialScenes.player(level).openMenu((ComposterBlockEntity) level
                .getBlockEntity(BIN))).after(30).shot("m5_compost_bin_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(WHEEL.getX() + 0.5, Y + 3, WHEEL.getZ() + 3.5, 180, 30).shot("m5_honing_wheel");
        s.look(FRIDGE.getX() + 0.5, Y + 3, FRIDGE.getZ() + 3.5, 180, 30).shot("m5_refrigerator");
        s.server(level -> MaterialScenes.player(level).openMenu((AggregatorBlockEntity) level
                .getBlockEntity(AGGREGATOR))).after(30).shot("m5_aggregator_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(WETTER.getX() + 1.5, Y + 4, WETTER.getZ() + 3.5, 160, 35).shot("m5_aggregator_and_wetter");
        s.server(level -> MaterialScenes.player(level).openMenu((WetterBlockEntity) level
                .getBlockEntity(WETTER))).after(30).shot("m5_wetter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((BigFurnaceBlockEntity) level
                .getBlockEntity(LAVA_FURNACE))).after(30).shot("m5_lava_furnace_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((DropProcessorBlockEntity) level
                .getBlockEntity(DROPS))).after(30).shot("m5_drop_processor_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((RefrigeratorBlockEntity) level
                .getBlockEntity(FRIDGE))).after(30).shot("m5_refrigerator_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu((GrindstoneBlockEntity) level
                .getBlockEntity(WHEEL))).after(30).shot("m5_honing_wheel_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(COMPACTOR.getX() + 2.5, Y + 3, COMPACTOR.getZ() + 2.5, 135, 30).shot("m5_compactor");
        s.server(level -> MaterialScenes.player(level).openMenu((CompactorBlockEntity) level
                .getBlockEntity(COMPACTOR))).after(30).shot("m5_compactor_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(EXTRACTOR.getX() + 2.5, Y + 4, EXTRACTOR.getZ() + 2.5, 135, 35).shot("m5_extractor");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (ExtractorBlockEntity) level.getBlockEntity(EXTRACTOR))).after(30).shot("m5_extractor_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    static void engine(ServerLevel level, BlockPos pos) {
        level.setBlockAndUpdate(pos, TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity be = (EngineBlockEntity) level.getBlockEntity(pos);
        for (int i = 0; i < 8; i++) {
            be.use(new ItemStack(TorsionFluids.ETHANOL.bucket().get()), MaterialScenes.player(level),
                    InteractionHand.OFF_HAND);
            be.use(new ItemStack(Items.WATER_BUCKET), MaterialScenes.player(level), InteractionHand.OFF_HAND);
        }
        be.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 16));
    }

    private static void build(ServerLevel level) {
        engine(level, GRINDER.west());
        level.setBlockAndUpdate(GRINDER, TorsionBlocks.GRINDER.get().defaultBlockState()
                .setValue(GrinderBlock.FACING, Direction.WEST));
        ((GrinderBlockEntity) level.getBlockEntity(GRINDER)).setItem(GrinderBlockEntity.INPUT,
                new ItemStack(Items.NETHERRACK, 16));
        fractionator(level);
        engine(level, FERMENTER.west());
        level.setBlockAndUpdate(FERMENTER, TorsionBlocks.FERMENTER.get().defaultBlockState()
                .setValue(FermenterBlock.FACING, Direction.WEST));
        FermenterBlockEntity be = (FermenterBlockEntity) level.getBlockEntity(FERMENTER);
        be.use(new ItemStack(Items.WATER_BUCKET), MaterialScenes.player(level), InteractionHand.OFF_HAND);
        be.setTemperature(35);
        be.setItem(FermenterBlockEntity.CULTURE, new ItemStack(TorsionItems.YEAST.get(), 16));
        be.setItem(FermenterBlockEntity.FEED, new ItemStack(Items.OAK_LEAVES, 16));
        level.setBlockAndUpdate(FERMENTER.above(), TorsionBlocks.COOLING_FIN.get().defaultBlockState()
                .setValue(CoolingFinBlock.FACING, Direction.DOWN));
        level.setBlockAndUpdate(FERMENTER.south(), TorsionBlocks.COOLING_FIN.get().defaultBlockState()
                .setValue(CoolingFinBlock.FACING, Direction.NORTH));
        extractor(level);
        level.setBlockAndUpdate(CENTRIFUGE, TorsionBlocks.CENTRIFUGE.get().defaultBlockState());
        CentrifugeBlockEntity spinner = (CentrifugeBlockEntity) level.getBlockEntity(CENTRIFUGE);
        spinner.setItem(CentrifugeBlockEntity.INPUT, new ItemStack(TorsionItems.SLUDGE.get(), 12));
        spinner.setItem(CentrifugeBlockEntity.OUTPUTS, new ItemStack(TorsionItems.FILTERED_SLUDGE.get(), 7));
        spinner.setItem(CentrifugeBlockEntity.OUTPUTS + 1, new ItemStack(TorsionItems.COMPOST.get(), 2));
        level.setBlockAndUpdate(OBSIDIAN, TorsionBlocks.OBSIDIAN_MAKER.get().defaultBlockState());
        ObsidianMakerBlockEntity quench = (ObsidianMakerBlockEntity) level.getBlockEntity(OBSIDIAN);
        quench.setItem(0, new ItemStack(Items.OBSIDIAN, 12));
        quench.setItem(1, new ItemStack(Items.COBBLESTONE, 3));
        quench.addTemperature(600);
        level.setBlockAndUpdate(OBSIDIAN.north(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(OBSIDIAN.north())).fill(Fluids.LAVA, 60_000);
        level.setBlockAndUpdate(OBSIDIAN.east(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(OBSIDIAN.east())).fill(Fluids.WATER, 90_000);
        level.setBlockAndUpdate(MELTER, TorsionBlocks.ROCK_MELTER.get().defaultBlockState());
        RockMelterBlockEntity melt = (RockMelterBlockEntity) level.getBlockEntity(MELTER);
        melt.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
        melt.setItem(1, new ItemStack(Items.NETHERRACK, 20));
        melt.addTemperature(900);
        level.setBlockAndUpdate(HEATER_BOX, TorsionBlocks.HEATER.get().defaultBlockState());
        HeaterBlockEntity box = (HeaterBlockEntity) level.getBlockEntity(HEATER_BOX);
        box.setItem(0, new ItemStack(Items.COAL, 32));
        box.setItem(1, new ItemStack(Items.LAVA_BUCKET));
        box.setTarget(800);
        box.addTemperature(420);
        level.setBlockAndUpdate(CHILLER, TorsionBlocks.CRYSTALLIZER.get().defaultBlockState());
        CrystallizerBlockEntity chill = (CrystallizerBlockEntity) level.getBlockEntity(CHILLER);
        chill.setItem(CrystallizerBlockEntity.OUTPUT, new ItemStack(Items.ICE, 5));
        chill.setItem(CrystallizerBlockEntity.COOLANT, new ItemStack(TorsionItems.DRY_ICE.get(), 8));
        level.setBlockAndUpdate(CHILLER.east(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(CHILLER.east())).fill(Fluids.WATER, 20_000);
        turnedUp(level, AGGREGATOR, TorsionBlocks.AGGREGATOR.get());
        turnedUp(level, WETTER, TorsionBlocks.WETTER.get());
        turnedUp(level, LAVA_FURNACE, TorsionBlocks.BIG_FURNACE.get());
        BigFurnaceBlockEntity oven = (BigFurnaceBlockEntity) level.getBlockEntity(LAVA_FURNACE);
        oven.addTemperature(700);
        Item[] load = {Items.RAW_IRON, Items.RAW_GOLD, Items.SAND, Items.COBBLESTONE, Items.BEEF, Items.CLAY_BALL};
        for (int i = 0; i < 12; i++) {
            oven.setItem(i, new ItemStack(load[i % load.length], 16));
        }
        level.setBlockAndUpdate(LAVA_FURNACE.north(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(LAVA_FURNACE.north())).fill(Fluids.LAVA, 12_000);
        ((WetterBlockEntity) level.getBlockEntity(WETTER)).setItem(0, new ItemStack(Items.COBBLESTONE));
        level.setBlockAndUpdate(WETTER.north(), TorsionBlocks.FUEL_LINE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(WETTER.north())).fill(TorsionFluids.JET_FUEL.source().get(),
                4000);
        engine(level, DROPS.west());
        level.setBlockAndUpdate(DROPS, TorsionBlocks.DROP_PROCESSOR.get().defaultBlockState()
                .setValue(DropProcessorBlock.FACING, Direction.WEST));
        DropProcessorBlockEntity drops = (DropProcessorBlockEntity) level.getBlockEntity(DROPS);
        drops.setItem(DropProcessorBlockEntity.INPUT, new ItemStack(Items.GLOWSTONE, 24));
        engine(level, FRIDGE.west(2));
        level.setBlockAndUpdate(FRIDGE.west(), TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack gears = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        gears.set(TorsionComponents.RATIO, 16);
        gears.set(TorsionComponents.LUBRICANT, 1000);
        level.getBlockEntity(FRIDGE.west()).applyComponentsFromItemStack(gears);
        level.setBlockAndUpdate(FRIDGE, TorsionBlocks.REFRIGERATOR.get().defaultBlockState()
                .setValue(RefrigeratorBlock.FACING, Direction.WEST));
        RefrigeratorBlockEntity fridge = (RefrigeratorBlockEntity) level.getBlockEntity(FRIDGE);
        fridge.setItem(RefrigeratorBlockEntity.ICE, new ItemStack(Items.ICE, 32));
        fridge.setItem(RefrigeratorBlockEntity.DRY_ICE, new ItemStack(TorsionItems.DRY_ICE.get(), 3));
        engine(level, WHEEL.west());
        level.setBlockAndUpdate(WHEEL, TorsionBlocks.GRINDSTONE.get().defaultBlockState()
                .setValue(GrindstoneBlock.FACING, Direction.WEST));
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.setDamageValue(120);
        ((GrindstoneBlockEntity) level.getBlockEntity(WHEEL)).setItem(0, sword);
        level.setBlockAndUpdate(WHEEL.north(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(WHEEL.north())).fill(Fluids.WATER, 20_000);
        level.setBlockAndUpdate(BIN, TorsionBlocks.COMPOSTER.get().defaultBlockState());
        ComposterBlockEntity bin = (ComposterBlockEntity) level.getBlockEntity(BIN);
        bin.setItem(ComposterBlockEntity.MATTER, new ItemStack(Items.ROTTEN_FLESH, 12));
        bin.setItem(ComposterBlockEntity.YEAST, new ItemStack(TorsionItems.YEAST.get(), 6));
        bin.addTemperature(55);
        level.setBlockAndUpdate(BED, TorsionBlocks.DRYING_BED.get().defaultBlockState());
        level.setBlockAndUpdate(BED.east(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(BED.east())).fill(Fluids.WATER, 2000);
        engine(level, HEATER.west());
        level.setBlockAndUpdate(HEATER, TorsionBlocks.FRICTION_HEATER.get().defaultBlockState()
                .setValue(FrictionHeaterBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(HEATER.east(), Blocks.FURNACE.defaultBlockState());
        ((FurnaceBlockEntity) level.getBlockEntity(HEATER.east())).setItem(0, new ItemStack(Items.RAW_IRON, 32));
        level.setBlockAndUpdate(COMPACTOR, TorsionBlocks.COMPACTOR.get().defaultBlockState()
                .setValue(CompactorBlock.FACING, Direction.WEST));
        CompactorBlockEntity press = (CompactorBlockEntity) level.getBlockEntity(COMPACTOR);
        for (int i = 0; i < CompactorBlockEntity.INPUTS; i++) {
            press.setItem(i, new ItemStack(Items.COAL, 16));
        }
        press.addTemperature(500);
        level.setBlockAndUpdate(FURNACE, TorsionBlocks.PULSE_JET_FURNACE.get().defaultBlockState());
        ((PulseJetFurnaceBlockEntity) level.getBlockEntity(FURNACE)).setItem(PulseJetFurnaceBlockEntity.INPUT,
                new ItemStack(Items.OBSIDIAN, 8));
        level.setBlockAndUpdate(FURNACE.south(), TorsionBlocks.FUEL_LINE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(FURNACE.south()))
                .fill(TorsionFluids.JET_FUEL.source().get(), 8000);
        level.setBlockAndUpdate(FURNACE.east(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(FURNACE.east())).fill(Fluids.WATER, 3000);
        for (int x = 1; x <= 2; x++) {
            for (int y = 0; y <= 1; y++) {
                level.setBlockAndUpdate(FURNACE.west(x).above(y), TorsionBlocks.BLAST_GLASS.get().defaultBlockState());
                level.setBlockAndUpdate(FURNACE.west(x + 2).above(y),
                        TorsionBlocks.BLAST_PANE.get().defaultBlockState());
            }
        }
    }

    /* Fed at every stage so each shows, with water piped in at the side */
    private static void extractor(ServerLevel level) {
        BlockPos bevel = EXTRACTOR.below();
        engine(level, bevel.west());
        level.setBlockAndUpdate(bevel, TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(EXTRACTOR, TorsionBlocks.EXTRACTOR.get().defaultBlockState());
        ExtractorBlockEntity be = (ExtractorBlockEntity) level.getBlockEntity(EXTRACTOR);
        be.setItem(0, new ItemStack(Items.IRON_ORE, 16));
        ExtractorOre.Stage[] stages = ExtractorOre.Stage.values();
        for (int i = 1; i < ExtractorBlockEntity.STAGES; i++) {
            be.setItem(i, new ItemStack(TorsionItems.extract(ExtractorOre.GOLD, stages[i - 1]), 8));
        }
        level.setBlockAndUpdate(EXTRACTOR.south(), TorsionBlocks.PIPE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(EXTRACTOR.south())).fill(Fluids.WATER, 16_000);
    }

    /* 4096 rad/s turned up into {@code pos} */
    static void turnedUp(ServerLevel level, BlockPos pos, Block machine) {
        BlockPos bevel = pos.below();
        BlockPos box = bevel.west();
        engine(level, box.west());
        level.setBlockAndUpdate(box, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        stack.set(TorsionComponents.RATIO, 4);
        stack.set(TorsionComponents.LUBRICANT, 24000);
        ((GearboxBlockEntity) level.getBlockEntity(box)).applyComponentsFromItemStack(stack);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        block.switchMode(level, box, level.getBlockState(box));
        level.setBlockAndUpdate(bevel, TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(pos, machine.defaultBlockState());
    }

    private static void fractionator(ServerLevel level) {
        BlockPos bevel = FRACTIONATOR.below();
        BlockPos box = bevel.west();
        engine(level, box.west());
        level.setBlockAndUpdate(box, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        stack.set(TorsionComponents.RATIO, 8);
        stack.set(TorsionComponents.LUBRICANT, 24000);
        ((GearboxBlockEntity) level.getBlockEntity(box)).applyComponentsFromItemStack(stack);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        block.switchMode(level, box, level.getBlockState(box));
        level.setBlockAndUpdate(bevel, TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(FRACTIONATOR, TorsionBlocks.FRACTIONATOR.get().defaultBlockState());
        FractionatorBlockEntity be = (FractionatorBlockEntity) level.getBlockEntity(FRACTIONATOR);
        Item[] ingredients = {Items.BLAZE_POWDER, TorsionItems.COAL_DUST.get(), Items.MAGMA_CREAM, Items.DYE.pink(),
                TorsionItems.NETHERRACK_DUST.get(), TorsionItems.TAR.get()};
        for (int i = 0; i < ingredients.length; i++) {
            be.setItem(i, new ItemStack(ingredients[i], 32));
        }
        be.setItem(FractionatorBlockEntity.SOLVENT, new ItemStack(Items.GHAST_TEAR));
        for (BlockPos p : new BlockPos[] {FRACTIONATOR.south(2), FRACTIONATOR.south(), FRACTIONATOR.above(),
                FRACTIONATOR.above().east()}) {
            level.setBlockAndUpdate(p, TorsionBlocks.FUEL_LINE.get().defaultBlockState());
        }
        ((FluidPipeBlockEntity) level.getBlockEntity(FRACTIONATOR.south(2)))
                .fill(TorsionFluids.ETHANOL.source().get(), 16_000);
    }
}
