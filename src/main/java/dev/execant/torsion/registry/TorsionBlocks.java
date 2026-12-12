/*
 * Block registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.bench.BenchBlock;
import dev.execant.torsion.convert.DynamoBlock;
import dev.execant.torsion.convert.MagnetostaticEngineBlock;
import dev.execant.torsion.decor.DecorativeTankBlock;
import dev.execant.torsion.decor.DisplayBlock;
import dev.execant.torsion.decor.FireworkMachineBlock;
import dev.execant.torsion.decor.MusicBoxBlock;
import dev.execant.torsion.decor.ParticleEmitterBlock;
import dev.execant.torsion.decor.ProjectorBlock;
import dev.execant.torsion.defence.AirGunBlock;
import dev.execant.torsion.defence.ArrowGunBlock;
import dev.execant.torsion.defence.DomeBlock;
import dev.execant.torsion.defence.EmpBlock;
import dev.execant.torsion.defence.HeatRayBlock;
import dev.execant.torsion.defence.LandmineBlock;
import dev.execant.torsion.defence.LaunchCannonBlock;
import dev.execant.torsion.defence.SelfDestructBlock;
import dev.execant.torsion.defence.SonicWeaponBlock;
import dev.execant.torsion.defence.Turret;
import dev.execant.torsion.defence.TurretBlock;
import dev.execant.torsion.defence.VanDeGraaffBlock;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineControlUnitBlock;
import dev.execant.torsion.farming.CanolaBlock;
import dev.execant.torsion.farming.ComposterBlock;
import dev.execant.torsion.farming.DefoliatorBlock;
import dev.execant.torsion.farming.FanBlock;
import dev.execant.torsion.farming.FertilizerBlock;
import dev.execant.torsion.farming.HydratorBlock;
import dev.execant.torsion.farming.LawnSprinklerBlock;
import dev.execant.torsion.farming.SprinklerBlock;
import dev.execant.torsion.farming.WoodcutterBlock;
import dev.execant.torsion.foundry.FoundryBlock;
import dev.execant.torsion.logistics.ItemCannonBlock;
import dev.execant.torsion.logistics.ItemFilterBlock;
import dev.execant.torsion.logistics.ItemPumpBlock;
import dev.execant.torsion.logistics.RefresherBlock;
import dev.execant.torsion.logistics.ScalableChestBlock;
import dev.execant.torsion.logistics.SortingBlock;
import dev.execant.torsion.logistics.VacuumBlock;
import dev.execant.torsion.machine.CoolingFinBlock;
import dev.execant.torsion.piping.BucketFillerBlock;
import dev.execant.torsion.piping.FillingStationBlock;
import dev.execant.torsion.piping.FluidPipeBlock;
import dev.execant.torsion.piping.PipeKind;
import dev.execant.torsion.piping.PipePumpBlock;
import dev.execant.torsion.piping.PumpBlock;
import dev.execant.torsion.piping.ReservoirBlock;
import dev.execant.torsion.piping.SpillerBlock;
import dev.execant.torsion.piping.SpillwayBlock;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.AggregatorBlock;
import dev.execant.torsion.processing.AutoCrafterBlock;
import dev.execant.torsion.processing.BigFurnaceBlock;
import dev.execant.torsion.processing.CentrifugeBlock;
import dev.execant.torsion.processing.CompactorBlock;
import dev.execant.torsion.processing.CrystallizerBlock;
import dev.execant.torsion.processing.DropProcessorBlock;
import dev.execant.torsion.processing.DryingBedBlock;
import dev.execant.torsion.processing.ExtractorBlock;
import dev.execant.torsion.processing.GrindstoneBlock;
import dev.execant.torsion.processing.RefrigeratorBlock;
import dev.execant.torsion.processing.FermenterBlock;
import dev.execant.torsion.processing.FractionatorBlock;
import dev.execant.torsion.processing.FrictionHeaterBlock;
import dev.execant.torsion.processing.GrinderBlock;
import dev.execant.torsion.processing.HeaterBlock;
import dev.execant.torsion.processing.MagnetizerBlock;
import dev.execant.torsion.processing.ObsidianMakerBlock;
import dev.execant.torsion.processing.PulseJetFurnaceBlock;
import dev.execant.torsion.processing.RockMelterBlock;
import dev.execant.torsion.processing.WetterBlock;
import dev.execant.torsion.solar.MirrorBlock;
import dev.execant.torsion.solar.SolarTowerBlock;
import dev.execant.torsion.surveying.CaveScannerBlock;
import dev.execant.torsion.surveying.CctvBlock;
import dev.execant.torsion.surveying.GprBlock;
import dev.execant.torsion.surveying.MobRadarBlock;
import dev.execant.torsion.surveying.PlayerDetectorBlock;
import dev.execant.torsion.surveying.ScreenBlock;
import dev.execant.torsion.surveying.SmokeDetectorBlock;
import dev.execant.torsion.surveying.SpyCamBlock;
import dev.execant.torsion.transmission.AccumulatorBlock;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.BusControllerBlock;
import dev.execant.torsion.transmission.ClutchBlock;
import dev.execant.torsion.transmission.CrossShaftBlock;
import dev.execant.torsion.transmission.CvtBlock;
import dev.execant.torsion.transmission.DistributionClutchBlock;
import dev.execant.torsion.transmission.DynamometerBlock;
import dev.execant.torsion.transmission.FlywheelBlock;
import dev.execant.torsion.transmission.FlywheelMaterial;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.HighRatioGearboxBlock;
import dev.execant.torsion.transmission.PowerBusBlock;
import dev.execant.torsion.transmission.PulleyBlock;
import dev.execant.torsion.transmission.PulleyKind;
import dev.execant.torsion.transmission.SelectorClutchBlock;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.transmission.SplitterBlock;
import dev.execant.torsion.transmission.WinderBlock;
import dev.execant.torsion.transmission.WormGearboxBlock;
import dev.execant.torsion.world.AerosolizerBlock;
import dev.execant.torsion.world.AreaIgniterBlock;
import dev.execant.torsion.world.AutoBreederBlock;
import dev.execant.torsion.world.BaitBoxBlock;
import dev.execant.torsion.world.BeamMirrorBlock;
import dev.execant.torsion.world.BedrockBreakerBlock;
import dev.execant.torsion.world.BedrockSliceBlock;
import dev.execant.torsion.world.BlockFillerBlock;
import dev.execant.torsion.world.BorerBlock;
import dev.execant.torsion.world.ChunkLoaderBlock;
import dev.execant.torsion.world.FloodlightBlock;
import dev.execant.torsion.world.LampBlock;
import dev.execant.torsion.world.LightBeamBlock;
import dev.execant.torsion.world.LightBridgeBlock;
import dev.execant.torsion.world.LightDeckBlock;
import dev.execant.torsion.world.LineBuilderBlock;
import dev.execant.torsion.world.MobHarvesterBlock;
import dev.execant.torsion.world.PileBlock;
import dev.execant.torsion.world.PileDriverBlock;
import dev.execant.torsion.world.SonicBorerBlock;
import dev.execant.torsion.world.SpawnerControllerBlock;
import dev.execant.torsion.world.TerraformerBlock;
import dev.execant.torsion.world.WeatherControllerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Torsion.MODID);

    public static final Map<ShaftMaterial, DeferredBlock<ShaftBlock>> SHAFTS = perMaterial("shaft", ShaftBlock::new);
    public static final DeferredBlock<CrossShaftBlock> CROSS_SHAFT =
            BLOCKS.registerBlock("cross_shaft", CrossShaftBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final Map<ShaftMaterial, DeferredBlock<GearboxBlock>> GEARBOXES =
            perMaterial("gearbox", GearboxBlock::new);
    public static final DeferredBlock<BevelGearBlock> BEVEL_GEARS =
            BLOCKS.registerBlock("bevel_gears", BevelGearBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ClutchBlock> CLUTCH =
            BLOCKS.registerBlock("clutch", ClutchBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final Map<FlywheelMaterial, DeferredBlock<FlywheelBlock>> FLYWHEELS = flywheels();
    public static final DeferredBlock<WormGearboxBlock> WORM_GEARBOX =
            BLOCKS.registerBlock("worm_gearbox", WormGearboxBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AccumulatorBlock> ACCUMULATOR = BLOCKS.registerBlock(
            "spring_accumulator", AccumulatorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AccumulatorBlock> BEDROCK_ACCUMULATOR = BLOCKS.registerBlock(
            "bedrock_spring_accumulator", AccumulatorBlock::new, p -> of(p, ShaftMaterial.BEDROCK));
    public static final DeferredBlock<PulleyBlock> PULLEY = BLOCKS.registerBlock("pulley",
            p -> new PulleyBlock(p, PulleyKind.BELT), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PulleyBlock> SPROCKET = BLOCKS.registerBlock("sprocket",
            p -> new PulleyBlock(p, PulleyKind.CHAIN), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PulleyBlock> TAKEOFF_PULLEY = BLOCKS.registerBlock("takeoff_pulley",
            p -> new PulleyBlock(p, PulleyKind.TAKEOFF), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<WinderBlock> WINDER =
            BLOCKS.registerBlock("coil_winder", WinderBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<MagnetizerBlock> MAGNETIZER =
            BLOCKS.registerBlock("magnetizer", MagnetizerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<GrinderBlock> GRINDER =
            BLOCKS.registerBlock("grinder", GrinderBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FractionatorBlock> FRACTIONATOR =
            BLOCKS.registerBlock("fractionator", FractionatorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FermenterBlock> FERMENTER =
            BLOCKS.registerBlock("fermenter", FermenterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ExtractorBlock> EXTRACTOR =
            BLOCKS.registerBlock("extractor", ExtractorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PulseJetFurnaceBlock> PULSE_JET_FURNACE = BLOCKS.registerBlock(
            "pulse_jet_furnace", PulseJetFurnaceBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<TransparentBlock> BLAST_GLASS = BLOCKS.registerBlock("blast_glass",
            TransparentBlock::new, p -> p.mapColor(MapColor.NONE).sound(SoundType.GLASS).strength(10.0F, 6000.0F)
                    .requiresCorrectToolForDrops().noOcclusion().isValidSpawn(Blocks::never)
                    .isRedstoneConductor(TorsionBlocks::never).isSuffocating(TorsionBlocks::never)
                    .isViewBlocking(TorsionBlocks::never));
    public static final DeferredBlock<DecorativeTankBlock> DECORATIVE_TANK = BLOCKS.registerBlock(
            "decorative_tank", DecorativeTankBlock::new, p -> p.mapColor(MapColor.NONE).sound(SoundType.GLASS)
                    .strength(0.35F, 2.0F).noOcclusion().isValidSpawn(Blocks::never)
                    .isRedstoneConductor(TorsionBlocks::never).isSuffocating(TorsionBlocks::never)
                    .isViewBlocking(TorsionBlocks::never));
    public static final DeferredBlock<IronBarsBlock> BLAST_PANE = BLOCKS.registerBlock("blast_pane",
            IronBarsBlock::new, p -> p.mapColor(MapColor.NONE).sound(SoundType.GLASS).strength(10.0F, 6000.0F)
                    .requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<CentrifugeBlock> CENTRIFUGE =
            BLOCKS.registerBlock("centrifuge", CentrifugeBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CompactorBlock> COMPACTOR =
            BLOCKS.registerBlock("compactor", CompactorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FrictionHeaterBlock> FRICTION_HEATER = BLOCKS.registerBlock("friction_heater",
            FrictionHeaterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ObsidianMakerBlock> OBSIDIAN_MAKER = BLOCKS.registerBlock("obsidian_maker",
            ObsidianMakerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<RockMelterBlock> ROCK_MELTER = BLOCKS.registerBlock("rock_melter",
            RockMelterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<HeaterBlock> HEATER =
            BLOCKS.registerBlock("heater", HeaterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CrystallizerBlock> CRYSTALLIZER = BLOCKS.registerBlock("crystallizer",
            CrystallizerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ComposterBlock> COMPOSTER = BLOCKS.registerBlock("composter",
            ComposterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<GrindstoneBlock> GRINDSTONE = BLOCKS.registerBlock("grindstone",
            GrindstoneBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<RefrigeratorBlock> REFRIGERATOR = BLOCKS.registerBlock("refrigerator",
            RefrigeratorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AggregatorBlock> AGGREGATOR = BLOCKS.registerBlock("aggregator",
            AggregatorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<WetterBlock> WETTER = BLOCKS.registerBlock("wetter",
            WetterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<BigFurnaceBlock> BIG_FURNACE = BLOCKS.registerBlock("lava_furnace",
            BigFurnaceBlock::new, p -> of(p, ShaftMaterial.STEEL).lightLevel(s -> 13));
    public static final DeferredBlock<DropProcessorBlock> DROP_PROCESSOR = BLOCKS.registerBlock("drop_processor",
            DropProcessorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PumpBlock> PUMP = BLOCKS.registerBlock("pump", PumpBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PipePumpBlock> PIPE_PUMP = BLOCKS.registerBlock("pipe_pump", PipePumpBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<BucketFillerBlock> BUCKET_FILLER = BLOCKS.registerBlock("bucket_filler",
            BucketFillerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FillingStationBlock> FILLING_STATION = BLOCKS.registerBlock("filling_station",
            FillingStationBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SpillerBlock> SPILLER = BLOCKS.registerBlock("spiller", SpillerBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SpillwayBlock> SPILLWAY = BLOCKS.registerBlock("spillway", SpillwayBlock::new,
            p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<SortingBlock> SORTING = BLOCKS.registerBlock("sorting_machine",
            SortingBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ItemFilterBlock> ITEM_FILTER = BLOCKS.registerBlock("item_filter",
            ItemFilterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AutoCrafterBlock> AUTO_CRAFTER = BLOCKS.registerBlock("auto_crafter",
            AutoCrafterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<VacuumBlock> VACUUM = BLOCKS.registerBlock("vacuum", VacuumBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ItemCannonBlock> ITEM_CANNON = BLOCKS.registerBlock("item_cannon",
            ItemCannonBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ScalableChestBlock> SCALABLE_CHEST = BLOCKS.registerBlock("scalable_chest",
            ScalableChestBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<RefresherBlock> ITEM_REFRESHER = BLOCKS.registerBlock("item_refresher",
            RefresherBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FanBlock> FAN = BLOCKS.registerBlock("fan", FanBlock::new,
            p -> of(p, ShaftMaterial.WOOD).noOcclusion());
    public static final DeferredBlock<SprinklerBlock> SPRINKLER = BLOCKS.registerBlock("sprinkler",
            SprinklerBlock::new, p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<LawnSprinklerBlock> LAWN_SPRINKLER = BLOCKS.registerBlock("lawn_sprinkler",
            LawnSprinklerBlock::new, p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<HydratorBlock> HYDRATOR = BLOCKS.registerBlock("hydrator",
            HydratorBlock::new, p -> of(p, ShaftMaterial.WOOD));
    public static final DeferredBlock<FertilizerBlock> FERTILIZER = BLOCKS.registerBlock("fertilizer",
            FertilizerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<WoodcutterBlock> WOODCUTTER = BLOCKS.registerBlock("woodcutter",
            WoodcutterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<DefoliatorBlock> DEFOLIATOR = BLOCKS.registerBlock("defoliator",
            DefoliatorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AerosolizerBlock> AEROSOLIZER = BLOCKS.registerBlock("aerosolizer",
            AerosolizerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<MobHarvesterBlock> MOB_HARVESTER = BLOCKS.registerBlock("mob_harvester",
            MobHarvesterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AutoBreederBlock> AUTO_BREEDER = BLOCKS.registerBlock("auto_breeder",
            AutoBreederBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<BaitBoxBlock> BAIT_BOX = BLOCKS.registerBlock("bait_box",
            BaitBoxBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SpawnerControllerBlock> SPAWNER_CONTROLLER = BLOCKS.registerBlock(
            "spawner_controller", SpawnerControllerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AreaIgniterBlock> AREA_IGNITER = BLOCKS.registerBlock("area_igniter",
            AreaIgniterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FloodlightBlock> FLOODLIGHT = BLOCKS.registerBlock("floodlight",
            FloodlightBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<LightBeamBlock> LIGHT_BEAM = BLOCKS.registerBlock("light_beam",
            LightBeamBlock::new, p -> p.mapColor(MapColor.NONE).replaceable().noCollision().noLootTable()
                    .lightLevel(s -> 15).instabreak().sound(SoundType.GLASS).noOcclusion()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<LightBridgeBlock> LIGHT_BRIDGE = BLOCKS.registerBlock("light_bridge",
            LightBridgeBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<LightDeckBlock> LIGHT_DECK = BLOCKS.registerBlock("light_deck",
            LightDeckBlock::new, p -> p.mapColor(MapColor.COLOR_LIGHT_BLUE).strength(-1.0F, 3600000.0F)
                    .noLootTable().lightLevel(s -> 7).sound(SoundType.GLASS).noOcclusion()
                    .pushReaction(PushReaction.BLOCK).isValidSpawn(Blocks::never));
    public static final DeferredBlock<BeamMirrorBlock> BEAM_MIRROR = BLOCKS.registerBlock("beam_mirror",
            BeamMirrorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<WeatherControllerBlock> WEATHER_CONTROLLER = BLOCKS.registerBlock(
            "weather_controller", WeatherControllerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ChunkLoaderBlock> CHUNK_LOADER = BLOCKS.registerBlock("chunk_loader",
            ChunkLoaderBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ItemPumpBlock> ITEM_PUMP = BLOCKS.registerBlock("item_pump",
            ItemPumpBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<BedrockBreakerBlock> BEDROCK_BREAKER = BLOCKS.registerBlock("bedrock_breaker",
            BedrockBreakerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<BedrockSliceBlock> BEDROCK_SLICE = BLOCKS.registerBlock("bedrock_slice",
            BedrockSliceBlock::new, p -> p.mapColor(MapColor.STONE).strength(-1, 3600000).noLootTable()
                    .noOcclusion().isValidSpawn(Blocks::never).pushReaction(PushReaction.BLOCK)
                    .sound(SoundType.STONE));
    public static final DeferredBlock<PileDriverBlock> PILE_DRIVER = BLOCKS.registerBlock("pile_driver",
            PileDriverBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PileBlock> PILE = BLOCKS.registerBlock("pile", PileBlock::new,
            p -> p.mapColor(MapColor.METAL).strength(5, 6).requiresCorrectToolForDrops().noLootTable()
                    .sound(SoundType.METAL).pushReaction(PushReaction.BLOCK));
    public static final DeferredBlock<BlockFillerBlock> BLOCK_FILLER = BLOCKS.registerBlock("block_filler",
            BlockFillerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<LineBuilderBlock> LINE_BUILDER = BLOCKS.registerBlock("line_builder",
            LineBuilderBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<LampBlock> LAMP = BLOCKS.registerBlock("lamp", LampBlock::new,
            p -> of(p, ShaftMaterial.STEEL).sound(SoundType.GLASS));
    public static final DeferredBlock<BorerBlock> BORER = BLOCKS.registerBlock("borer", BorerBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SonicBorerBlock> SONIC_BORER = BLOCKS.registerBlock("sonic_borer",
            SonicBorerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<TerraformerBlock> TERRAFORMER = BLOCKS.registerBlock("terraformer",
            TerraformerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SelfDestructBlock> SELF_DESTRUCT = BLOCKS.registerBlock("self_destruct",
            SelfDestructBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SmokeDetectorBlock> SMOKE_DETECTOR = BLOCKS.registerBlock("smoke_detector",
            SmokeDetectorBlock::new, p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<ParticleEmitterBlock> PARTICLE_EMITTER = BLOCKS.registerBlock(
            "particle_emitter", ParticleEmitterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<FireworkMachineBlock> FIREWORK_MACHINE = BLOCKS.registerBlock(
            "firework_machine", FireworkMachineBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<MusicBoxBlock> MUSIC_BOX = BLOCKS.registerBlock("music_box",
            MusicBoxBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<DisplayBlock> DISPLAY = BLOCKS.registerBlock("display", DisplayBlock::new,
            p -> of(p, ShaftMaterial.STEEL).lightLevel(s -> 15));
    public static final DeferredBlock<ProjectorBlock> PROJECTOR = BLOCKS.registerBlock("projector",
            ProjectorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PlayerDetectorBlock> PLAYER_DETECTOR = BLOCKS.registerBlock(
            "player_detector", PlayerDetectorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CctvBlock> CCTV = BLOCKS.registerBlock("cctv", CctvBlock::new,
            p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<SpyCamBlock> SPY_CAM = BLOCKS.registerBlock("spy_cam", SpyCamBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ScreenBlock> SCREEN = BLOCKS.registerBlock("screen", ScreenBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CaveScannerBlock> CAVE_SCANNER = BLOCKS.registerBlock("cave_scanner",
            CaveScannerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<GprBlock> GPR = BLOCKS.registerBlock("gpr", GprBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<MobRadarBlock> MOB_RADAR = BLOCKS.registerBlock("mob_radar",
            MobRadarBlock::new, p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<LandmineBlock> LANDMINE = BLOCKS.registerBlock("landmine",
            LandmineBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<AirGunBlock> AIR_GUN = BLOCKS.registerBlock("air_gun", AirGunBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<DomeBlock> FORCE_FIELD = BLOCKS.registerBlock("force_field",
            p -> new DomeBlock(p, false), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<DomeBlock> CONTAINMENT = BLOCKS.registerBlock("containment",
            p -> new DomeBlock(p, true), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<ArrowGunBlock> ARROW_GUN = BLOCKS.registerBlock("arrow_gun", ArrowGunBlock::new,
            p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<LaunchCannonBlock> TNT_CANNON = BLOCKS.registerBlock("tnt_cannon",
            p -> new LaunchCannonBlock(p, false), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<LaunchCannonBlock> BLOCK_CANNON = BLOCKS.registerBlock("block_cannon",
            p -> new LaunchCannonBlock(p, true), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<HeatRayBlock> HEAT_RAY = BLOCKS.registerBlock("heat_ray",
            HeatRayBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<TurretBlock> LASER_GUN = BLOCKS.registerBlock("laser_gun",
            p -> new TurretBlock(p, Turret.LASER), p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<TurretBlock> GATLING_GUN = BLOCKS.registerBlock("gatling_gun",
            p -> new TurretBlock(p, Turret.GATLING), p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<TurretBlock> FREEZE_GUN = BLOCKS.registerBlock("freeze_gun",
            p -> new TurretBlock(p, Turret.FREEZE), p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<TurretBlock> ANTI_AIRCRAFT_GUN = BLOCKS.registerBlock("anti_aircraft_gun",
            p -> new TurretBlock(p, Turret.ANTI_AIRCRAFT), p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<TurretBlock> RAILGUN = BLOCKS.registerBlock("railgun",
            p -> new TurretBlock(p, Turret.RAILGUN), p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<SonicWeaponBlock> SONIC_WEAPON = BLOCKS.registerBlock("sonic_weapon",
            SonicWeaponBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<VanDeGraaffBlock> VAN_DE_GRAAFF = BLOCKS.registerBlock("van_de_graaff",
            VanDeGraaffBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EmpBlock> EMP = BLOCKS.registerBlock("emp", EmpBlock::new,
            p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<TurretBlock> FLAME_TURRET = BLOCKS.registerBlock("flame_turret",
            p -> new TurretBlock(p, Turret.FLAME), p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<ReservoirBlock> RESERVOIR = BLOCKS.registerBlock("reservoir",
            ReservoirBlock::new, p -> of(p, ShaftMaterial.STEEL).noOcclusion());
    public static final DeferredBlock<DryingBedBlock> DRYING_BED = BLOCKS.registerBlock("drying_bed",
            DryingBedBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<DynamometerBlock> DYNAMOMETER =
            BLOCKS.registerBlock("dynamometer", DynamometerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<BusControllerBlock> BUS_CONTROLLER =
            BLOCKS.registerBlock("bus_controller", BusControllerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<PowerBusBlock> POWER_BUS =
            BLOCKS.registerBlock("power_bus", PowerBusBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CvtBlock> CVT =
            BLOCKS.registerBlock("cvt", CvtBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<HighRatioGearboxBlock> HIGH_RATIO_GEARBOX = BLOCKS.registerBlock(
            "high_ratio_gearbox", HighRatioGearboxBlock::new, p -> of(p, ShaftMaterial.BEDROCK));
    public static final DeferredBlock<DistributionClutchBlock> DISTRIBUTION_CLUTCH = BLOCKS.registerBlock(
            "distribution_clutch", DistributionClutchBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SelectorClutchBlock> SELECTOR_CLUTCH =
            BLOCKS.registerBlock("selector_clutch", SelectorClutchBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SplitterBlock> SPLITTER =
            BLOCKS.registerBlock("splitter", SplitterBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> DC_ENGINE =
            BLOCKS.registerBlock("dc_engine", p -> new EngineBlock(p, EngineType.DC), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> WIND_ENGINE = BLOCKS.registerBlock("wind_engine",
            p -> new EngineBlock(p, EngineType.WIND), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> STEAM_ENGINE = BLOCKS.registerBlock("steam_engine",
            p -> new EngineBlock(p, EngineType.STEAM), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> AC_ENGINE = BLOCKS.registerBlock("ac_engine",
            p -> new EngineBlock(p, EngineType.AC), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> HYDROKINETIC_ENGINE = BLOCKS.registerBlock("hydrokinetic_engine",
            p -> new EngineBlock(p, EngineType.HYDROKINETIC), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> GASOLINE_ENGINE = BLOCKS.registerBlock("gasoline_engine",
            p -> new EngineBlock(p, EngineType.GASOLINE), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> PERFORMANCE_ENGINE = BLOCKS.registerBlock("performance_engine",
            p -> new EngineBlock(p, EngineType.PERFORMANCE), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> MICROTURBINE = BLOCKS.registerBlock("microturbine",
            p -> new EngineBlock(p, EngineType.MICROTURBINE), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<EngineBlock> GAS_TURBINE = BLOCKS.registerBlock("gas_turbine",
            p -> new EngineBlock(p, EngineType.GAS_TURBINE), p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<MagnetostaticEngineBlock> MAGNETOSTATIC_ENGINE = BLOCKS.registerBlock(
            "magnetostatic_engine", MagnetostaticEngineBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<DynamoBlock> DYNAMO =
            BLOCKS.registerBlock("dynamo", DynamoBlock::new, p -> of(p, ShaftMaterial.STEEL));

    public static final DeferredBlock<FluidPipeBlock> PIPE = BLOCKS.registerBlock("pipe",
            p -> new FluidPipeBlock(p, PipeKind.PIPE), p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL)
                    .strength(2.0F, 6.0F).noOcclusion());
    public static final DeferredBlock<FluidPipeBlock> FUEL_LINE = BLOCKS.registerBlock("fuel_line",
            p -> new FluidPipeBlock(p, PipeKind.FUEL_LINE), p -> p.mapColor(MapColor.COLOR_BLACK)
                    .sound(SoundType.STONE).strength(2.0F, 30.0F).noOcclusion());
    public static final DeferredBlock<FluidPipeBlock> HOSE = BLOCKS.registerBlock("hose",
            p -> new FluidPipeBlock(p, PipeKind.HOSE), p -> p.mapColor(MapColor.WOOD).sound(SoundType.WOOD)
                    .strength(1.0F).ignitedByLava().noOcclusion());
    public static final DeferredBlock<FluidPipeBlock> BEDROCK_PIPE = BLOCKS.registerBlock("bedrock_pipe",
            p -> new FluidPipeBlock(p, PipeKind.BEDROCK), p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL)
                    .strength(30.0F, 3_600_000.0F).requiresCorrectToolForDrops().noOcclusion());
    public static final DeferredBlock<FluidPipeBlock> VALVE_PIPE = fitting("valve_pipe", PipeKind.VALVE);
    public static final DeferredBlock<FluidPipeBlock> BYPASS_PIPE = fitting("bypass_pipe", PipeKind.BYPASS);
    public static final DeferredBlock<FluidPipeBlock> SEPARATOR_PIPE = fitting("separator_pipe", PipeKind.SEPARATOR);
    public static final DeferredBlock<FluidPipeBlock> SUCTION_PIPE = fitting("suction_pipe", PipeKind.SUCTION);
    public static final List<DeferredBlock<FluidPipeBlock>> PIPES = List.of(PIPE, FUEL_LINE, HOSE, BEDROCK_PIPE,
            VALVE_PIPE, BYPASS_PIPE, SEPARATOR_PIPE, SUCTION_PIPE);

    public static final DeferredBlock<EngineControlUnitBlock> ENGINE_CONTROL_UNIT = BLOCKS.registerBlock(
            "engine_control_unit", EngineControlUnitBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<SolarTowerBlock> SOLAR_TOWER = BLOCKS.registerBlock("solar_tower",
            SolarTowerBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<MirrorBlock> SOLAR_MIRROR = BLOCKS.registerBlock("solar_mirror",
            MirrorBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CoolingFinBlock> COOLING_FIN = BLOCKS.registerBlock("cooling_fin",
            CoolingFinBlock::new, p -> of(p, ShaftMaterial.STEEL));
    public static final DeferredBlock<CanolaBlock> CANOLA = BLOCKS.registerBlock("canola", CanolaBlock::new,
            p -> p.mapColor(MapColor.PLANT).noCollision().instabreak().sound(SoundType.CROP)
                    .pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<BenchBlock> ENGINEERING_BENCH = BLOCKS.registerBlock("engineering_bench",
            BenchBlock::new, p -> p.mapColor(MapColor.METAL).strength(3.0F).requiresCorrectToolForDrops());
    public static final DeferredBlock<FoundryBlock> FOUNDRY = BLOCKS.registerBlock("foundry", FoundryBlock::new,
            p -> p.mapColor(MapColor.STONE).strength(3.5F).requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(FoundryBlock.LIT) ? 13 : 0));

    public static final DeferredBlock<Block> STEEL_BLOCK = BLOCKS.registerSimpleBlock("steel_block",
            p -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(5.0F, 6.0F).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> COKE_BLOCK = BLOCKS.registerSimpleBlock("coke_block",
            p -> p.mapColor(MapColor.COLOR_BLACK).sound(SoundType.STONE).strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> ANTHRACITE_BLOCK = BLOCKS.registerSimpleBlock("anthracite_block",
            p -> p.mapColor(MapColor.COLOR_BLACK).sound(SoundType.STONE).strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> LONSDALEITE_BLOCK = BLOCKS.registerSimpleBlock("lonsdaleite_block",
            p -> p.mapColor(MapColor.SNOW).sound(SoundType.METAL).strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BEDROCK_ALLOY_BLOCK = BLOCKS.registerSimpleBlock("bedrock_alloy_block",
            p -> p.mapColor(MapColor.STONE).sound(SoundType.METAL).strength(25.0F, 1200.0F)
                    .requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> BLAST_SHIELDING = BLOCKS.registerSimpleBlock("blast_shielding",
            p -> p.mapColor(MapColor.COLOR_GRAY).sound(SoundType.METAL).strength(25.0F, 3600.0F)
                    .requiresCorrectToolForDrops());

    /** Plain blocks that hold or are made of materials. */
    public static final List<DeferredBlock<Block>> STORAGE = List.of(STEEL_BLOCK, COKE_BLOCK, ANTHRACITE_BLOCK,
            LONSDALEITE_BLOCK, BEDROCK_ALLOY_BLOCK, BLAST_SHIELDING);

    private TorsionBlocks() {
    }

    private static <B extends Block> Map<ShaftMaterial, DeferredBlock<B>> perMaterial(String kind,
            BiFunction<Properties, ShaftMaterial, B> factory) {
        Map<ShaftMaterial, DeferredBlock<B>> map = new EnumMap<>(ShaftMaterial.class);
        for (ShaftMaterial m : ShaftMaterial.values()) {
            map.put(m, BLOCKS.registerBlock(m.getSerializedName() + "_" + kind, p -> factory.apply(p, m),
                    p -> of(p, m)));
        }
        return Collections.unmodifiableMap(map);
    }

    private static Map<FlywheelMaterial, DeferredBlock<FlywheelBlock>> flywheels() {
        Map<FlywheelMaterial, DeferredBlock<FlywheelBlock>> map = new EnumMap<>(FlywheelMaterial.class);
        for (FlywheelMaterial m : FlywheelMaterial.values()) {
            map.put(m, BLOCKS.registerBlock(m.getSerializedName() + "_flywheel", p -> new FlywheelBlock(p, m),
                    p -> of(p, m == FlywheelMaterial.WOOD ? ShaftMaterial.WOOD : ShaftMaterial.STEEL)));
        }
        return Collections.unmodifiableMap(map);
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    private static DeferredBlock<FluidPipeBlock> fitting(String name, PipeKind kind) {
        return BLOCKS.registerBlock(name, p -> new FluidPipeBlock(p, kind), p -> p.mapColor(MapColor.METAL)
                .sound(SoundType.METAL).strength(2.0F, 6.0F).noOcclusion());
    }

    private static Properties of(Properties p, ShaftMaterial m) {
        p.noOcclusion();
        return switch (m) {
            case WOOD -> p.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.0F).ignitedByLava();
            case STONE -> p.mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1.5F, 6.0F)
                    .requiresCorrectToolForDrops();
            case STEEL, TUNGSTEN -> p.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops();
            case DIAMOND -> p.mapColor(MapColor.DIAMOND).sound(SoundType.METAL).strength(5.0F, 6.0F)
                    .requiresCorrectToolForDrops();
            case BEDROCK -> p.mapColor(MapColor.STONE).sound(SoundType.STONE).strength(25.0F, 1200.0F)
                    .requiresCorrectToolForDrops();
        };
    }
}
