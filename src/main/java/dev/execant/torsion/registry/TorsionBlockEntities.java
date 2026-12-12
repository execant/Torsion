/*
 * Block entity type registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.Collection;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.bench.BenchBlockEntity;
import dev.execant.torsion.convert.DynamoBlockEntity;
import dev.execant.torsion.convert.MagnetostaticEngineBlockEntity;
import dev.execant.torsion.decor.DecorativeTankBlockEntity;
import dev.execant.torsion.decor.DisplayBlockEntity;
import dev.execant.torsion.decor.FireworkMachineBlockEntity;
import dev.execant.torsion.decor.MusicBoxBlockEntity;
import dev.execant.torsion.decor.ParticleEmitterBlockEntity;
import dev.execant.torsion.decor.ProjectorBlockEntity;
import dev.execant.torsion.defence.AirGunBlockEntity;
import dev.execant.torsion.defence.AntiAircraftGunBlockEntity;
import dev.execant.torsion.defence.ArrowGunBlockEntity;
import dev.execant.torsion.defence.BlockCannonBlockEntity;
import dev.execant.torsion.defence.ContainmentBlockEntity;
import dev.execant.torsion.defence.EmpBlockEntity;
import dev.execant.torsion.defence.FlameTurretBlockEntity;
import dev.execant.torsion.defence.ForceFieldBlockEntity;
import dev.execant.torsion.defence.FreezeGunBlockEntity;
import dev.execant.torsion.defence.GatlingGunBlockEntity;
import dev.execant.torsion.defence.HeatRayBlockEntity;
import dev.execant.torsion.defence.LandmineBlockEntity;
import dev.execant.torsion.defence.LaserGunBlockEntity;
import dev.execant.torsion.defence.RailgunBlockEntity;
import dev.execant.torsion.defence.SelfDestructBlockEntity;
import dev.execant.torsion.defence.SonicWeaponBlockEntity;
import dev.execant.torsion.defence.TntCannonBlockEntity;
import dev.execant.torsion.defence.VanDeGraaffBlockEntity;
import dev.execant.torsion.engine.AcEngineBlockEntity;
import dev.execant.torsion.engine.DcEngineBlockEntity;
import dev.execant.torsion.engine.EngineControlUnitBlockEntity;
import dev.execant.torsion.engine.GasEngineBlockEntity;
import dev.execant.torsion.engine.GasTurbineBlockEntity;
import dev.execant.torsion.engine.HydroEngineBlockEntity;
import dev.execant.torsion.engine.PerformanceEngineBlockEntity;
import dev.execant.torsion.engine.SteamEngineBlockEntity;
import dev.execant.torsion.engine.TurbineBlockEntity;
import dev.execant.torsion.engine.WindEngineBlockEntity;
import dev.execant.torsion.farming.ComposterBlockEntity;
import dev.execant.torsion.farming.DefoliatorBlockEntity;
import dev.execant.torsion.farming.FanBlockEntity;
import dev.execant.torsion.farming.FertilizerBlockEntity;
import dev.execant.torsion.farming.HydratorBlockEntity;
import dev.execant.torsion.farming.LawnSprinklerBlockEntity;
import dev.execant.torsion.farming.SprinklerBlockEntity;
import dev.execant.torsion.farming.WoodcutterBlockEntity;
import dev.execant.torsion.foundry.FoundryBlockEntity;
import dev.execant.torsion.logistics.ItemCannonBlockEntity;
import dev.execant.torsion.logistics.ItemFilterBlockEntity;
import dev.execant.torsion.logistics.ItemPumpBlockEntity;
import dev.execant.torsion.logistics.RefresherBlockEntity;
import dev.execant.torsion.logistics.ScalableChestBlockEntity;
import dev.execant.torsion.logistics.SortingBlockEntity;
import dev.execant.torsion.logistics.VacuumBlockEntity;
import dev.execant.torsion.machine.CoolingFinBlockEntity;
import dev.execant.torsion.piping.BucketFillerBlockEntity;
import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.PipePumpBlockEntity;
import dev.execant.torsion.piping.PumpBlockEntity;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.piping.SpillerBlockEntity;
import dev.execant.torsion.piping.SpillwayBlockEntity;
import dev.execant.torsion.processing.AggregatorBlockEntity;
import dev.execant.torsion.processing.AutoCrafterBlockEntity;
import dev.execant.torsion.processing.BigFurnaceBlockEntity;
import dev.execant.torsion.processing.CentrifugeBlockEntity;
import dev.execant.torsion.processing.CompactorBlockEntity;
import dev.execant.torsion.processing.CrystallizerBlockEntity;
import dev.execant.torsion.processing.DropProcessorBlockEntity;
import dev.execant.torsion.processing.DryingBedBlockEntity;
import dev.execant.torsion.processing.ExtractorBlockEntity;
import dev.execant.torsion.processing.GrindstoneBlockEntity;
import dev.execant.torsion.processing.RefrigeratorBlockEntity;
import dev.execant.torsion.processing.FermenterBlockEntity;
import dev.execant.torsion.processing.FractionatorBlockEntity;
import dev.execant.torsion.processing.FrictionHeaterBlockEntity;
import dev.execant.torsion.processing.GrinderBlockEntity;
import dev.execant.torsion.processing.HeaterBlockEntity;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.processing.ObsidianMakerBlockEntity;
import dev.execant.torsion.processing.PulseJetFurnaceBlockEntity;
import dev.execant.torsion.processing.RockMelterBlockEntity;
import dev.execant.torsion.processing.WetterBlockEntity;
import dev.execant.torsion.solar.MirrorBlockEntity;
import dev.execant.torsion.solar.SolarTowerBlockEntity;
import dev.execant.torsion.surveying.CaveScannerBlockEntity;
import dev.execant.torsion.surveying.CctvBlockEntity;
import dev.execant.torsion.surveying.GprBlockEntity;
import dev.execant.torsion.surveying.MobRadarBlockEntity;
import dev.execant.torsion.surveying.PlayerDetectorBlockEntity;
import dev.execant.torsion.surveying.ScreenBlockEntity;
import dev.execant.torsion.surveying.SmokeDetectorBlockEntity;
import dev.execant.torsion.surveying.SpyCamBlockEntity;
import dev.execant.torsion.transmission.AccumulatorBlockEntity;
import dev.execant.torsion.transmission.BevelGearBlockEntity;
import dev.execant.torsion.transmission.BusControllerBlockEntity;
import dev.execant.torsion.transmission.ClutchBlockEntity;
import dev.execant.torsion.transmission.CrossShaftBlockEntity;
import dev.execant.torsion.transmission.CvtBlockEntity;
import dev.execant.torsion.transmission.DistributionClutchBlockEntity;
import dev.execant.torsion.transmission.DynamometerBlockEntity;
import dev.execant.torsion.transmission.FlywheelBlockEntity;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.HighRatioGearboxBlockEntity;
import dev.execant.torsion.transmission.PowerBusBlockEntity;
import dev.execant.torsion.transmission.PulleyBlockEntity;
import dev.execant.torsion.transmission.SelectorClutchBlockEntity;
import dev.execant.torsion.transmission.ShaftBlockEntity;
import dev.execant.torsion.transmission.SplitterBlockEntity;
import dev.execant.torsion.transmission.WinderBlockEntity;
import dev.execant.torsion.transmission.WormGearboxBlockEntity;
import dev.execant.torsion.world.AerosolizerBlockEntity;
import dev.execant.torsion.world.AreaIgniterBlockEntity;
import dev.execant.torsion.world.AutoBreederBlockEntity;
import dev.execant.torsion.world.BaitBoxBlockEntity;
import dev.execant.torsion.world.BeamMirrorBlockEntity;
import dev.execant.torsion.world.BedrockBreakerBlockEntity;
import dev.execant.torsion.world.BlockFillerBlockEntity;
import dev.execant.torsion.world.BorerBlockEntity;
import dev.execant.torsion.world.ChunkLoaderBlockEntity;
import dev.execant.torsion.world.FloodlightBlockEntity;
import dev.execant.torsion.world.LampBlockEntity;
import dev.execant.torsion.world.LightBridgeBlockEntity;
import dev.execant.torsion.world.LineBuilderBlockEntity;
import dev.execant.torsion.world.MobHarvesterBlockEntity;
import dev.execant.torsion.world.PileDriverBlockEntity;
import dev.execant.torsion.world.SonicBorerBlockEntity;
import dev.execant.torsion.world.SpawnerControllerBlockEntity;
import dev.execant.torsion.world.TerraformerBlockEntity;
import dev.execant.torsion.world.WeatherControllerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Torsion.MODID);

    public static final Supplier<BlockEntityType<ShaftBlockEntity>> SHAFT = BLOCK_ENTITIES.register("shaft",
            () -> new BlockEntityType<>(ShaftBlockEntity::new, blocks(TorsionBlocks.SHAFTS.values())));
    public static final Supplier<BlockEntityType<CrossShaftBlockEntity>> CROSS_SHAFT =
            BLOCK_ENTITIES.register("cross_shaft",
                    () -> new BlockEntityType<>(CrossShaftBlockEntity::new, TorsionBlocks.CROSS_SHAFT.get()));
    public static final Supplier<BlockEntityType<FluidPipeBlockEntity>> PIPE = BLOCK_ENTITIES.register("pipe",
            () -> new BlockEntityType<>(FluidPipeBlockEntity::new, blocks(TorsionBlocks.PIPES)));
    public static final Supplier<BlockEntityType<GearboxBlockEntity>> GEARBOX = BLOCK_ENTITIES.register("gearbox",
            () -> new BlockEntityType<>(GearboxBlockEntity::new, blocks(TorsionBlocks.GEARBOXES.values())));
    public static final Supplier<BlockEntityType<FlywheelBlockEntity>> FLYWHEEL = BLOCK_ENTITIES.register("flywheel",
            () -> new BlockEntityType<>(FlywheelBlockEntity::new, blocks(TorsionBlocks.FLYWHEELS.values())));
    public static final Supplier<BlockEntityType<WormGearboxBlockEntity>> WORM_GEARBOX = BLOCK_ENTITIES.register(
            "worm_gearbox",
            () -> new BlockEntityType<>(WormGearboxBlockEntity::new, TorsionBlocks.WORM_GEARBOX.get()));
    public static final Supplier<BlockEntityType<AccumulatorBlockEntity>> ACCUMULATOR = BLOCK_ENTITIES.register(
            "spring_accumulator", () -> new BlockEntityType<>(AccumulatorBlockEntity::new,
                    TorsionBlocks.ACCUMULATOR.get(), TorsionBlocks.BEDROCK_ACCUMULATOR.get()));
    public static final Supplier<BlockEntityType<PulleyBlockEntity>> PULLEY = BLOCK_ENTITIES.register("pulley",
            () -> new BlockEntityType<>(PulleyBlockEntity::new, TorsionBlocks.PULLEY.get(),
                    TorsionBlocks.SPROCKET.get(), TorsionBlocks.TAKEOFF_PULLEY.get()));
    public static final Supplier<BlockEntityType<WinderBlockEntity>> WINDER = BLOCK_ENTITIES.register("coil_winder",
            () -> new BlockEntityType<>(WinderBlockEntity::new, TorsionBlocks.WINDER.get()));
    public static final Supplier<BlockEntityType<GrinderBlockEntity>> GRINDER = BLOCK_ENTITIES.register(
            "grinder", () -> new BlockEntityType<>(GrinderBlockEntity::new, TorsionBlocks.GRINDER.get()));
    public static final Supplier<BlockEntityType<FractionatorBlockEntity>> FRACTIONATOR =
            BLOCK_ENTITIES.register("fractionator",
                    () -> new BlockEntityType<>(FractionatorBlockEntity::new, TorsionBlocks.FRACTIONATOR.get()));
    public static final Supplier<BlockEntityType<FermenterBlockEntity>> FERMENTER = BLOCK_ENTITIES.register(
            "fermenter", () -> new BlockEntityType<>(FermenterBlockEntity::new, TorsionBlocks.FERMENTER.get()));
    public static final Supplier<BlockEntityType<EngineControlUnitBlockEntity>> ENGINE_CONTROL_UNIT =
            BLOCK_ENTITIES.register("engine_control_unit", () -> new BlockEntityType<>(
                    EngineControlUnitBlockEntity::new, TorsionBlocks.ENGINE_CONTROL_UNIT.get()));
    public static final Supplier<BlockEntityType<SolarTowerBlockEntity>> SOLAR_TOWER = BLOCK_ENTITIES.register(
            "solar_tower", () -> new BlockEntityType<>(SolarTowerBlockEntity::new, TorsionBlocks.SOLAR_TOWER.get()));
    public static final Supplier<BlockEntityType<MirrorBlockEntity>> MIRROR = BLOCK_ENTITIES.register(
            "solar_mirror", () -> new BlockEntityType<>(MirrorBlockEntity::new, TorsionBlocks.SOLAR_MIRROR.get()));
    public static final Supplier<BlockEntityType<CoolingFinBlockEntity>> COOLING_FIN = BLOCK_ENTITIES.register(
            "cooling_fin", () -> new BlockEntityType<>(CoolingFinBlockEntity::new, TorsionBlocks.COOLING_FIN.get()));
    public static final Supplier<BlockEntityType<ExtractorBlockEntity>> EXTRACTOR = BLOCK_ENTITIES.register(
            "extractor", () -> new BlockEntityType<>(ExtractorBlockEntity::new, TorsionBlocks.EXTRACTOR.get()));
    public static final Supplier<BlockEntityType<PulseJetFurnaceBlockEntity>> PULSE_JET_FURNACE =
            BLOCK_ENTITIES.register("pulse_jet_furnace", () -> new BlockEntityType<>(PulseJetFurnaceBlockEntity::new,
                    TorsionBlocks.PULSE_JET_FURNACE.get()));
    public static final Supplier<BlockEntityType<CentrifugeBlockEntity>> CENTRIFUGE = BLOCK_ENTITIES.register(
            "centrifuge", () -> new BlockEntityType<>(CentrifugeBlockEntity::new, TorsionBlocks.CENTRIFUGE.get()));
    public static final Supplier<BlockEntityType<CompactorBlockEntity>> COMPACTOR = BLOCK_ENTITIES.register(
            "compactor", () -> new BlockEntityType<>(CompactorBlockEntity::new, TorsionBlocks.COMPACTOR.get()));
    public static final Supplier<BlockEntityType<FrictionHeaterBlockEntity>> FRICTION_HEATER =
            BLOCK_ENTITIES.register("friction_heater", () -> new BlockEntityType<>(FrictionHeaterBlockEntity::new,
                    TorsionBlocks.FRICTION_HEATER.get()));
    public static final Supplier<BlockEntityType<ObsidianMakerBlockEntity>> OBSIDIAN_MAKER =
            BLOCK_ENTITIES.register("obsidian_maker", () -> new BlockEntityType<>(ObsidianMakerBlockEntity::new,
                    TorsionBlocks.OBSIDIAN_MAKER.get()));
    public static final Supplier<BlockEntityType<RockMelterBlockEntity>> ROCK_MELTER = BLOCK_ENTITIES.register(
            "rock_melter", () -> new BlockEntityType<>(RockMelterBlockEntity::new, TorsionBlocks.ROCK_MELTER.get()));
    public static final Supplier<BlockEntityType<HeaterBlockEntity>> HEATER = BLOCK_ENTITIES.register(
            "heater", () -> new BlockEntityType<>(HeaterBlockEntity::new, TorsionBlocks.HEATER.get()));
    public static final Supplier<BlockEntityType<CrystallizerBlockEntity>> CRYSTALLIZER =
            BLOCK_ENTITIES.register("crystallizer", () -> new BlockEntityType<>(CrystallizerBlockEntity::new,
                    TorsionBlocks.CRYSTALLIZER.get()));
    public static final Supplier<BlockEntityType<ComposterBlockEntity>> COMPOSTER = BLOCK_ENTITIES.register(
            "composter", () -> new BlockEntityType<>(ComposterBlockEntity::new, TorsionBlocks.COMPOSTER.get()));
    public static final Supplier<BlockEntityType<GrindstoneBlockEntity>> GRINDSTONE = BLOCK_ENTITIES.register(
            "grindstone", () -> new BlockEntityType<>(GrindstoneBlockEntity::new, TorsionBlocks.GRINDSTONE.get()));
    public static final Supplier<BlockEntityType<RefrigeratorBlockEntity>> REFRIGERATOR = BLOCK_ENTITIES.register(
            "refrigerator",
            () -> new BlockEntityType<>(RefrigeratorBlockEntity::new, TorsionBlocks.REFRIGERATOR.get()));
    public static final Supplier<BlockEntityType<AggregatorBlockEntity>> AGGREGATOR = BLOCK_ENTITIES.register(
            "aggregator", () -> new BlockEntityType<>(AggregatorBlockEntity::new, TorsionBlocks.AGGREGATOR.get()));
    public static final Supplier<BlockEntityType<WetterBlockEntity>> WETTER = BLOCK_ENTITIES.register(
            "wetter", () -> new BlockEntityType<>(WetterBlockEntity::new, TorsionBlocks.WETTER.get()));
    public static final Supplier<BlockEntityType<BigFurnaceBlockEntity>> BIG_FURNACE = BLOCK_ENTITIES.register(
            "lava_furnace", () -> new BlockEntityType<>(BigFurnaceBlockEntity::new, TorsionBlocks.BIG_FURNACE.get()));
    public static final Supplier<BlockEntityType<DropProcessorBlockEntity>> DROP_PROCESSOR =
            BLOCK_ENTITIES.register("drop_processor",
                    () -> new BlockEntityType<>(DropProcessorBlockEntity::new, TorsionBlocks.DROP_PROCESSOR.get()));
    public static final Supplier<BlockEntityType<PumpBlockEntity>> PUMP = BLOCK_ENTITIES.register("pump",
            () -> new BlockEntityType<>(PumpBlockEntity::new, TorsionBlocks.PUMP.get()));
    public static final Supplier<BlockEntityType<PipePumpBlockEntity>> PIPE_PUMP = BLOCK_ENTITIES.register(
            "pipe_pump", () -> new BlockEntityType<>(PipePumpBlockEntity::new, TorsionBlocks.PIPE_PUMP.get()));
    public static final Supplier<BlockEntityType<BucketFillerBlockEntity>> BUCKET_FILLER = BLOCK_ENTITIES.register(
            "bucket_filler",
            () -> new BlockEntityType<>(BucketFillerBlockEntity::new, TorsionBlocks.BUCKET_FILLER.get()));
    public static final Supplier<BlockEntityType<FillingStationBlockEntity>> FILLING_STATION = BLOCK_ENTITIES.register(
            "filling_station",
            () -> new BlockEntityType<>(FillingStationBlockEntity::new, TorsionBlocks.FILLING_STATION.get()));
    public static final Supplier<BlockEntityType<SpillerBlockEntity>> SPILLER = BLOCK_ENTITIES.register(
            "spiller", () -> new BlockEntityType<>(SpillerBlockEntity::new, TorsionBlocks.SPILLER.get()));
    public static final Supplier<BlockEntityType<SpillwayBlockEntity>> SPILLWAY = BLOCK_ENTITIES.register(
            "spillway", () -> new BlockEntityType<>(SpillwayBlockEntity::new, TorsionBlocks.SPILLWAY.get()));
    public static final Supplier<BlockEntityType<SortingBlockEntity>> SORTING = BLOCK_ENTITIES.register(
            "sorting_machine", () -> new BlockEntityType<>(SortingBlockEntity::new, TorsionBlocks.SORTING.get()));
    public static final Supplier<BlockEntityType<ItemFilterBlockEntity>> ITEM_FILTER = BLOCK_ENTITIES.register(
            "item_filter", () -> new BlockEntityType<>(ItemFilterBlockEntity::new, TorsionBlocks.ITEM_FILTER.get()));
    public static final Supplier<BlockEntityType<AutoCrafterBlockEntity>> AUTO_CRAFTER = BLOCK_ENTITIES.register(
            "auto_crafter", () -> new BlockEntityType<>(AutoCrafterBlockEntity::new, TorsionBlocks.AUTO_CRAFTER.get()));
    public static final Supplier<BlockEntityType<VacuumBlockEntity>> VACUUM = BLOCK_ENTITIES.register(
            "vacuum", () -> new BlockEntityType<>(VacuumBlockEntity::new, TorsionBlocks.VACUUM.get()));
    public static final Supplier<BlockEntityType<ItemCannonBlockEntity>> ITEM_CANNON = BLOCK_ENTITIES.register(
            "item_cannon", () -> new BlockEntityType<>(ItemCannonBlockEntity::new, TorsionBlocks.ITEM_CANNON.get()));
    public static final Supplier<BlockEntityType<ScalableChestBlockEntity>> SCALABLE_CHEST =
            BLOCK_ENTITIES.register("scalable_chest",
                    () -> new BlockEntityType<>(ScalableChestBlockEntity::new, TorsionBlocks.SCALABLE_CHEST.get()));
    public static final Supplier<BlockEntityType<RefresherBlockEntity>> ITEM_REFRESHER =
            BLOCK_ENTITIES.register("item_refresher",
                    () -> new BlockEntityType<>(RefresherBlockEntity::new, TorsionBlocks.ITEM_REFRESHER.get()));
    public static final Supplier<BlockEntityType<FanBlockEntity>> FAN = BLOCK_ENTITIES.register(
            "fan", () -> new BlockEntityType<>(FanBlockEntity::new, TorsionBlocks.FAN.get()));
    public static final Supplier<BlockEntityType<SprinklerBlockEntity>> SPRINKLER = BLOCK_ENTITIES.register(
            "sprinkler", () -> new BlockEntityType<>(SprinklerBlockEntity::new, TorsionBlocks.SPRINKLER.get()));
    public static final Supplier<BlockEntityType<LawnSprinklerBlockEntity>> LAWN_SPRINKLER =
            BLOCK_ENTITIES.register("lawn_sprinkler",
                    () -> new BlockEntityType<>(LawnSprinklerBlockEntity::new, TorsionBlocks.LAWN_SPRINKLER.get()));
    public static final Supplier<BlockEntityType<HydratorBlockEntity>> HYDRATOR = BLOCK_ENTITIES.register(
            "hydrator", () -> new BlockEntityType<>(HydratorBlockEntity::new, TorsionBlocks.HYDRATOR.get()));
    public static final Supplier<BlockEntityType<FertilizerBlockEntity>> FERTILIZER = BLOCK_ENTITIES.register(
            "fertilizer", () -> new BlockEntityType<>(FertilizerBlockEntity::new, TorsionBlocks.FERTILIZER.get()));
    public static final Supplier<BlockEntityType<WoodcutterBlockEntity>> WOODCUTTER = BLOCK_ENTITIES.register(
            "woodcutter", () -> new BlockEntityType<>(WoodcutterBlockEntity::new, TorsionBlocks.WOODCUTTER.get()));
    public static final Supplier<BlockEntityType<DefoliatorBlockEntity>> DEFOLIATOR = BLOCK_ENTITIES.register(
            "defoliator", () -> new BlockEntityType<>(DefoliatorBlockEntity::new, TorsionBlocks.DEFOLIATOR.get()));
    public static final Supplier<BlockEntityType<AerosolizerBlockEntity>> AEROSOLIZER = BLOCK_ENTITIES.register(
            "aerosolizer", () -> new BlockEntityType<>(AerosolizerBlockEntity::new, TorsionBlocks.AEROSOLIZER.get()));
    public static final Supplier<BlockEntityType<MobHarvesterBlockEntity>> MOB_HARVESTER =
            BLOCK_ENTITIES.register("mob_harvester",
                    () -> new BlockEntityType<>(MobHarvesterBlockEntity::new, TorsionBlocks.MOB_HARVESTER.get()));
    public static final Supplier<BlockEntityType<AutoBreederBlockEntity>> AUTO_BREEDER =
            BLOCK_ENTITIES.register("auto_breeder",
                    () -> new BlockEntityType<>(AutoBreederBlockEntity::new, TorsionBlocks.AUTO_BREEDER.get()));
    public static final Supplier<BlockEntityType<BaitBoxBlockEntity>> BAIT_BOX = BLOCK_ENTITIES.register("bait_box",
            () -> new BlockEntityType<>(BaitBoxBlockEntity::new, TorsionBlocks.BAIT_BOX.get()));
    public static final Supplier<BlockEntityType<SpawnerControllerBlockEntity>> SPAWNER_CONTROLLER =
            BLOCK_ENTITIES.register("spawner_controller", () -> new BlockEntityType<>(
                    SpawnerControllerBlockEntity::new, TorsionBlocks.SPAWNER_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<AreaIgniterBlockEntity>> AREA_IGNITER =
            BLOCK_ENTITIES.register("area_igniter",
                    () -> new BlockEntityType<>(AreaIgniterBlockEntity::new, TorsionBlocks.AREA_IGNITER.get()));
    public static final Supplier<BlockEntityType<FloodlightBlockEntity>> FLOODLIGHT =
            BLOCK_ENTITIES.register("floodlight",
                    () -> new BlockEntityType<>(FloodlightBlockEntity::new, TorsionBlocks.FLOODLIGHT.get()));
    public static final Supplier<BlockEntityType<LightBridgeBlockEntity>> LIGHT_BRIDGE =
            BLOCK_ENTITIES.register("light_bridge",
                    () -> new BlockEntityType<>(LightBridgeBlockEntity::new, TorsionBlocks.LIGHT_BRIDGE.get()));
    public static final Supplier<BlockEntityType<BeamMirrorBlockEntity>> BEAM_MIRROR =
            BLOCK_ENTITIES.register("beam_mirror",
                    () -> new BlockEntityType<>(BeamMirrorBlockEntity::new, TorsionBlocks.BEAM_MIRROR.get()));
    public static final Supplier<BlockEntityType<WeatherControllerBlockEntity>> WEATHER_CONTROLLER =
            BLOCK_ENTITIES.register("weather_controller", () -> new BlockEntityType<>(
                    WeatherControllerBlockEntity::new, TorsionBlocks.WEATHER_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<ChunkLoaderBlockEntity>> CHUNK_LOADER =
            BLOCK_ENTITIES.register("chunk_loader",
                    () -> new BlockEntityType<>(ChunkLoaderBlockEntity::new, TorsionBlocks.CHUNK_LOADER.get()));
    public static final Supplier<BlockEntityType<ItemPumpBlockEntity>> ITEM_PUMP =
            BLOCK_ENTITIES.register("item_pump",
                    () -> new BlockEntityType<>(ItemPumpBlockEntity::new, TorsionBlocks.ITEM_PUMP.get()));
    public static final Supplier<BlockEntityType<BedrockBreakerBlockEntity>> BEDROCK_BREAKER =
            BLOCK_ENTITIES.register("bedrock_breaker", () -> new BlockEntityType<>(BedrockBreakerBlockEntity::new,
                    TorsionBlocks.BEDROCK_BREAKER.get()));
    public static final Supplier<BlockEntityType<PileDriverBlockEntity>> PILE_DRIVER =
            BLOCK_ENTITIES.register("pile_driver",
                    () -> new BlockEntityType<>(PileDriverBlockEntity::new, TorsionBlocks.PILE_DRIVER.get()));
    public static final Supplier<BlockEntityType<BlockFillerBlockEntity>> BLOCK_FILLER =
            BLOCK_ENTITIES.register("block_filler",
                    () -> new BlockEntityType<>(BlockFillerBlockEntity::new, TorsionBlocks.BLOCK_FILLER.get()));
    public static final Supplier<BlockEntityType<LineBuilderBlockEntity>> LINE_BUILDER =
            BLOCK_ENTITIES.register("line_builder",
                    () -> new BlockEntityType<>(LineBuilderBlockEntity::new, TorsionBlocks.LINE_BUILDER.get()));
    public static final Supplier<BlockEntityType<LampBlockEntity>> LAMP = BLOCK_ENTITIES.register("lamp",
            () -> new BlockEntityType<>(LampBlockEntity::new, TorsionBlocks.LAMP.get()));
    public static final Supplier<BlockEntityType<BorerBlockEntity>> BORER = BLOCK_ENTITIES.register("borer",
            () -> new BlockEntityType<>(BorerBlockEntity::new, TorsionBlocks.BORER.get()));
    public static final Supplier<BlockEntityType<SonicBorerBlockEntity>> SONIC_BORER =
            BLOCK_ENTITIES.register("sonic_borer",
                    () -> new BlockEntityType<>(SonicBorerBlockEntity::new, TorsionBlocks.SONIC_BORER.get()));
    public static final Supplier<BlockEntityType<TerraformerBlockEntity>> TERRAFORMER =
            BLOCK_ENTITIES.register("terraformer",
                    () -> new BlockEntityType<>(TerraformerBlockEntity::new, TorsionBlocks.TERRAFORMER.get()));
    public static final Supplier<BlockEntityType<SelfDestructBlockEntity>> SELF_DESTRUCT =
            BLOCK_ENTITIES.register("self_destruct",
                    () -> new BlockEntityType<>(SelfDestructBlockEntity::new, TorsionBlocks.SELF_DESTRUCT.get()));
    public static final Supplier<BlockEntityType<SmokeDetectorBlockEntity>> SMOKE_DETECTOR =
            BLOCK_ENTITIES.register("smoke_detector",
                    () -> new BlockEntityType<>(SmokeDetectorBlockEntity::new, TorsionBlocks.SMOKE_DETECTOR.get()));
    public static final Supplier<BlockEntityType<ParticleEmitterBlockEntity>> PARTICLE_EMITTER =
            BLOCK_ENTITIES.register("particle_emitter", () -> new BlockEntityType<>(ParticleEmitterBlockEntity::new,
                    TorsionBlocks.PARTICLE_EMITTER.get()));
    public static final Supplier<BlockEntityType<DecorativeTankBlockEntity>> DECORATIVE_TANK =
            BLOCK_ENTITIES.register("decorative_tank", () -> new BlockEntityType<>(DecorativeTankBlockEntity::new,
                    TorsionBlocks.DECORATIVE_TANK.get()));
    public static final Supplier<BlockEntityType<ProjectorBlockEntity>> PROJECTOR = BLOCK_ENTITIES.register(
            "projector", () -> new BlockEntityType<>(ProjectorBlockEntity::new, TorsionBlocks.PROJECTOR.get()));
    public static final Supplier<BlockEntityType<DisplayBlockEntity>> DISPLAY = BLOCK_ENTITIES.register("display",
            () -> new BlockEntityType<>(DisplayBlockEntity::new, TorsionBlocks.DISPLAY.get()));
    public static final Supplier<BlockEntityType<CctvBlockEntity>> CCTV = BLOCK_ENTITIES.register("cctv",
            () -> new BlockEntityType<>(CctvBlockEntity::new, TorsionBlocks.CCTV.get()));
    public static final Supplier<BlockEntityType<SpyCamBlockEntity>> SPY_CAM = BLOCK_ENTITIES.register("spy_cam",
            () -> new BlockEntityType<>(SpyCamBlockEntity::new, TorsionBlocks.SPY_CAM.get()));
    public static final Supplier<BlockEntityType<ScreenBlockEntity>> SCREEN = BLOCK_ENTITIES.register("screen",
            () -> new BlockEntityType<>(ScreenBlockEntity::new, TorsionBlocks.SCREEN.get()));
    public static final Supplier<BlockEntityType<CaveScannerBlockEntity>> CAVE_SCANNER = BLOCK_ENTITIES.register(
            "cave_scanner", () -> new BlockEntityType<>(CaveScannerBlockEntity::new, TorsionBlocks.CAVE_SCANNER.get()));
    public static final Supplier<BlockEntityType<GprBlockEntity>> GPR = BLOCK_ENTITIES.register("gpr",
            () -> new BlockEntityType<>(GprBlockEntity::new, TorsionBlocks.GPR.get()));
    public static final Supplier<BlockEntityType<MusicBoxBlockEntity>> MUSIC_BOX = BLOCK_ENTITIES.register(
            "music_box", () -> new BlockEntityType<>(MusicBoxBlockEntity::new, TorsionBlocks.MUSIC_BOX.get()));
    public static final Supplier<BlockEntityType<FireworkMachineBlockEntity>> FIREWORK_MACHINE =
            BLOCK_ENTITIES.register("firework_machine", () -> new BlockEntityType<>(FireworkMachineBlockEntity::new,
                    TorsionBlocks.FIREWORK_MACHINE.get()));
    public static final Supplier<BlockEntityType<PlayerDetectorBlockEntity>> PLAYER_DETECTOR =
            BLOCK_ENTITIES.register("player_detector", () -> new BlockEntityType<>(PlayerDetectorBlockEntity::new,
                    TorsionBlocks.PLAYER_DETECTOR.get()));
    public static final Supplier<BlockEntityType<MobRadarBlockEntity>> MOB_RADAR = BLOCK_ENTITIES.register(
            "mob_radar", () -> new BlockEntityType<>(MobRadarBlockEntity::new, TorsionBlocks.MOB_RADAR.get()));
    public static final Supplier<BlockEntityType<LandmineBlockEntity>> LANDMINE = BLOCK_ENTITIES.register(
            "landmine", () -> new BlockEntityType<>(LandmineBlockEntity::new, TorsionBlocks.LANDMINE.get()));
    public static final Supplier<BlockEntityType<AirGunBlockEntity>> AIR_GUN = BLOCK_ENTITIES.register("air_gun",
            () -> new BlockEntityType<>(AirGunBlockEntity::new, TorsionBlocks.AIR_GUN.get()));
    public static final Supplier<BlockEntityType<ForceFieldBlockEntity>> FORCE_FIELD = BLOCK_ENTITIES.register(
            "force_field", () -> new BlockEntityType<>(ForceFieldBlockEntity::new, TorsionBlocks.FORCE_FIELD.get()));
    public static final Supplier<BlockEntityType<ContainmentBlockEntity>> CONTAINMENT = BLOCK_ENTITIES.register(
            "containment", () -> new BlockEntityType<>(ContainmentBlockEntity::new, TorsionBlocks.CONTAINMENT.get()));
    public static final Supplier<BlockEntityType<ArrowGunBlockEntity>> ARROW_GUN = BLOCK_ENTITIES.register(
            "arrow_gun", () -> new BlockEntityType<>(ArrowGunBlockEntity::new, TorsionBlocks.ARROW_GUN.get()));
    public static final Supplier<BlockEntityType<TntCannonBlockEntity>> TNT_CANNON = BLOCK_ENTITIES.register(
            "tnt_cannon", () -> new BlockEntityType<>(TntCannonBlockEntity::new, TorsionBlocks.TNT_CANNON.get()));
    public static final Supplier<BlockEntityType<BlockCannonBlockEntity>> BLOCK_CANNON = BLOCK_ENTITIES.register(
            "block_cannon", () -> new BlockEntityType<>(BlockCannonBlockEntity::new,
                    TorsionBlocks.BLOCK_CANNON.get()));
    public static final Supplier<BlockEntityType<HeatRayBlockEntity>> HEAT_RAY = BLOCK_ENTITIES.register(
            "heat_ray", () -> new BlockEntityType<>(HeatRayBlockEntity::new, TorsionBlocks.HEAT_RAY.get()));
    public static final Supplier<BlockEntityType<LaserGunBlockEntity>> LASER_GUN = BLOCK_ENTITIES.register(
            "laser_gun", () -> new BlockEntityType<>(LaserGunBlockEntity::new, TorsionBlocks.LASER_GUN.get()));
    public static final Supplier<BlockEntityType<GatlingGunBlockEntity>> GATLING_GUN = BLOCK_ENTITIES.register(
            "gatling_gun", () -> new BlockEntityType<>(GatlingGunBlockEntity::new, TorsionBlocks.GATLING_GUN.get()));
    public static final Supplier<BlockEntityType<FreezeGunBlockEntity>> FREEZE_GUN = BLOCK_ENTITIES.register(
            "freeze_gun", () -> new BlockEntityType<>(FreezeGunBlockEntity::new, TorsionBlocks.FREEZE_GUN.get()));
    public static final Supplier<BlockEntityType<AntiAircraftGunBlockEntity>> ANTI_AIRCRAFT_GUN =
            BLOCK_ENTITIES.register("anti_aircraft_gun", () -> new BlockEntityType<>(AntiAircraftGunBlockEntity::new,
                    TorsionBlocks.ANTI_AIRCRAFT_GUN.get()));
    public static final Supplier<BlockEntityType<RailgunBlockEntity>> RAILGUN = BLOCK_ENTITIES.register(
            "railgun", () -> new BlockEntityType<>(RailgunBlockEntity::new, TorsionBlocks.RAILGUN.get()));
    public static final Supplier<BlockEntityType<SonicWeaponBlockEntity>> SONIC_WEAPON = BLOCK_ENTITIES.register(
            "sonic_weapon", () -> new BlockEntityType<>(SonicWeaponBlockEntity::new,
                    TorsionBlocks.SONIC_WEAPON.get()));
    public static final Supplier<BlockEntityType<VanDeGraaffBlockEntity>> VAN_DE_GRAAFF = BLOCK_ENTITIES.register(
            "van_de_graaff", () -> new BlockEntityType<>(VanDeGraaffBlockEntity::new,
                    TorsionBlocks.VAN_DE_GRAAFF.get()));
    public static final Supplier<BlockEntityType<EmpBlockEntity>> EMP = BLOCK_ENTITIES.register("emp",
            () -> new BlockEntityType<>(EmpBlockEntity::new, TorsionBlocks.EMP.get()));
    public static final Supplier<BlockEntityType<FlameTurretBlockEntity>> FLAME_TURRET = BLOCK_ENTITIES.register(
            "flame_turret", () -> new BlockEntityType<>(FlameTurretBlockEntity::new,
                    TorsionBlocks.FLAME_TURRET.get()));
    public static final Supplier<BlockEntityType<ReservoirBlockEntity>> RESERVOIR = BLOCK_ENTITIES.register(
            "reservoir", () -> new BlockEntityType<>(ReservoirBlockEntity::new, TorsionBlocks.RESERVOIR.get()));
    public static final Supplier<BlockEntityType<DryingBedBlockEntity>> DRYING_BED = BLOCK_ENTITIES.register(
            "drying_bed", () -> new BlockEntityType<>(DryingBedBlockEntity::new, TorsionBlocks.DRYING_BED.get()));
    public static final Supplier<BlockEntityType<MagnetizerBlockEntity>> MAGNETIZER = BLOCK_ENTITIES.register(
            "magnetizer", () -> new BlockEntityType<>(MagnetizerBlockEntity::new, TorsionBlocks.MAGNETIZER.get()));
    public static final Supplier<BlockEntityType<DynamometerBlockEntity>> DYNAMOMETER = BLOCK_ENTITIES.register(
            "dynamometer", () -> new BlockEntityType<>(DynamometerBlockEntity::new, TorsionBlocks.DYNAMOMETER.get()));
    public static final Supplier<BlockEntityType<BusControllerBlockEntity>> BUS_CONTROLLER =
            BLOCK_ENTITIES.register("bus_controller", () -> new BlockEntityType<>(BusControllerBlockEntity::new,
                    TorsionBlocks.BUS_CONTROLLER.get()));
    public static final Supplier<BlockEntityType<PowerBusBlockEntity>> POWER_BUS = BLOCK_ENTITIES.register(
            "power_bus", () -> new BlockEntityType<>(PowerBusBlockEntity::new, TorsionBlocks.POWER_BUS.get()));
    public static final Supplier<BlockEntityType<CvtBlockEntity>> CVT = BLOCK_ENTITIES.register("cvt",
            () -> new BlockEntityType<>(CvtBlockEntity::new, TorsionBlocks.CVT.get()));
    public static final Supplier<BlockEntityType<HighRatioGearboxBlockEntity>> HIGH_RATIO_GEARBOX =
            BLOCK_ENTITIES.register("high_ratio_gearbox", () -> new BlockEntityType<>(
                    HighRatioGearboxBlockEntity::new, TorsionBlocks.HIGH_RATIO_GEARBOX.get()));
    public static final Supplier<BlockEntityType<DistributionClutchBlockEntity>> DISTRIBUTION_CLUTCH =
            BLOCK_ENTITIES.register("distribution_clutch", () -> new BlockEntityType<>(
                    DistributionClutchBlockEntity::new, TorsionBlocks.DISTRIBUTION_CLUTCH.get()));
    public static final Supplier<BlockEntityType<SelectorClutchBlockEntity>> SELECTOR_CLUTCH =
            BLOCK_ENTITIES.register("selector_clutch", () -> new BlockEntityType<>(SelectorClutchBlockEntity::new,
                    TorsionBlocks.SELECTOR_CLUTCH.get()));
    public static final Supplier<BlockEntityType<SplitterBlockEntity>> SPLITTER = BLOCK_ENTITIES.register("splitter",
            () -> new BlockEntityType<>(SplitterBlockEntity::new, TorsionBlocks.SPLITTER.get()));
    public static final Supplier<BlockEntityType<BevelGearBlockEntity>> BEVEL_GEARS =
            BLOCK_ENTITIES.register("bevel_gears",
                    () -> new BlockEntityType<>(BevelGearBlockEntity::new, TorsionBlocks.BEVEL_GEARS.get()));
    public static final Supplier<BlockEntityType<ClutchBlockEntity>> CLUTCH = BLOCK_ENTITIES.register("clutch",
            () -> new BlockEntityType<>(ClutchBlockEntity::new, TorsionBlocks.CLUTCH.get()));
    public static final Supplier<BlockEntityType<DcEngineBlockEntity>> DC_ENGINE = BLOCK_ENTITIES.register(
            "dc_engine", () -> new BlockEntityType<>(DcEngineBlockEntity::new, TorsionBlocks.DC_ENGINE.get()));
    public static final Supplier<BlockEntityType<SteamEngineBlockEntity>> STEAM_ENGINE = BLOCK_ENTITIES.register(
            "steam_engine",
            () -> new BlockEntityType<>(SteamEngineBlockEntity::new, TorsionBlocks.STEAM_ENGINE.get()));
    public static final Supplier<BlockEntityType<GasEngineBlockEntity>> GAS_ENGINE = BLOCK_ENTITIES.register(
            "gasoline_engine",
            () -> new BlockEntityType<>(GasEngineBlockEntity::new, TorsionBlocks.GASOLINE_ENGINE.get()));
    public static final Supplier<BlockEntityType<PerformanceEngineBlockEntity>> PERFORMANCE_ENGINE =
            BLOCK_ENTITIES.register("performance_engine", () -> new BlockEntityType<>(
                    PerformanceEngineBlockEntity::new, TorsionBlocks.PERFORMANCE_ENGINE.get()));
    public static final Supplier<BlockEntityType<TurbineBlockEntity>> MICROTURBINE = BLOCK_ENTITIES.register(
            "microturbine", () -> new BlockEntityType<>(TurbineBlockEntity::new, TorsionBlocks.MICROTURBINE.get()));
    public static final Supplier<BlockEntityType<GasTurbineBlockEntity>> GAS_TURBINE = BLOCK_ENTITIES.register(
            "gas_turbine", () -> new BlockEntityType<>(GasTurbineBlockEntity::new, TorsionBlocks.GAS_TURBINE.get()));
    public static final Supplier<BlockEntityType<MagnetostaticEngineBlockEntity>> MAGNETOSTATIC_ENGINE =
            BLOCK_ENTITIES.register("magnetostatic_engine", () -> new BlockEntityType<>(
                    MagnetostaticEngineBlockEntity::new, TorsionBlocks.MAGNETOSTATIC_ENGINE.get()));
    public static final Supplier<BlockEntityType<DynamoBlockEntity>> DYNAMO = BLOCK_ENTITIES.register(
            "dynamo", () -> new BlockEntityType<>(DynamoBlockEntity::new, TorsionBlocks.DYNAMO.get()));
    public static final Supplier<BlockEntityType<AcEngineBlockEntity>> AC_ENGINE = BLOCK_ENTITIES.register(
            "ac_engine", () -> new BlockEntityType<>(AcEngineBlockEntity::new, TorsionBlocks.AC_ENGINE.get()));
    public static final Supplier<BlockEntityType<HydroEngineBlockEntity>> HYDRO_ENGINE = BLOCK_ENTITIES.register(
            "hydrokinetic_engine",
            () -> new BlockEntityType<>(HydroEngineBlockEntity::new, TorsionBlocks.HYDROKINETIC_ENGINE.get()));
    public static final Supplier<BlockEntityType<WindEngineBlockEntity>> WIND_ENGINE = BLOCK_ENTITIES.register(
            "wind_engine", () -> new BlockEntityType<>(WindEngineBlockEntity::new, TorsionBlocks.WIND_ENGINE.get()));

    public static final Supplier<BlockEntityType<BenchBlockEntity>> ENGINEERING_BENCH =
            BLOCK_ENTITIES.register("engineering_bench",
                    () -> new BlockEntityType<>(BenchBlockEntity::new, TorsionBlocks.ENGINEERING_BENCH.get()));
    public static final Supplier<BlockEntityType<FoundryBlockEntity>> FOUNDRY = BLOCK_ENTITIES.register("foundry",
            () -> new BlockEntityType<>(FoundryBlockEntity::new, TorsionBlocks.FOUNDRY.get()));

    private TorsionBlockEntities() {
    }

    private static Set<Block> blocks(Collection<? extends DeferredBlock<? extends Block>> holders) {
        return holders.stream().map(DeferredBlock::get).collect(Collectors.toUnmodifiableSet());
    }
}
