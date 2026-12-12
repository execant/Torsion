/*
 * Menu type registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.function.Supplier;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.bench.BenchMenu;
import dev.execant.torsion.convert.MagnetostaticEngineMenu;
import dev.execant.torsion.decor.MusicBoxMenu;
import dev.execant.torsion.decor.ParticleEmitterMenu;
import dev.execant.torsion.decor.ProjectorMenu;
import dev.execant.torsion.defence.AntiAircraftGunMenu;
import dev.execant.torsion.defence.ArrowGunMenu;
import dev.execant.torsion.defence.DomeMenu;
import dev.execant.torsion.defence.FreezeGunMenu;
import dev.execant.torsion.defence.GatlingGunMenu;
import dev.execant.torsion.defence.LandmineMenu;
import dev.execant.torsion.defence.LaunchCannonMenu;
import dev.execant.torsion.defence.RailgunMenu;
import dev.execant.torsion.defence.SonicWeaponMenu;
import dev.execant.torsion.defence.SparedPlayersMenu;
import dev.execant.torsion.engine.EngineControlUnitMenu;
import dev.execant.torsion.engine.EngineMenu;
import dev.execant.torsion.farming.ComposterMenu;
import dev.execant.torsion.farming.DefoliatorMenu;
import dev.execant.torsion.farming.FertilizerMenu;
import dev.execant.torsion.foundry.FoundryMenu;
import dev.execant.torsion.logistics.ItemCannonMenu;
import dev.execant.torsion.logistics.ItemFilterMenu;
import dev.execant.torsion.logistics.ItemPumpMenu;
import dev.execant.torsion.logistics.ScalableChestMenu;
import dev.execant.torsion.logistics.SortingMenu;
import dev.execant.torsion.logistics.VacuumMenu;
import dev.execant.torsion.machine.CoilMenu;
import dev.execant.torsion.piping.BucketFillerMenu;
import dev.execant.torsion.piping.FillingStationMenu;
import dev.execant.torsion.processing.AggregatorMenu;
import dev.execant.torsion.processing.AutoCrafterMenu;
import dev.execant.torsion.processing.BigFurnaceMenu;
import dev.execant.torsion.processing.CentrifugeMenu;
import dev.execant.torsion.processing.CompactorMenu;
import dev.execant.torsion.processing.CrystallizerMenu;
import dev.execant.torsion.processing.DropProcessorMenu;
import dev.execant.torsion.processing.DryingBedMenu;
import dev.execant.torsion.processing.ExtractorMenu;
import dev.execant.torsion.processing.GrindstoneMenu;
import dev.execant.torsion.processing.RefrigeratorMenu;
import dev.execant.torsion.processing.FermenterMenu;
import dev.execant.torsion.processing.FractionatorMenu;
import dev.execant.torsion.processing.GrinderMenu;
import dev.execant.torsion.processing.HeaterMenu;
import dev.execant.torsion.processing.MagnetizerMenu;
import dev.execant.torsion.processing.ObsidianMakerMenu;
import dev.execant.torsion.processing.PulseJetFurnaceMenu;
import dev.execant.torsion.processing.RockMelterMenu;
import dev.execant.torsion.processing.WetterMenu;
import dev.execant.torsion.surveying.CameraMenu;
import dev.execant.torsion.surveying.GprMenu;
import dev.execant.torsion.surveying.MobRadarMenu;
import dev.execant.torsion.surveying.PlayerDetectorMenu;
import dev.execant.torsion.surveying.ScreenMenu;
import dev.execant.torsion.surveying.SpyCamMenu;
import dev.execant.torsion.tool.PatternMenu;
import dev.execant.torsion.transmission.AccumulatorMenu;
import dev.execant.torsion.transmission.BevelGearMenu;
import dev.execant.torsion.transmission.CvtMenu;
import dev.execant.torsion.transmission.DistributionClutchMenu;
import dev.execant.torsion.transmission.PowerBusMenu;
import dev.execant.torsion.transmission.SelectorClutchMenu;
import dev.execant.torsion.transmission.SplitterMenu;
import dev.execant.torsion.transmission.WinderMenu;
import dev.execant.torsion.world.AerosolizerMenu;
import dev.execant.torsion.world.AreaIgniterMenu;
import dev.execant.torsion.world.AutoBreederMenu;
import dev.execant.torsion.world.BedrockBreakerMenu;
import dev.execant.torsion.world.BlockFillerMenu;
import dev.execant.torsion.world.BorerMenu;
import dev.execant.torsion.world.LineBuilderMenu;
import dev.execant.torsion.world.SpawnerControllerMenu;
import dev.execant.torsion.world.TerraformerMenu;
import dev.execant.torsion.world.WeatherControllerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, Torsion.MODID);

    public static final Supplier<MenuType<EngineMenu>> ENGINE =
            MENUS.register("engine", () -> IMenuTypeExtension.create(EngineMenu::new));
    public static final Supplier<MenuType<FoundryMenu>> FOUNDRY = MENUS.register("foundry",
            () -> new MenuType<>(FoundryMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BenchMenu>> ENGINEERING_BENCH = MENUS.register("engineering_bench",
            () -> new MenuType<>(BenchMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AccumulatorMenu>> ACCUMULATOR = MENUS.register("accumulator",
            () -> new MenuType<>(AccumulatorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<WinderMenu>> WINDER = MENUS.register("coil_winder",
            () -> new MenuType<>(WinderMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<MagnetizerMenu>> MAGNETIZER = MENUS.register("magnetizer",
            () -> new MenuType<>(MagnetizerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<GrinderMenu>> GRINDER = MENUS.register("grinder",
            () -> new MenuType<>(GrinderMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<FractionatorMenu>> FRACTIONATOR = MENUS.register("fractionator",
            () -> new MenuType<>(FractionatorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<FermenterMenu>> FERMENTER = MENUS.register("fermenter",
            () -> new MenuType<>(FermenterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<EngineControlUnitMenu>> ENGINE_CONTROL_UNIT = MENUS.register(
            "engine_control_unit", () -> new MenuType<>(EngineControlUnitMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<MagnetostaticEngineMenu>> MAGNETOSTATIC_ENGINE = MENUS.register(
            "magnetostatic_engine", () -> new MenuType<>(MagnetostaticEngineMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BevelGearMenu>> BEVEL_GEARS = MENUS.register("bevel_gears",
            () -> new MenuType<>(BevelGearMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ExtractorMenu>> EXTRACTOR = MENUS.register("extractor",
            () -> new MenuType<>(ExtractorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<PulseJetFurnaceMenu>> PULSE_JET_FURNACE = MENUS.register(
            "pulse_jet_furnace", () -> new MenuType<>(PulseJetFurnaceMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CentrifugeMenu>> CENTRIFUGE = MENUS.register("centrifuge",
            () -> new MenuType<>(CentrifugeMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CompactorMenu>> COMPACTOR = MENUS.register("compactor",
            () -> new MenuType<>(CompactorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ObsidianMakerMenu>> OBSIDIAN_MAKER = MENUS.register("obsidian_maker",
            () -> new MenuType<>(ObsidianMakerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<RockMelterMenu>> ROCK_MELTER = MENUS.register("rock_melter",
            () -> new MenuType<>(RockMelterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<HeaterMenu>> HEATER = MENUS.register("heater",
            () -> new MenuType<>(HeaterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CrystallizerMenu>> CRYSTALLIZER = MENUS.register("crystallizer",
            () -> new MenuType<>(CrystallizerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ComposterMenu>> COMPOSTER = MENUS.register("composter",
            () -> new MenuType<>(ComposterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<GrindstoneMenu>> GRINDSTONE = MENUS.register("grindstone",
            () -> new MenuType<>(GrindstoneMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<RefrigeratorMenu>> REFRIGERATOR = MENUS.register("refrigerator",
            () -> new MenuType<>(RefrigeratorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AggregatorMenu>> AGGREGATOR = MENUS.register("aggregator",
            () -> new MenuType<>(AggregatorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<WetterMenu>> WETTER = MENUS.register("wetter",
            () -> new MenuType<>(WetterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BigFurnaceMenu>> BIG_FURNACE = MENUS.register("lava_furnace",
            () -> new MenuType<>(BigFurnaceMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<DropProcessorMenu>> DROP_PROCESSOR = MENUS.register("drop_processor",
            () -> new MenuType<>(DropProcessorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BucketFillerMenu>> BUCKET_FILLER = MENUS.register("bucket_filler",
            () -> new MenuType<>(BucketFillerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<FillingStationMenu>> FILLING_STATION = MENUS.register("filling_station",
            () -> new MenuType<>(FillingStationMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SortingMenu>> SORTING = MENUS.register("sorting_machine",
            () -> new MenuType<>(SortingMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ItemFilterMenu>> ITEM_FILTER = MENUS.register("item_filter",
            () -> new MenuType<>(ItemFilterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<VacuumMenu>> VACUUM = MENUS.register("vacuum",
            () -> new MenuType<>(VacuumMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<FertilizerMenu>> FERTILIZER = MENUS.register("fertilizer",
            () -> new MenuType<>(FertilizerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<DefoliatorMenu>> DEFOLIATOR = MENUS.register("defoliator",
            () -> new MenuType<>(DefoliatorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AerosolizerMenu>> AEROSOLIZER = MENUS.register("aerosolizer",
            () -> new MenuType<>(AerosolizerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AutoBreederMenu>> AUTO_BREEDER = MENUS.register("auto_breeder",
            () -> new MenuType<>(AutoBreederMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SpawnerControllerMenu>> SPAWNER_CONTROLLER = MENUS.register(
            "spawner_controller", () -> new MenuType<>(SpawnerControllerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AreaIgniterMenu>> AREA_IGNITER = MENUS.register("area_igniter",
            () -> new MenuType<>(AreaIgniterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<WeatherControllerMenu>> WEATHER_CONTROLLER = MENUS.register(
            "weather_controller", () -> new MenuType<>(WeatherControllerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ItemPumpMenu>> ITEM_PUMP = MENUS.register("item_pump",
            () -> new MenuType<>(ItemPumpMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BedrockBreakerMenu>> BEDROCK_BREAKER = MENUS.register(
            "bedrock_breaker", () -> new MenuType<>(BedrockBreakerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BlockFillerMenu>> BLOCK_FILLER = MENUS.register("block_filler",
            () -> new MenuType<>(BlockFillerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<LineBuilderMenu>> LINE_BUILDER = MENUS.register("line_builder",
            () -> new MenuType<>(LineBuilderMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CoilMenu>> COIL = MENUS.register("coil",
            () -> new MenuType<>(CoilMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<BorerMenu>> BORER = MENUS.register("borer",
            () -> new MenuType<>(BorerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ParticleEmitterMenu>> PARTICLE_EMITTER = MENUS.register(
            "particle_emitter", () -> new MenuType<>(ParticleEmitterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<PlayerDetectorMenu>> PLAYER_DETECTOR = MENUS.register(
            "player_detector", () -> new MenuType<>(PlayerDetectorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ProjectorMenu>> PROJECTOR = MENUS.register("projector",
            () -> new MenuType<>(ProjectorMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CameraMenu>> CAMERA = MENUS.register("camera",
            () -> new MenuType<>(CameraMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ScreenMenu>> SCREEN = MENUS.register("screen",
            () -> new MenuType<>(ScreenMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SpyCamMenu>> SPY_CAM =
            MENUS.register("spy_cam", () -> IMenuTypeExtension.create(SpyCamMenu::new));
    public static final Supplier<MenuType<GprMenu>> GPR =
            MENUS.register("gpr", () -> IMenuTypeExtension.create(GprMenu::new));
    public static final Supplier<MenuType<MobRadarMenu>> MOB_RADAR =
            MENUS.register("mob_radar", () -> IMenuTypeExtension.create(MobRadarMenu::new));
    public static final Supplier<MenuType<DomeMenu>> DOME = MENUS.register("dome",
            () -> new MenuType<>(DomeMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ArrowGunMenu>> ARROW_GUN = MENUS.register("arrow_gun",
            () -> new MenuType<>(ArrowGunMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<LaunchCannonMenu>> LAUNCH_CANNON = MENUS.register("launch_cannon",
            () -> new MenuType<>(LaunchCannonMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<GatlingGunMenu>> GATLING_GUN = MENUS.register("gatling_gun",
            () -> new MenuType<>(GatlingGunMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<MusicBoxMenu>> MUSIC_BOX = MENUS.register("music_box",
            () -> new MenuType<>(MusicBoxMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SonicWeaponMenu>> SONIC_WEAPON = MENUS.register("sonic_weapon",
            () -> new MenuType<>(SonicWeaponMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<FreezeGunMenu>> FREEZE_GUN = MENUS.register("freeze_gun",
            () -> new MenuType<>(FreezeGunMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<AntiAircraftGunMenu>> ANTI_AIRCRAFT_GUN = MENUS.register(
            "anti_aircraft_gun", () -> new MenuType<>(AntiAircraftGunMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<RailgunMenu>> RAILGUN = MENUS.register("railgun",
            () -> new MenuType<>(RailgunMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<LandmineMenu>> LANDMINE = MENUS.register("landmine",
            () -> new MenuType<>(LandmineMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<TerraformerMenu>> TERRAFORMER = MENUS.register("terraformer",
            () -> new MenuType<>(TerraformerMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ItemCannonMenu>> ITEM_CANNON = MENUS.register("item_cannon",
            () -> new MenuType<>(ItemCannonMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<ScalableChestMenu>> SCALABLE_CHEST = MENUS.register("scalable_chest",
            () -> new MenuType<>(ScalableChestMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<DryingBedMenu>> DRYING_BED = MENUS.register("drying_bed",
            () -> new MenuType<>(DryingBedMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<PowerBusMenu>> POWER_BUS = MENUS.register("power_bus",
            () -> new MenuType<>(PowerBusMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<CvtMenu>> CVT = MENUS.register("cvt",
            () -> new MenuType<>(CvtMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<DistributionClutchMenu>> DISTRIBUTION_CLUTCH = MENUS.register(
            "distribution_clutch", () -> new MenuType<>(DistributionClutchMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SelectorClutchMenu>> SELECTOR_CLUTCH = MENUS.register("selector_clutch",
            () -> new MenuType<>(SelectorClutchMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SplitterMenu>> SPLITTER = MENUS.register("splitter",
            () -> new MenuType<>(SplitterMenu::new, FeatureFlags.VANILLA_SET));
    public static final Supplier<MenuType<SparedPlayersMenu>> SPARED_PLAYERS = MENUS.register("spared_players",
            () -> IMenuTypeExtension.create(SparedPlayersMenu::new));
    public static final Supplier<MenuType<PatternMenu>> CRAFTING_PATTERN = MENUS.register("crafting_pattern",
            () -> IMenuTypeExtension.create(PatternMenu::new));
    public static final Supplier<MenuType<AutoCrafterMenu>> AUTO_CRAFTER = MENUS.register("auto_crafter",
            () -> new MenuType<>(AutoCrafterMenu::new, FeatureFlags.VANILLA_SET));

    private TorsionMenus() {
    }
}
