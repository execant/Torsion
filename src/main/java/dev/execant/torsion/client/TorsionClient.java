/*
 * Client entry point: renderers for the spinning parts
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;
import java.util.function.Predicate;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.client.DriveRenderState.Part;
import dev.execant.torsion.client.DriveRenderState.Shape;
import dev.execant.torsion.client.TerraformerScreen;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.farming.FanBlock;
import dev.execant.torsion.farming.FanBlockEntity;
import dev.execant.torsion.farming.WoodcutterBlockEntity;
import dev.execant.torsion.logistics.ItemCannonBlockEntity;
import dev.execant.torsion.logistics.ItemFilterBlockEntity;
import dev.execant.torsion.logistics.RefresherBlockEntity;
import dev.execant.torsion.logistics.ScalableChestBlock;
import dev.execant.torsion.logistics.ScalableChestBlockEntity;
import dev.execant.torsion.logistics.SortingBlockEntity;
import dev.execant.torsion.logistics.VacuumBlockEntity;
import dev.execant.torsion.network.CameraViewPayload;
import dev.execant.torsion.piping.BucketFillerBlockEntity;
import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.piping.PipePumpBlockEntity;
import dev.execant.torsion.piping.PumpBlockEntity;
import dev.execant.torsion.piping.SpillerBlockEntity;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.power.Spin;
import dev.execant.torsion.processing.AggregatorBlockEntity;
import dev.execant.torsion.processing.BigFurnaceBlockEntity;
import dev.execant.torsion.processing.CentrifugeBlockEntity;
import dev.execant.torsion.processing.CompactorBlockEntity;
import dev.execant.torsion.processing.CrystallizerBlockEntity;
import dev.execant.torsion.processing.DropProcessorBlockEntity;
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
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionMenus;
import dev.execant.torsion.transmission.AccumulatorBlockEntity;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.BevelGearBlockEntity;
import dev.execant.torsion.transmission.BusControllerBlockEntity;
import dev.execant.torsion.transmission.ClutchBlock;
import dev.execant.torsion.transmission.ClutchBlockEntity;
import dev.execant.torsion.transmission.CrossShaftBlockEntity;
import dev.execant.torsion.transmission.CvtBlockEntity;
import dev.execant.torsion.transmission.FlywheelBlockEntity;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.transmission.DistributionClutchBlockEntity;
import dev.execant.torsion.transmission.HighRatioGearboxBlockEntity;
import dev.execant.torsion.transmission.PowerBusBlockEntity;
import dev.execant.torsion.transmission.SelectorClutchBlockEntity;
import dev.execant.torsion.transmission.ShaftBlockEntity;
import dev.execant.torsion.transmission.SplitterBlockEntity;
import dev.execant.torsion.transmission.WinderBlockEntity;
import dev.execant.torsion.transmission.WormGearboxBlockEntity;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Torsion.MODID, dist = Dist.CLIENT)
public final class TorsionClient {
    private static final Identifier BEDROCK = ShaftModels.texture(ShaftMaterial.BEDROCK);
    private static final Identifier STEEL = ShaftModels.texture(ShaftMaterial.STEEL);
    private static final Identifier WIND_ROTOR = Torsion.id("textures/entity/wind_rotor.png");
    private static final Identifier PADDLE_WHEEL = Torsion.id("textures/entity/paddle_wheel.png");

    public TorsionClient(IEventBus bus) {
        bus.addListener(TorsionClient::layers);
        bus.addListener(TorsionClient::renderers);
        bus.addListener(TorsionClient::screens);
        bus.addListener(TorsionClient::fluids);
        bus.addListener(TorsionClient::payloads);
        bus.addListener(JetpackHud::register);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> CameraView.tick());
        NeoForge.EVENT_BUS.addListener(JetpackHud::tick);
        NeoForge.EVENT_BUS.addListener(IoOverlay::extract);
        NeoForge.EVENT_BUS.addListener(IoOverlay::submit);
    }

    private static void payloads(RegisterClientPayloadHandlersEvent event) {
        event.register(CameraViewPayload.TYPE, (p, ctx) -> CameraView.start(p.camera()));
    }

    private static void fluids(RegisterFluidModelsEvent event) {
        for (TorsionFluids.Entry f : TorsionFluids.ALL) {
            event.register(new FluidModel.Unbaked(new Material(Torsion.id("block/" + f.name() + "_still")),
                    new Material(Torsion.id("block/" + f.name() + "_flow")), null, null), f.source(), f.flowing());
        }
    }

    private static void screens(RegisterMenuScreensEvent event) {
        event.register(TorsionMenus.FOUNDRY.get(), FoundryScreen::new);
        event.register(TorsionMenus.ENGINEERING_BENCH.get(), BenchScreen::new);
        event.register(TorsionMenus.ENGINE.get(), EngineScreen::new);
        event.register(TorsionMenus.MAGNETOSTATIC_ENGINE.get(), MagnetostaticEngineScreen::new);
        event.register(TorsionMenus.BEVEL_GEARS.get(), BevelGearScreen::new);
        event.register(TorsionMenus.SELECTOR_CLUTCH.get(), SelectorClutchScreen::new);
        event.register(TorsionMenus.CVT.get(), CvtScreen::new);
        event.register(TorsionMenus.WINDER.get(), WinderScreen::new);
        event.register(TorsionMenus.MAGNETIZER.get(), MagnetizerScreen::new);
        event.register(TorsionMenus.GRINDER.get(), GrinderScreen::new);
        event.register(TorsionMenus.FRACTIONATOR.get(), FractionatorScreen::new);
        event.register(TorsionMenus.FERMENTER.get(), FermenterScreen::new);
        event.register(TorsionMenus.EXTRACTOR.get(), ExtractorScreen::new);
        event.register(TorsionMenus.PULSE_JET_FURNACE.get(), PulseJetFurnaceScreen::new);
        event.register(TorsionMenus.CENTRIFUGE.get(), CentrifugeScreen::new);
        event.register(TorsionMenus.COMPACTOR.get(), CompactorScreen::new);
        event.register(TorsionMenus.OBSIDIAN_MAKER.get(), ObsidianMakerScreen::new);
        event.register(TorsionMenus.ROCK_MELTER.get(), RockMelterScreen::new);
        event.register(TorsionMenus.HEATER.get(), HeaterScreen::new);
        event.register(TorsionMenus.CRYSTALLIZER.get(), CrystallizerScreen::new);
        event.register(TorsionMenus.DRYING_BED.get(), DryingBedScreen::new);
        event.register(TorsionMenus.COMPOSTER.get(), ComposterScreen::new);
        event.register(TorsionMenus.GRINDSTONE.get(), GrindstoneScreen::new);
        event.register(TorsionMenus.REFRIGERATOR.get(), RefrigeratorScreen::new);
        event.register(TorsionMenus.AGGREGATOR.get(), AggregatorScreen::new);
        event.register(TorsionMenus.WETTER.get(), WetterScreen::new);
        event.register(TorsionMenus.BIG_FURNACE.get(), BigFurnaceScreen::new);
        event.register(TorsionMenus.DROP_PROCESSOR.get(), DropProcessorScreen::new);
        event.register(TorsionMenus.BUCKET_FILLER.get(), BucketFillerScreen::new);
        event.register(TorsionMenus.FILLING_STATION.get(), FillingStationScreen::new);
        event.register(TorsionMenus.SORTING.get(), SortingScreen::new);
        event.register(TorsionMenus.ITEM_FILTER.get(), ItemFilterScreen::new);
        event.register(TorsionMenus.VACUUM.get(), VacuumScreen::new);
        event.register(TorsionMenus.FERTILIZER.get(), FertilizerScreen::new);
        event.register(TorsionMenus.DEFOLIATOR.get(), DefoliatorScreen::new);
        event.register(TorsionMenus.AEROSOLIZER.get(), AerosolizerScreen::new);
        event.register(TorsionMenus.AUTO_BREEDER.get(), AutoBreederScreen::new);
        event.register(TorsionMenus.SPAWNER_CONTROLLER.get(), SpawnerControllerScreen::new);
        event.register(TorsionMenus.AREA_IGNITER.get(), AreaIgniterScreen::new);
        event.register(TorsionMenus.WEATHER_CONTROLLER.get(), WeatherControllerScreen::new);
        event.register(TorsionMenus.ITEM_PUMP.get(), ItemPumpScreen::new);
        event.register(TorsionMenus.BEDROCK_BREAKER.get(), BedrockBreakerScreen::new);
        event.register(TorsionMenus.BLOCK_FILLER.get(), BlockFillerScreen::new);
        event.register(TorsionMenus.LINE_BUILDER.get(), LineBuilderScreen::new);
        event.register(TorsionMenus.COIL.get(), CoilScreen::new);
        event.register(TorsionMenus.BORER.get(), BorerScreen::new);
        event.register(TorsionMenus.TERRAFORMER.get(), TerraformerScreen::new);
        event.register(TorsionMenus.PARTICLE_EMITTER.get(), ParticleEmitterScreen::new);
        event.register(TorsionMenus.PLAYER_DETECTOR.get(), PlayerDetectorScreen::new);
        event.register(TorsionMenus.MOB_RADAR.get(), MobRadarScreen::new);
        event.register(TorsionMenus.LANDMINE.get(), LandmineScreen::new);
        event.register(TorsionMenus.SPARED_PLAYERS.get(), SparedPlayersScreen::new);
        event.register(TorsionMenus.CRAFTING_PATTERN.get(), PatternScreen::new);
        event.register(TorsionMenus.AUTO_CRAFTER.get(), AutoCrafterScreen::new);
        event.register(TorsionMenus.DOME.get(), DomeScreen::new);
        event.register(TorsionMenus.SONIC_WEAPON.get(), SonicWeaponScreen::new);
        event.register(TorsionMenus.MUSIC_BOX.get(), MusicBoxScreen::new);
        event.register(TorsionMenus.GPR.get(), GprScreen::new);
        event.register(TorsionMenus.CAMERA.get(), CodeScreen.Camera::new);
        event.register(TorsionMenus.SCREEN.get(), CodeScreen.Monitor::new);
        event.register(TorsionMenus.SPY_CAM.get(), SpyCamScreen::new);
        event.register(TorsionMenus.PROJECTOR.get(), ProjectorScreen::new);
        event.register(TorsionMenus.ARROW_GUN.get(), ArrowGunScreen::new);
        event.register(TorsionMenus.LAUNCH_CANNON.get(), LaunchCannonScreen::new);
        event.register(TorsionMenus.GATLING_GUN.get(), GatlingGunScreen::new);
        event.register(TorsionMenus.FREEZE_GUN.get(), FreezeGunScreen::new);
        event.register(TorsionMenus.ANTI_AIRCRAFT_GUN.get(), AntiAircraftGunScreen::new);
        event.register(TorsionMenus.RAILGUN.get(), RailgunScreen::new);
        event.register(TorsionMenus.ITEM_CANNON.get(), ItemCannonScreen::new);
        event.register(TorsionMenus.SCALABLE_CHEST.get(), ScalableChestScreen::new);
        event.register(TorsionMenus.ENGINE_CONTROL_UNIT.get(), EngineControlUnitScreen::new);
        event.register(TorsionMenus.POWER_BUS.get(), PowerBusScreen::new);
        event.register(TorsionMenus.ACCUMULATOR.get(), AccumulatorScreen::new);
        event.register(TorsionMenus.DISTRIBUTION_CLUTCH.get(), DistributionClutchScreen::new);
        event.register(TorsionMenus.SPLITTER.get(), SplitterScreen::new);
    }

    private static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ShaftModels.ROD, ShaftModels::rod);
        event.registerLayerDefinition(TurretRenderer.HEAD, TurretRenderer::head);
        event.registerLayerDefinition(CctvRenderer.HEAD, CctvRenderer::head);
        event.registerLayerDefinition(MirrorRenderer.PANE, MirrorRenderer::pane);
        event.registerLayerDefinition(TurretRenderer.GATLING_HEAD, TurretRenderer::gatlingHead);
        event.registerLayerDefinition(TurretRenderer.GATLING_BARRELS, TurretRenderer::gatlingBarrels);
        event.registerLayerDefinition(TurretRenderer.TWIN_HEAD, TurretRenderer::twinHead);
        event.registerLayerDefinition(TurretRenderer.RAIL_HEAD, TurretRenderer::railHead);
        event.registerLayerDefinition(TurretRenderer.NOZZLE_HEAD, TurretRenderer::nozzleHead);
        event.registerLayerDefinition(ShaftModels.THIN_ROD, ShaftModels::thinRod);
        event.registerLayerDefinition(ShaftModels.STUB, ShaftModels::stub);
        event.registerLayerDefinition(ShaftModels.DISC, ShaftModels::disc);
        event.registerLayerDefinition(ShaftModels.ROTOR, ShaftModels::rotor);
        event.registerLayerDefinition(ShaftModels.PADDLES, ShaftModels::paddles);
        event.registerLayerDefinition(ShaftModels.HUB, ShaftModels::hub);
        event.registerLayerDefinition(ShaftModels.STRAP, ShaftModels::strap);
    }

    private static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TorsionBlockEntities.SHAFT.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::shaft));
        event.registerBlockEntityRenderer(TorsionBlockEntities.CROSS_SHAFT.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::crossShaft));
        event.registerBlockEntityRenderer(TorsionBlockEntities.GEARBOX.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::gearbox));
        event.registerBlockEntityRenderer(TorsionBlockEntities.BEVEL_GEARS.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::bevelGears));
        event.registerBlockEntityRenderer(TorsionBlockEntities.CLUTCH.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::clutch));
        event.registerBlockEntityRenderer(TorsionBlockEntities.FLYWHEEL.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::flywheel));
        event.registerBlockEntityRenderer(TorsionBlockEntities.WORM_GEARBOX.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::inline));
        event.registerBlockEntityRenderer(TorsionBlockEntities.ACCUMULATOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::accumulator));
        event.registerBlockEntityRenderer(TorsionBlockEntities.PULLEY.get(), PulleyRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.FORCE_FIELD.get(), DomeRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.CONTAINMENT.get(), DomeRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.HEAT_RAY.get(), BeamRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.CAVE_SCANNER.get(), CaveScannerRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.CCTV.get(), CctvRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.MIRROR.get(), MirrorRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.DISPLAY.get(), DisplayRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.PROJECTOR.get(), ProjectorRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.LASER_GUN.get(), TurretRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.GATLING_GUN.get(), TurretRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.FREEZE_GUN.get(), TurretRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.ANTI_AIRCRAFT_GUN.get(), TurretRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.RAILGUN.get(), TurretRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.FLAME_TURRET.get(), TurretRenderer::new);
        event.registerEntityRenderer(TorsionEntities.GATLING_ROUND.get(), ShotRenderer::new);
        event.registerEntityRenderer(TorsionEntities.FREEZE_SHOT.get(), ShotRenderer::new);
        event.registerEntityRenderer(TorsionEntities.FLAK_SHOT.get(), ShotRenderer::new);
        event.registerEntityRenderer(TorsionEntities.RAILGUN_SHOT.get(), ShotRenderer::new);
        event.registerEntityRenderer(TorsionEntities.FLAME_SHOT.get(), NoopRenderer::new);
        event.registerEntityRenderer(TorsionEntities.ETHANOL_MINECART.get(),
                ctx -> new MinecartRenderer(ctx, ModelLayers.MINECART));
        event.registerBlockEntityRenderer(TorsionBlockEntities.DYNAMOMETER.get(), DynamometerRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.BUS_CONTROLLER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::busController));
        event.registerBlockEntityRenderer(TorsionBlockEntities.POWER_BUS.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::powerBus));
        event.registerBlockEntityRenderer(TorsionBlockEntities.MAGNETIZER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::magnetizer));
        event.registerBlockEntityRenderer(TorsionBlockEntities.GRINDER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::grinder));
        event.registerBlockEntityRenderer(TorsionBlockEntities.WOODCUTTER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::woodcutter));
        event.registerBlockEntityRenderer(TorsionBlockEntities.FRACTIONATOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::fractionator));
        event.registerBlockEntityRenderer(TorsionBlockEntities.FERMENTER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::fermenter));
        event.registerBlockEntityRenderer(TorsionBlockEntities.EXTRACTOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::extractor));
        event.registerBlockEntityRenderer(TorsionBlockEntities.PULSE_JET_FURNACE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::pulseJetFurnace));
        event.registerBlockEntityRenderer(TorsionBlockEntities.CENTRIFUGE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::centrifuge));
        event.registerBlockEntityRenderer(TorsionBlockEntities.COMPACTOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::compactor));
        event.registerBlockEntityRenderer(TorsionBlockEntities.FRICTION_HEATER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::frictionHeater));
        event.registerBlockEntityRenderer(TorsionBlockEntities.OBSIDIAN_MAKER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::obsidianMaker));
        event.registerBlockEntityRenderer(TorsionBlockEntities.ROCK_MELTER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::rockMelter));
        event.registerBlockEntityRenderer(TorsionBlockEntities.HEATER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::heater));
        event.registerBlockEntityRenderer(TorsionBlockEntities.CRYSTALLIZER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::crystallizer));
        event.registerBlockEntityRenderer(TorsionBlockEntities.GRINDSTONE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::grindstone));
        event.registerBlockEntityRenderer(TorsionBlockEntities.REFRIGERATOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::refrigerator));
        event.registerBlockEntityRenderer(TorsionBlockEntities.AGGREGATOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::aggregator));
        event.registerBlockEntityRenderer(TorsionBlockEntities.WETTER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::wetter));
        event.registerBlockEntityRenderer(TorsionBlockEntities.BIG_FURNACE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::bigFurnace));
        event.registerBlockEntityRenderer(TorsionBlockEntities.DROP_PROCESSOR.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::dropProcessor));
        event.registerBlockEntityRenderer(TorsionBlockEntities.PUMP.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::pump));
        event.registerBlockEntityRenderer(TorsionBlockEntities.RESERVOIR.get(), ReservoirRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.PIPE.get(), PipeRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.DECORATIVE_TANK.get(), DecorativeTankRenderer::new);
        event.registerBlockEntityRenderer(TorsionBlockEntities.PIPE_PUMP.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::pipePump));
        event.registerBlockEntityRenderer(TorsionBlockEntities.BUCKET_FILLER.get(),
                ctx -> new DriveRenderer<BucketFillerBlockEntity>(ctx,
                        (be, pt, out) -> driven(be, d -> true, pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.FILLING_STATION.get(),
                ctx -> new DriveRenderer<FillingStationBlockEntity>(ctx,
                        (be, pt, out) -> driven(be, d -> d == be.facing(), pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.SORTING.get(),
                ctx -> new DriveRenderer<SortingBlockEntity>(ctx,
                        (be, pt, out) -> driven(be, d -> d == be.facing(), pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.ITEM_FILTER.get(),
                ctx -> new DriveRenderer<ItemFilterBlockEntity>(ctx, (be, pt, out) -> driven(be, d -> true, pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.VACUUM.get(),
                ctx -> new DriveRenderer<VacuumBlockEntity>(ctx, (be, pt, out) -> driven(be, d -> true, pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.ITEM_CANNON.get(),
                ctx -> new DriveRenderer<ItemCannonBlockEntity>(ctx,
                        (be, pt, out) -> driven(be, d -> d == Direction.DOWN, pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.SCALABLE_CHEST.get(),
                ctx -> new DriveRenderer<ScalableChestBlockEntity>(ctx, (be, pt, out) -> driven(be,
                        d -> d == be.getBlockState().getValue(ScalableChestBlock.FACING), pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.ITEM_REFRESHER.get(),
                ctx -> new DriveRenderer<RefresherBlockEntity>(ctx, (be, pt, out) -> driven(be, d -> true, pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.FAN.get(),
                ctx -> new DriveRenderer<FanBlockEntity>(ctx, (be, pt, out) -> driven(be,
                        d -> d == be.getBlockState().getValue(FanBlock.FACING).getOpposite(), pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.SPILLER.get(),
                ctx -> new DriveRenderer<SpillerBlockEntity>(ctx,
                        (be, pt, out) -> driven(be, d -> true, pt, out)));
        event.registerBlockEntityRenderer(TorsionBlockEntities.WINDER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::winder));
        event.registerBlockEntityRenderer(TorsionBlockEntities.CVT.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::cvt));
        event.registerBlockEntityRenderer(TorsionBlockEntities.HIGH_RATIO_GEARBOX.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::highRatio));
        event.registerBlockEntityRenderer(TorsionBlockEntities.DISTRIBUTION_CLUTCH.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::distributionClutch));
        event.registerBlockEntityRenderer(TorsionBlockEntities.SELECTOR_CLUTCH.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::selectorClutch));
        event.registerBlockEntityRenderer(TorsionBlockEntities.SPLITTER.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::splitter));
        event.registerBlockEntityRenderer(TorsionBlockEntities.DC_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.STEAM_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.GAS_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.PERFORMANCE_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.AC_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.MICROTURBINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.GAS_TURBINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::engine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.HYDRO_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::hydroEngine));
        event.registerBlockEntityRenderer(TorsionBlockEntities.WIND_ENGINE.get(),
                ctx -> new DriveRenderer<>(ctx, TorsionClient::windEngine));
    }

    /* A failed shaft shows only its two ends, with a gap where it snapped */
    private static void shaft(ShaftBlockEntity be, float pt, List<Part> out) {
        Direction face = be.getBlockState().getValue(ShaftBlock.FACING);
        Identifier tex = ShaftModels.texture(be.material());
        float deg = be.outputSpin.degrees(pt);
        if (be.failed()) {
            out.add(new Part(Shape.STUB, face, deg, tex));
            out.add(new Part(Shape.STUB, face.getOpposite(), deg, tex));
        } else {
            out.add(new Part(Shape.ROD, face, deg, tex));
        }
    }

    private static void crossShaft(CrossShaftBlockEntity be, float pt, List<Part> out) {
        Identifier tex = ShaftModels.texture(CrossShaftBlockEntity.MATERIAL);
        out.add(new Part(Shape.ROD, be.first(), be.outputSpin.degrees(pt), tex));
        out.add(new Part(Shape.THIN_ROD, be.secondFacing(), be.secondSpin.degrees(pt), tex));
    }

    private static void gearbox(GearboxBlockEntity be, float pt, List<Part> out) {
        Identifier tex = ShaftModels.texture(be.material());
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), tex));
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), tex));
    }

    private static void bevelGears(BevelGearBlockEntity be, float pt, List<Part> out) {
        Direction in = be.getBlockState().getValue(BevelGearBlock.INPUT);
        Direction face = be.getBlockState().getValue(BevelGearBlock.FACING);
        out.add(new Part(Shape.STUB, in, be.inputSpin.degrees(pt), STEEL));
        out.add(new Part(Shape.STUB, face, be.outputSpin.degrees(pt), STEEL));
    }

    private static void clutch(ClutchBlockEntity be, float pt, List<Part> out) {
        Direction face = be.getBlockState().getValue(ClutchBlock.FACING);
        out.add(new Part(Shape.STUB, face.getOpposite(), be.inputSpin.degrees(pt), STEEL));
        out.add(new Part(Shape.STUB, face, be.outputSpin.degrees(pt), STEEL));
    }

    /* A burst flywheel keeps its shaft and loses the rotor */
    private static void flywheel(FlywheelBlockEntity be, float pt, List<Part> out) {
        float deg = be.outputSpin.degrees(pt);
        out.add(new Part(Shape.ROD, be.facing(), deg, STEEL));
        if (!be.burst()) {
            out.add(new Part(Shape.DISC, be.facing(), deg, ShaftModels.texture(be.material())));
        }
    }

    private static void inline(WormGearboxBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), STEEL));
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), STEEL));
    }

    private static void busController(BusControllerBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    /* A stub of the gear unit's material on each side that holds one */
    private static void powerBus(PowerBusBlockEntity be, float pt, List<Part> out) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            PowerBusBlockEntity.Gear g = be.gear(d);
            if (g != null) {
                out.add(new Part(Shape.STUB, d, be.outputSpin.degrees(pt), ShaftModels.texture(g.material())));
            }
        }
    }

    private static void magnetizer(MagnetizerBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void grinder(GrinderBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void woodcutter(WoodcutterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void fractionator(FractionatorBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void fermenter(FermenterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void extractor(ExtractorBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void pulseJetFurnace(PulseJetFurnaceBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void centrifuge(CentrifugeBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void compactor(CompactorBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void frictionHeater(FrictionHeaterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void obsidianMaker(ObsidianMakerBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void rockMelter(RockMelterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void heater(HeaterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void crystallizer(CrystallizerBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void grindstone(GrindstoneBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void refrigerator(RefrigeratorBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void aggregator(AggregatorBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void wetter(WetterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void bigFurnace(BigFurnaceBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, Direction.DOWN, be.inputSpin.degrees(pt), STEEL));
    }

    private static void dropProcessor(DropProcessorBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    /* A stub toward each side that can turn it */
    private static void driven(DriveBlockEntity be, Predicate<Direction> sides, float pt, List<Part> out) {
        for (Direction d : Direction.values()) {
            if (sides.test(d) && be.getLevel() != null
                    && be.getLevel().getBlockEntity(be.getBlockPos().relative(d)) instanceof DriveSource) {
                out.add(new Part(Shape.STUB, d, be.inputSpin.degrees(pt), STEEL));
            }
        }
    }

    private static void pipePump(PipePumpBlockEntity be, float pt, List<Part> out) {
        driven(be, d -> d.getAxis() != be.facing().getAxis(), pt, out);
    }

    private static void pump(PumpBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.inputSpin.degrees(pt), STEEL));
    }

    private static void winder(WinderBlockEntity be, float pt, List<Part> out) {
        Spin spin = be.winding() ? be.inputSpin : be.outputSpin;
        out.add(new Part(Shape.STUB, be.facing(), spin.degrees(pt), STEEL));
    }

    private static void accumulator(AccumulatorBlockEntity be, float pt, List<Part> out) {
        Identifier tex = be.bedrock() ? BEDROCK : STEEL;
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), tex));
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), tex));
    }

    private static void cvt(CvtBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), BEDROCK));
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), BEDROCK));
    }

    private static void highRatio(HighRatioGearboxBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), BEDROCK));
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), BEDROCK));
    }

    private static void distributionClutch(DistributionClutchBlockEntity be, float pt, List<Part> out) {
        float deg = be.inputSpin.degrees(pt);
        out.add(new Part(Shape.STUB, be.inFace(), deg, STEEL));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (be.active(d)) {
                out.add(new Part(Shape.STUB, d, deg, STEEL));
            }
        }
    }

    private static void selectorClutch(SelectorClutchBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.inFace(), be.inputSpin.degrees(pt), STEEL));
        if (be.out() != be.inFace()) {
            out.add(new Part(Shape.STUB, be.out(), be.outputSpin.degrees(pt), STEEL));
        }
    }

    private static void splitter(SplitterBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing().getOpposite(), be.inputSpin.degrees(pt), STEEL));
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), STEEL));
        out.add(new Part(Shape.STUB, be.bendFace(), be.bendSpin.degrees(pt), STEEL));
    }

    private static void hydroEngine(EngineBlockEntity be, float pt, List<Part> out) {
        engine(be, pt, out);
        out.add(new Part(Shape.PADDLES, be.facing(), be.outputSpin.degrees(pt), PADDLE_WHEEL));
    }

    private static void windEngine(EngineBlockEntity be, float pt, List<Part> out) {
        engine(be, pt, out);
        out.add(new Part(Shape.ROTOR, be.facing().getOpposite(), be.outputSpin.degrees(pt), WIND_ROTOR));
    }

    private static void engine(EngineBlockEntity be, float pt, List<Part> out) {
        out.add(new Part(Shape.STUB, be.facing(), be.outputSpin.degrees(pt), STEEL));
    }
}
