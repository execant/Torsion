/*
 * Client scenes of the machines that work on the world round them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.farming.DefoliatorBlockEntity;
import dev.execant.torsion.farming.FanBlock;
import dev.execant.torsion.farming.FertilizerBlockEntity;
import dev.execant.torsion.farming.WoodcutterBlock;
import dev.execant.torsion.farming.WoodcutterBlockEntity;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.logistics.ItemPumpBlock;
import dev.execant.torsion.logistics.ItemPumpBlockEntity;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.world.AerosolizerBlockEntity;
import dev.execant.torsion.world.AreaIgniterBlockEntity;
import dev.execant.torsion.world.AutoBreederBlockEntity;
import dev.execant.torsion.world.BaitBoxBlockEntity;
import dev.execant.torsion.world.BeamMirrorBlock;
import dev.execant.torsion.world.BedrockBreakerBlock;
import dev.execant.torsion.world.BedrockSliceBlock;
import dev.execant.torsion.world.BlockFillerBlockEntity;
import dev.execant.torsion.world.BorerBlock;
import dev.execant.torsion.world.BorerBlockEntity;
import dev.execant.torsion.world.FloodlightBlock;
import dev.execant.torsion.world.FloodlightBlockEntity;
import dev.execant.torsion.world.LampBlockEntity;
import dev.execant.torsion.world.LightBridgeBlock;
import dev.execant.torsion.world.LineBuilderBlock;
import dev.execant.torsion.world.LineBuilderBlockEntity;
import dev.execant.torsion.world.PileDriverBlock;
import dev.execant.torsion.world.PileDriverBlockEntity;
import dev.execant.torsion.world.SonicBorerBlock;
import dev.execant.torsion.world.SonicBorerBlockEntity;
import dev.execant.torsion.world.SpawnerControllerBlockEntity;
import dev.execant.torsion.world.TerraformerBlockEntity;
import dev.execant.torsion.world.WeatherControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class WorldScenes {
    private static final int Y = -60;
    private static final int Z = 170;
    private static final BlockPos FAN = new BlockPos(2, Y + 1, Z);
    private static final BlockPos SPRINKLER = new BlockPos(20, Y + 3, Z);
    private static final BlockPos LAWN = new BlockPos(34, Y + 1, Z);
    private static final BlockPos HYDRATOR = new BlockPos(48, Y, Z);
    private static final BlockPos FERTILIZER = new BlockPos(64, Y + 1, Z);
    private static final BlockPos WOODCUTTER = new BlockPos(78, Y, Z);
    private static final BlockPos DEFOLIATOR = new BlockPos(130, Y + 1, Z);
    private static final BlockPos AEROSOLIZER = new BlockPos(92, Y, Z);
    private static final BlockPos HARVESTER = new BlockPos(108, Y, Z);
    private static final BlockPos BREEDER = new BlockPos(120, Y + 1, Z);
    private static final BlockPos BAIT_BOX = new BlockPos(150, Y, Z);
    private static final BlockPos SPAWNER = new BlockPos(166, Y, Z);
    /* Far enough off that its heat reaches none of the other scenes' animals */
    private static final BlockPos IGNITER = new BlockPos(260, Y, Z);
    private static final BlockPos FLOODLIGHT = new BlockPos(174, Y, Z);
    private static final BlockPos BRIDGE = new BlockPos(196, Y, Z - 6);
    private static final BlockPos BEAM_MIRROR = new BlockPos(192, Y, Z + 4);
    /* Left unpowered: firing would change the weather for every later shot */
    private static final BlockPos WEATHER = new BlockPos(188, Y, Z + 4);
    private static final BlockPos CHUNK_LOADER = new BlockPos(184, Y, Z + 4);
    /* Blowing north out of a chest, then up into another */
    private static final BlockPos ITEM_PUMP = new BlockPos(178, Y, Z + 5);
    /* Facing a half-worn slice with whole bedrock behind it */
    private static final BlockPos BEDROCK_BREAKER = new BlockPos(169, Y, Z + 4);
    /* A block up, geared down from a performance engine to its west, over ground made fresh each run */
    private static final BlockPos PILE_DRIVER = new BlockPos(220, Y + 1, Z);
    /* Over a pit 3 across and 2 deep with water in a corner, an engine to its west */
    private static final BlockPos BLOCK_FILLER = new BlockPos(234, Y, Z);
    /* Facing east down a row of three stone, an engine geared 4:1 down to its west */
    private static final BlockPos LINE_BUILDER = new BlockPos(244, Y, Z + 6);
    /* On a coil good for an hour, shot at midnight */
    private static final BlockPos LAMP = new BlockPos(246, Y, Z - 5);
    /* Facing east into a wall of stone, an engine geared 4:1 down behind it, a chest on top */
    private static final BlockPos BORER = new BlockPos(262, Y, Z + 12);
    /* Facing west along the ground, so each blast takes out a plane of earth; geared 16:1 down from the east */
    private static final BlockPos SONIC_BORER = new BlockPos(256, Y, Z + 14);
    /*
     * On open plains, making them snowy with a diamond on hand; a gas turbine geared 16:1 up through bedrock.
     * Out past the area igniter's reach, which would thaw the snow
     */
    private static final BlockPos TERRAFORMER = new BlockPos(380, Y, Z);

    private WorldScenes() {
    }

    static void add(Script s) {
        s.command("fill -2 " + Y + " " + (Z - 8) + " 200 " + (Y + 8) + " " + (Z + 8) + " air")
                .command("fill 240 " + Y + " " + (Z - 8) + " 280 " + (Y + 8) + " " + (Z + 16) + " air")
                .command("fill 212 " + (Y - 3) + " " + (Z - 4) + " 228 " + (Y - 2) + " " + (Z + 4) + " dirt")
                .command("fill 212 " + (Y - 1) + " " + (Z - 4) + " 228 " + (Y - 1) + " " + (Z + 4) + " grass_block")
                .command("fill 212 " + Y + " " + (Z - 4) + " 228 " + (Y + 8) + " " + (Z + 4) + " air")
                .command("fill 233 " + (Y - 2) + " " + (Z - 1) + " 235 " + (Y - 1) + " " + (Z + 1) + " air")
                .command("fill 236 " + (Y - 3) + " " + (Z + 11) + " 255 " + (Y - 2) + " " + (Z + 17) + " dirt")
                .command("fill 236 " + (Y - 1) + " " + (Z + 11) + " 255 " + (Y - 1) + " " + (Z + 17) + " grass_block")
                .command("fill 233 " + (Y - 2) + " " + (Z - 1) + " 233 " + (Y - 2) + " " + (Z - 1) + " water")
                .server(WorldScenes::build)
                .after(160)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.look(FAN.getX() + 5.5, Y + 4, FAN.getZ() + 6.5, 160, 30).shot("m7_fan");
        s.look(SPRINKLER.getX() + 0.5, Y + 6, SPRINKLER.getZ() + 8.5, 180, 30).shot("m7_sprinkler");
        s.look(LAWN.getX() + 0.5, Y + 5, LAWN.getZ() + 7.5, 180, 30).shot("m7_lawn_sprinkler");
        s.look(HYDRATOR.getX() + 0.5, Y + 6, HYDRATOR.getZ() + 8.5, 180, 35).shot("m7_hydrator");
        s.look(FERTILIZER.getX() + 0.5, Y + 5, FERTILIZER.getZ() + 7.5, 180, 30).shot("m7_fertilizer");
        s.server(level -> MaterialScenes.player(level).openMenu((FertilizerBlockEntity) level
                .getBlockEntity(FERTILIZER))).after(30).shot("m7_fertilizer_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(IGNITER.getX() + 0.5, Y + 9, IGNITER.getZ() + 22.5, 180, 25).after(800).shot("m7_area_igniter");
        s.look(IGNITER.getX() + 0.5, Y + 3, IGNITER.getZ() + 3.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((AreaIgniterBlockEntity) level
                .getBlockEntity(IGNITER))).after(30).shot("m7_area_igniter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        /* Fuelled only now: a bucket would burn away while the scenes before it are shot */
        s.server(level -> ((EngineBlockEntity) level.getBlockEntity(BRIDGE.north())).use(
                new ItemStack(TorsionFluids.JET_FUEL.bucket().get()), MaterialScenes.player(level),
                InteractionHand.MAIN_HAND));
        s.look(BRIDGE.getX() + 9.5, Y + 3, BRIDGE.getZ() + 6.5, 90, 15).after(200).shot("m7_light_bridge");
        s.look(BEAM_MIRROR.getX() + 2.5, Y + 1.8, BEAM_MIRROR.getZ() + 3.5, 145, 20).after(10).shot("m7_beam_mirror");
        s.look(WEATHER.getX() + 2.5, Y + 2, WEATHER.getZ() + 2.5, 135, 25).after(10).shot("m7_weather_controller");
        s.look(CHUNK_LOADER.getX() + 2.5, Y + 2, CHUNK_LOADER.getZ() + 2.5, 135, 25).after(10)
                .shot("m7_chunk_loader");
        s.serverNote(level -> "pile driver depth " + ((PileDriverBlockEntity) level.getBlockEntity(PILE_DRIVER))
                .depth());
        s.serverNote(level -> "block filler left " + ((BlockFillerBlockEntity) level.getBlockEntity(BLOCK_FILLER))
                .getItem(0));
        s.look(BLOCK_FILLER.getX() + 3.5, Y + 3, BLOCK_FILLER.getZ() + 3.5, 135, 45).after(10)
                .shot("m7_block_filler");
        s.serverNote(level -> "line builder left " + ((LineBuilderBlockEntity) level.getBlockEntity(LINE_BUILDER))
                .getItem(0));
        s.look(LINE_BUILDER.getX() + 3.5, Y + 4, LINE_BUILDER.getZ() + 6.5, 180, 35).after(10)
                .shot("m7_line_builder");
        s.server(level -> MaterialScenes.player(level).openMenu((LineBuilderBlockEntity) level
                .getBlockEntity(LINE_BUILDER))).after(30).shot("m7_line_builder_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "sonic borer at " + ((SonicBorerBlockEntity) level.getBlockEntity(SONIC_BORER)).pressure()
                + " kPa");
        s.look(SONIC_BORER.getX() - 4.5, Y + 6, SONIC_BORER.getZ() + 9.5, 160, 40).after(10).shot("m7_sonic_borer");
        s.serverNote(level -> "terraformer: " + level.getBiome(TERRAFORMER.offset(12, 0, 12)).getRegisteredName()
                + " at +12, +12, input " + ((TerraformerBlockEntity) level.getBlockEntity(TERRAFORMER)).input());
        s.look(TERRAFORMER.getX() - 13.5, Y + 9, TERRAFORMER.getZ() - 13.5, 315, 30).after(10)
                .shot("m7_terraformer");
        s.look(TERRAFORMER.getX() - 1.5, Y + 2, TERRAFORMER.getZ() - 1.5, 315, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((TerraformerBlockEntity) level
                .getBlockEntity(TERRAFORMER))).after(30).shot("m7_terraformer_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "borer at step " + ((BorerBlockEntity) level.getBlockEntity(BORER)).step());
        s.look(BORER.getX() - 2.5, Y + 4, BORER.getZ() + 6.5, 210, 30).after(10).shot("m7_borer");
        s.look(BORER.getX() - 1.5, Y + 2, BORER.getZ() + 2.5, 210, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((BorerBlockEntity) level.getBlockEntity(BORER)))
                .after(30).shot("m7_borer_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("time set midnight");
        s.look(LAMP.getX() + 8.5, Y + 5, LAMP.getZ() + 8.5, 135, 25).after(40).shot("m7_lamp");
        s.look(LAMP.getX() + 3.5, Y + 3, LAMP.getZ() + 3.5, 135, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((LampBlockEntity) level.getBlockEntity(LAMP)))
                .after(30).shot("m7_lamp_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("time set noon");
        s.look(PILE_DRIVER.getX() + 4.5, Y + 4, PILE_DRIVER.getZ() + 4.5, 135, 40).after(10).shot("m7_pile_driver");
        s.look(BEDROCK_BREAKER.getX() + 1.5, Y + 2, BEDROCK_BREAKER.getZ() + 3.5, 160, 25).after(10)
                .shot("m7_bedrock_breaker");
        s.serverNote(level -> "item pump moved " + ((ChestBlockEntity) level.getBlockEntity(ITEM_PUMP.north()
                .above())).getItem(0) + ", left " + ((ChestBlockEntity) level.getBlockEntity(ITEM_PUMP.south()))
                .getItem(1));
        s.look(ITEM_PUMP.getX() + 3.5, Y + 2.5, ITEM_PUMP.getZ() + 2.5, 120, 25).after(10).shot("m7_item_pump");
        s.server(level -> MaterialScenes.player(level).openMenu((ItemPumpBlockEntity) level
                .getBlockEntity(ITEM_PUMP))).after(30).shot("m7_item_pump_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(WEATHER.getX() + 0.5, Y + 3, WEATHER.getZ() + 3.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((WeatherControllerBlockEntity) level
                .getBlockEntity(WEATHER))).after(30).shot("m7_weather_controller_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("time set midnight");
        s.look(FLOODLIGHT.getX() + 8.5, Y + 7, FLOODLIGHT.getZ() + 17.5, 180, 25).after(40).shot("m7_floodlight");
        s.command("time set noon");
        s.look(WOODCUTTER.getX() + 4.5, Y + 5, WOODCUTTER.getZ() + 10.5, 180, 15).shot("m7_woodcutter");
        s.look(HARVESTER.getX() + 0.5, Y + 3, HARVESTER.getZ() + 5.5, 180, 15).after(6).shot("m7_mob_harvester");
        s.look(BREEDER.getX() + 0.5, Y + 4, BREEDER.getZ() + 7.5, 180, 25).after(10).shot("m7_auto_breeder");
        s.look(BAIT_BOX.getX() + 0.5, Y + 4, BAIT_BOX.getZ() + 8.5, 180, 20).after(10).shot("m7_bait_box");
        s.look(SPAWNER.getX() + 2.5, Y + 3, SPAWNER.getZ() + 4.5, 160, 25).shot("m7_spawner_controller");
        s.look(SPAWNER.getX() + 0.5, Y + 3, SPAWNER.getZ() + 3.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((SpawnerControllerBlockEntity) level
                .getBlockEntity(SPAWNER.above()))).after(30).shot("m7_spawner_controller_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(BREEDER.getX() + 0.5, Y + 2, BREEDER.getZ() + 3.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((AutoBreederBlockEntity) level
                .getBlockEntity(BREEDER))).after(30).shot("m7_auto_breeder_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(AEROSOLIZER.getX() + 0.5, Y + 4, AEROSOLIZER.getZ() + 6.5, 180, 30).shot("m7_aerosolizer");
        s.look(AEROSOLIZER.getX() + 0.5, Y + 2, AEROSOLIZER.getZ() + 3.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((AerosolizerBlockEntity) level
                .getBlockEntity(AEROSOLIZER))).after(30).shot("m7_aerosolizer_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(DEFOLIATOR.getX() + 2.5, Y + 5, DEFOLIATOR.getZ() + 9.5, 180, 20).shot("m7_defoliator");
        s.look(DEFOLIATOR.getX() + 0.5, Y + 3, DEFOLIATOR.getZ() + 4.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((DefoliatorBlockEntity) level
                .getBlockEntity(DEFOLIATOR))).after(30).shot("m7_defoliator_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    private static void build(ServerLevel level) {
        fan(level);
        sprinkler(level);
        lawn(level);
        hydrator(level);
        fertilizer(level);
        woodcutter(level);
        defoliator(level);
        aerosolizer(level);
        harvester(level);
        breeder(level);
        baitBox(level);
        spawner(level);
        igniter(level);
        floodlights(level);
        bridge(level);
        level.setBlockAndUpdate(BEAM_MIRROR, TorsionBlocks.BEAM_MIRROR.get().defaultBlockState()
                .setValue(BeamMirrorBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(WEATHER, TorsionBlocks.WEATHER_CONTROLLER.get().defaultBlockState());
        level.setBlockAndUpdate(CHUNK_LOADER, TorsionBlocks.CHUNK_LOADER.get().defaultBlockState());
        itemPump(level);
        pileDriver(level);
        ProcessingScenes.engine(level, BLOCK_FILLER.west());
        level.setBlockAndUpdate(BLOCK_FILLER, TorsionBlocks.BLOCK_FILLER.get().defaultBlockState());
        ((BlockFillerBlockEntity) level.getBlockEntity(BLOCK_FILLER)).setItem(0, new ItemStack(Items.STONE_BRICKS, 12));
        lineBuilder(level);
        borer(level);
        ProcessingScenes.engine(level, SONIC_BORER.east(2));
        level.setBlockAndUpdate(SONIC_BORER.east(2), level.getBlockState(SONIC_BORER.east(2))
                .setValue(EngineBlock.FACING, Direction.WEST));
        gearbox(level, SONIC_BORER.east(), Direction.WEST, 16, ShaftMaterial.STEEL);
        level.setBlockAndUpdate(SONIC_BORER, TorsionBlocks.SONIC_BORER.get().defaultBlockState()
                .setValue(SonicBorerBlock.FACING, Direction.WEST));
        terraformer(level);
        level.setBlockAndUpdate(LAMP, TorsionBlocks.LAMP.get().defaultBlockState());
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, 600);
        ((LampBlockEntity) level.getBlockEntity(LAMP)).setItem(0, coil);
        level.setBlockAndUpdate(BEDROCK_BREAKER, TorsionBlocks.BEDROCK_BREAKER.get().defaultBlockState()
                .setValue(BedrockBreakerBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(BEDROCK_BREAKER.east(), TorsionBlocks.BEDROCK_SLICE.get().defaultBlockState()
                .setValue(BedrockSliceBlock.FACING, Direction.WEST).setValue(BedrockSliceBlock.STAGE, 8));
        level.setBlockAndUpdate(BEDROCK_BREAKER.east(2), Blocks.BEDROCK.defaultBlockState());
        WeatherControllerBlockEntity weather = (WeatherControllerBlockEntity) level.getBlockEntity(WEATHER);
        weather.setItem(0, new ItemStack(TorsionItems.SILVER_IODIDE.get(), 8));
        weather.setItem(1, new ItemStack(Items.REDSTONE, 8));
        weather.setItem(2, new ItemStack(TorsionItems.SAWDUST.get(), 16));
    }

    /* Across a pit to a wall, from a gas turbine behind it */
    private static void bridge(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(BRIDGE.offset(-2, -4, 1), BRIDGE.offset(2, -1, 10))) {
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(BRIDGE.north(), TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(BRIDGE, TorsionBlocks.LIGHT_BRIDGE.get().defaultBlockState()
                .setValue(LightBridgeBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(BRIDGE.south(12), Blocks.STONE_BRICKS.defaultBlockState());
        level.setBlockAndUpdate(BRIDGE.south(12).above(), Blocks.STONE_BRICKS.defaultBlockState());
    }

    /* East to walls: a beam, a beam through a lens and hidden light, from north to south */
    private static void floodlights(ServerLevel level) {
        floodlight(level, FLOODLIGHT.north(7), 16, true, false);
        floodlight(level, FLOODLIGHT, 9, true, true);
        floodlight(level, FLOODLIGHT.south(7), 16, false, false);
    }

    private static void floodlight(ServerLevel level, BlockPos pos, int wall, boolean beam, boolean lens) {
        ProcessingScenes.engine(level, pos.west());
        level.setBlockAndUpdate(pos.east(wall), Blocks.STONE_BRICKS.defaultBlockState());
        level.setBlockAndUpdate(pos, TorsionBlocks.FLOODLIGHT.get().defaultBlockState()
                .setValue(FloodlightBlock.FACING, Direction.EAST));
        FloodlightBlockEntity be = (FloodlightBlockEntity) level.getBlockEntity(pos);
        if (beam) {
            be.toggleBeam();
        }
        if (lens) {
            be.fitLens();
        }
    }

    /* Blaze powder in a field of oak saplings and a snowman's worth of snow */
    private static void igniter(ServerLevel level) {
        ProcessingScenes.engine(level, IGNITER.west());
        level.setBlockAndUpdate(IGNITER, TorsionBlocks.AREA_IGNITER.get().defaultBlockState());
        AreaIgniterBlockEntity be = (AreaIgniterBlockEntity) level.getBlockEntity(IGNITER);
        be.setItem(0, new ItemStack(Items.BLAZE_POWDER, 32));
        be.setItem(1, new ItemStack(Items.COAL, 20));
        for (int x = -10; x <= 10; x++) {
            for (int z = 3; z <= 14; z++) {
                BlockPos p = IGNITER.offset(x, 0, z);
                level.setBlockAndUpdate(p, (x + z) % 3 == 0 ? Blocks.SNOW_BLOCK.defaultBlockState()
                        : Blocks.HAY_BLOCK.defaultBlockState());
            }
        }
    }

    /* A pig spawner turned from the west, its controller asked for a spawn every 30 s */
    private static void spawner(ServerLevel level) {
        ProcessingScenes.engine(level, SPAWNER.west());
        level.setBlockAndUpdate(SPAWNER, Blocks.SPAWNER.defaultBlockState());
        ((SpawnerBlockEntity) level.getBlockEntity(SPAWNER)).setEntityId(EntityTypes.PIG, level.getRandom());
        level.setBlockAndUpdate(SPAWNER.above(), TorsionBlocks.SPAWNER_CONTROLLER.get().defaultBlockState());
        ((SpawnerControllerBlockEntity) level.getBlockEntity(SPAWNER.above())).setDelay(600);
    }

    /* Carrots draw the pigs in; sticks in the second box drive the cows round it off */
    private static void baitBox(ServerLevel level) {
        BlockPos scare = BAIT_BOX.east(6);
        for (BlockPos p : List.of(BAIT_BOX, scare)) {
            ProcessingScenes.engine(level, p.west());
            level.setBlockAndUpdate(p, TorsionBlocks.BAIT_BOX.get().defaultBlockState());
        }
        ((BaitBoxBlockEntity) level.getBlockEntity(BAIT_BOX)).setItem(0, new ItemStack(Items.CARROT));
        ((BaitBoxBlockEntity) level.getBlockEntity(scare)).setItem(0, new ItemStack(Items.STICK));
        for (int i = 0; i < 3; i++) {
            Animal pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
            pig.snapTo(BAIT_BOX.getX() - 5.5 + 3 * i, Y, BAIT_BOX.getZ() - 5.5, 0, 0);
            level.addFreshEntity(pig);
            Animal cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
            cow.snapTo(scare.getX() - 1.5 + 2 * i, Y, scare.getZ() + 1.5, 0, 0);
            level.addFreshEntity(cow);
        }
    }

    /* Fed wheat and carrots over bevel gears from an engine, with cows and pigs wandering round it */
    private static void breeder(ServerLevel level) {
        ProcessingScenes.engine(level, BREEDER.below().west());
        level.setBlockAndUpdate(BREEDER.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(BREEDER, TorsionBlocks.AUTO_BREEDER.get().defaultBlockState());
        AutoBreederBlockEntity be = (AutoBreederBlockEntity) level.getBlockEntity(BREEDER);
        be.setItem(0, new ItemStack(Items.WHEAT, 40));
        be.setItem(1, new ItemStack(Items.CARROT, 23));
        be.setItem(9, new ItemStack(TorsionItems.CANOLA_HUSKS.get(), 12));
        for (int i = 0; i < 4; i++) {
            Animal a = (i % 2 == 0 ? EntityTypes.COW : EntityTypes.PIG).create(level, EntitySpawnReason.COMMAND);
            a.snapTo(BREEDER.getX() - 4.5 + 3 * i, Y, BREEDER.getZ() - 3.5, 0, 0);
            level.addFreshEntity(a);
        }
    }

    /* One harvester turned by an engine with a cow held in its beam, an idle one beside it with a cow on top */
    private static void harvester(ServerLevel level) {
        ProcessingScenes.engine(level, HARVESTER.west());
        for (BlockPos p : List.of(HARVESTER, HARVESTER.east(3))) {
            level.setBlockAndUpdate(p, TorsionBlocks.MOB_HARVESTER.get().defaultBlockState());
            Cow cow = EntityTypes.COW.create(level, EntitySpawnReason.COMMAND);
            cow.snapTo(p.getX() + 0.5, p.getY() + 1, p.getZ() + 0.5, 180, 0);
            cow.setNoAi(true);
            cow.setInvulnerable(true);
            level.addFreshEntity(cow);
        }
    }

    /* Glass walls round a pen of sheep, the aerosolizer and its engine in one corner of it */
    private static void aerosolizer(ServerLevel level) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 2; z++) {
                for (int y = 0; y <= 2; y++) {
                    if (Math.abs(x) == 4 || z == -4 || z == 2) {
                        level.setBlockAndUpdate(AEROSOLIZER.offset(x, y, z), Blocks.GLASS.defaultBlockState());
                    }
                }
            }
        }
        ProcessingScenes.engine(level, AEROSOLIZER.west());
        level.setBlockAndUpdate(AEROSOLIZER, TorsionBlocks.AEROSOLIZER.get().defaultBlockState());
        AerosolizerBlockEntity be = (AerosolizerBlockEntity) level.getBlockEntity(AEROSOLIZER);
        var potions = List.of(Potions.SWIFTNESS, Potions.SWIFTNESS, Potions.LONG_REGENERATION, Potions.STRENGTH,
                Potions.LEAPING);
        for (int i = 0; i < potions.size(); i++) {
            be.setItem(i, PotionContents.createItemStack(Items.POTION, potions.get(i)));
        }
        for (int i = 0; i < 4; i++) {
            Sheep sheep = EntityTypes.SHEEP.create(level, EntitySpawnReason.COMMAND);
            sheep.snapTo(AEROSOLIZER.getX() - 2.5 + 2 * i, AEROSOLIZER.getY(), AEROSOLIZER.getZ() - 2.5, 0, 0);
            sheep.setNoAi(true);
            level.addFreshEntity(sheep);
        }
    }

    /*
     * On bevel gears over an engine overdriven 16 times, a reach of 32, beside a grown oak in a patch of
     * grass and flowers, a potion waiting and a bottle out
     */
    private static void defoliator(ServerLevel level) {
        var oak = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(TreeFeatures.OAK);
        oak.value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), DEFOLIATOR.offset(4, -1, 0));
        for (int x = -3; x <= 7; x++) {
            for (int z = -3; z <= 4; z++) {
                BlockPos p = DEFOLIATOR.offset(x, -1, z);
                if (level.getBlockState(p).isAir() && level.getRandom().nextInt(3) > 0) {
                    level.setBlockAndUpdate(p, (z + x) % 4 == 0 ? Blocks.POPPY.defaultBlockState()
                            : Blocks.SHORT_GRASS.defaultBlockState());
                }
            }
        }
        BlockPos bevel = DEFOLIATOR.below();
        ProcessingScenes.engine(level, bevel.west(2));
        BlockPos box = bevel.west();
        level.setBlockAndUpdate(box, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack ratio = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        ratio.set(TorsionComponents.RATIO, 16);
        level.getBlockEntity(box).applyComponentsFromItemStack(ratio);
        TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().switchMode(level, box, level.getBlockState(box));
        level.setBlockAndUpdate(bevel, TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(DEFOLIATOR, TorsionBlocks.DEFOLIATOR.get().defaultBlockState());
        DefoliatorBlockEntity be = (DefoliatorBlockEntity) level.getBlockEntity(DEFOLIATOR);
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.NORTH).insert(FluidResource.of(TorsionFluids.POISON.source().get()), 3000, tx);
            tx.commit();
        }
        be.setItem(DefoliatorBlockEntity.POTION, PotionContents.createItemStack(Items.POTION, Potions.POISON));
    }

    /*
     * Two woodcutters, saws to the east, at two grown oaks: the west one idle, the east one on an engine with a
     * chest under it, so that by the shot its tree is down and replanted
     */
    private static void woodcutter(ServerLevel level) {
        var oak = level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOrThrow(TreeFeatures.OAK);
        for (int i = 0; i < 2; i++) {
            BlockPos at = WOODCUTTER.offset(7 * i, 0, 0);
            oak.value().place(level, level.getChunkSource().getGenerator(), level.getRandom(), at.east());
            level.setBlockAndUpdate(at, TorsionBlocks.WOODCUTTER.get().defaultBlockState()
                    .setValue(WoodcutterBlock.FACING, Direction.WEST));
            ((WoodcutterBlockEntity) level.getBlockEntity(at)).setSaplings(new ItemStack(Items.OAK_SAPLING, 8));
        }
        BlockPos far = WOODCUTTER.offset(7, 0, 0);
        ProcessingScenes.engine(level, far.west());
        level.setBlockAndUpdate(far.below(), Blocks.CHEST.defaultBlockState());
    }

    /* On bevel gears turned by a DC engine, a reach of 4, amid wheat sown just before the shot */
    private static void fertilizer(ServerLevel level) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos p = FERTILIZER.offset(x, -1, z);
                if (z == 0 && x <= 0) {
                    continue;
                }
                level.setBlockAndUpdate(p.below(), Blocks.FARMLAND.defaultBlockState()
                        .setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
                level.setBlockAndUpdate(p, Blocks.WHEAT.defaultBlockState());
            }
        }
        BlockPos bevel = FERTILIZER.below();
        level.setBlockAndUpdate(bevel.west(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(bevel.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(bevel, TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(FERTILIZER, TorsionBlocks.FERTILIZER.get().defaultBlockState());
        FertilizerBlockEntity be = (FertilizerBlockEntity) level.getBlockEntity(FERTILIZER);
        be.water(4000);
        be.setItem(0, new ItemStack(Items.BONE_MEAL, 64));
        be.setItem(1, new ItemStack(Items.BONE_MEAL, 23));
        be.setItem(2, new ItemStack(TorsionItems.COMPOST.get(), 40));
    }

    /* Sunk in a dry potato field, fed by a pipe from a reservoir beside it */
    private static void hydrator(ServerLevel level) {
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                BlockPos p = HYDRATOR.offset(x, 0, z);
                level.setBlockAndUpdate(p, Blocks.FARMLAND.defaultBlockState());
                level.setBlockAndUpdate(p.above(), ((CropBlock) Blocks.POTATOES).getStateForAge(2));
            }
        }
        level.setBlockAndUpdate(HYDRATOR, TorsionBlocks.HYDRATOR.get().defaultBlockState());
        level.setBlockAndUpdate(HYDRATOR.above(), TorsionBlocks.PIPE.get().defaultBlockState());
        level.setBlockAndUpdate(HYDRATOR.above(2), TorsionBlocks.RESERVOIR.get().defaultBlockState());
        ((ReservoirBlockEntity) level.getBlockEntity(HYDRATOR.above(2))).fill(Fluids.WATER, 64000);
    }

    /* On a pipe sunk in the ground from under a reservoir, among beds of carrots */
    private static void lawn(ServerLevel level) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos p = LAWN.offset(x, 0, z);
                if (Math.abs(x) <= 1 && Math.abs(z) <= 1) {
                    continue;
                }
                level.setBlockAndUpdate(p.below(), Blocks.FARMLAND.defaultBlockState());
                level.setBlockAndUpdate(p, ((CropBlock) Blocks.CARROTS).getStateForAge(0));
            }
        }
        for (int x = 0; x <= 2; x++) {
            level.setBlockAndUpdate(LAWN.below().east(x), TorsionBlocks.PIPE.get().defaultBlockState());
        }
        level.setBlockAndUpdate(LAWN, TorsionBlocks.LAWN_SPRINKLER.get().defaultBlockState());
        level.setBlockAndUpdate(LAWN.east(2), TorsionBlocks.RESERVOIR.get().defaultBlockState());
        ((ReservoirBlockEntity) level.getBlockEntity(LAWN.east(2))).fill(Fluids.WATER, 64000);
    }

    /* Under a reservoir, over a dry field of young wheat with a strip of dry farmland through it */
    private static void sprinkler(ServerLevel level) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                BlockPos p = SPRINKLER.offset(x, -3, z);
                level.setBlockAndUpdate(p.below(), Blocks.FARMLAND.defaultBlockState());
                if (z != 0) {
                    level.setBlockAndUpdate(p, ((CropBlock) Blocks.WHEAT).getStateForAge(1));
                }
            }
        }
        level.setBlockAndUpdate(SPRINKLER, TorsionBlocks.SPRINKLER.get().defaultBlockState());
        level.setBlockAndUpdate(SPRINKLER.above(), TorsionBlocks.PIPE.get().defaultBlockState());
        level.setBlockAndUpdate(SPRINKLER.above(2), TorsionBlocks.RESERVOIR.get().defaultBlockState());
        ((ReservoirBlockEntity) level.getBlockEntity(SPRINKLER.above(2))).fill(Fluids.WATER, 64000);
    }

    /* Blowing east over ripe wheat, short grass and a hedge of leaves */
    private static void fan(ServerLevel level) {
        ProcessingScenes.engine(level, FAN.west());
        level.setBlockAndUpdate(FAN, TorsionBlocks.FAN.get().defaultBlockState()
                .setValue(FanBlock.FACING, Direction.EAST));
        for (int x = 1; x <= 9; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos p = FAN.offset(x, 0, z);
                if (x == 5 && z == 0) {
                    level.setBlockAndUpdate(p.below(), Blocks.WATER.defaultBlockState());
                    continue;
                }
                boolean crop = x < 5;
                level.setBlockAndUpdate(p.below(), (crop ? Blocks.FARMLAND : Blocks.GRASS_BLOCK).defaultBlockState());
                level.setBlockAndUpdate(p, crop ? ((CropBlock) Blocks.WHEAT).getStateForAge(7)
                        : Blocks.SHORT_GRASS.defaultBlockState());
            }
        }
        for (int z = -1; z <= 1; z++) {
            level.setBlockAndUpdate(FAN.offset(10, 0, z), Blocks.OAK_LEAVES.defaultBlockState()
                    .setValue(LeavesBlock.PERSISTENT, true));
        }
    }

    private static void itemPump(ServerLevel level) {
        level.setBlockAndUpdate(ITEM_PUMP.south(), Blocks.CHEST.defaultBlockState());
        ChestBlockEntity source = (ChestBlockEntity) level.getBlockEntity(ITEM_PUMP.south());
        source.setItem(0, new ItemStack(Items.COBBLESTONE, 32));
        source.setItem(1, new ItemStack(Items.DIRT, 8));
        level.setBlockAndUpdate(ITEM_PUMP, TorsionBlocks.ITEM_PUMP.get().defaultBlockState()
                .setValue(ItemPumpBlock.FACING, Direction.NORTH));
        ((ItemPumpBlockEntity) level.getBlockEntity(ITEM_PUMP)).setFilter(0, new ItemStack(Items.DIRT));
        level.setBlockAndUpdate(ITEM_PUMP.north(), TorsionBlocks.ITEM_PUMP.get().defaultBlockState()
                .setValue(ItemPumpBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(ITEM_PUMP.north().above(), Blocks.CHEST.defaultBlockState());
        ProcessingScenes.engine(level, ITEM_PUMP.west());
    }

    private static void pileDriver(ServerLevel level) {
        ProcessingScenes.engine(level, PILE_DRIVER.west(4));
        int[] ratios = {16, 16, 2};
        for (int i = 0; i < ratios.length; i++) {
            BlockPos at = PILE_DRIVER.west(3 - i);
            level.setBlockAndUpdate(at, TorsionBlocks.GEARBOXES.get(ShaftMaterial.BEDROCK).get().defaultBlockState()
                    .setValue(GearboxBlock.FACING, Direction.EAST));
            ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.BEDROCK).get());
            stack.set(TorsionComponents.RATIO, ratios[i]);
            level.getBlockEntity(at).applyComponentsFromItemStack(stack);
        }
        level.setBlockAndUpdate(PILE_DRIVER, TorsionBlocks.PILE_DRIVER.get().defaultBlockState()
                .setValue(PileDriverBlock.AXIS, Direction.Axis.X));
    }

    private static void lineBuilder(ServerLevel level) {
        ProcessingScenes.engine(level, LINE_BUILDER.west(2));
        level.setBlockAndUpdate(LINE_BUILDER.west(), TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack ratio = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        ratio.set(TorsionComponents.RATIO, 4);
        ratio.set(TorsionComponents.LUBRICANT, 1000);
        level.getBlockEntity(LINE_BUILDER.west()).applyComponentsFromItemStack(ratio);
        level.setBlockAndUpdate(LINE_BUILDER, TorsionBlocks.LINE_BUILDER.get().defaultBlockState()
                .setValue(LineBuilderBlock.FACING, Direction.EAST));
        for (int i = 1; i <= 3; i++) {
            level.setBlockAndUpdate(LINE_BUILDER.east(i), Blocks.STONE.defaultBlockState());
        }
        LineBuilderBlockEntity be = (LineBuilderBlockEntity) level.getBlockEntity(LINE_BUILDER);
        be.setItem(0, new ItemStack(Items.MOSSY_COBBLESTONE, 6));
    }

    private static void borer(ServerLevel level) {
        ProcessingScenes.engine(level, BORER.west(2));
        level.setBlockAndUpdate(BORER.west(), TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack ratio = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        ratio.set(TorsionComponents.RATIO, 4);
        ratio.set(TorsionComponents.LUBRICANT, 1000);
        level.getBlockEntity(BORER.west()).applyComponentsFromItemStack(ratio);
        for (BlockPos p : BlockPos.betweenClosed(BORER.offset(1, 0, -3), BORER.offset(5, 4, 3))) {
            level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(BORER, TorsionBlocks.BORER.get().defaultBlockState()
                .setValue(BorerBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(BORER.above(), Blocks.CHEST.defaultBlockState());
        BorerBlockEntity be = (BorerBlockEntity) level.getBlockEntity(BORER);
        for (int i = 2; i <= 4; i++) {
            for (int j = 2; j <= 4; j++) {
                be.setCut(i, j, true);
            }
        }
    }

    static void gearbox(ServerLevel level, BlockPos pos, Direction out, int ratio, ShaftMaterial m) {
        level.setBlockAndUpdate(pos, TorsionBlocks.GEARBOXES.get(m).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, out));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
        stack.set(TorsionComponents.RATIO, ratio);
        stack.set(TorsionComponents.LUBRICANT, 1000);
        level.getBlockEntity(pos).applyComponentsFromItemStack(stack);
    }

    private static void terraformer(ServerLevel level) {
        BlockPos turbine = TERRAFORMER.west(2);
        level.setBlockAndUpdate(turbine, TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        for (int i = 0; i < 8; i++) {
            ((EngineBlockEntity) level.getBlockEntity(turbine)).use(new ItemStack(TorsionFluids.JET_FUEL.bucket()
                    .get()), MaterialScenes.player(level), InteractionHand.OFF_HAND);
        }
        retag(level, turbine, tag -> tag.putIntArray("output", new int[] {1024, 65536}));
        gearbox(level, TERRAFORMER.west(), Direction.EAST, 16, ShaftMaterial.BEDROCK);
        retag(level, TERRAFORMER.west(), tag -> tag.putBoolean("torque_mode", false));
        level.setBlockAndUpdate(TERRAFORMER, TorsionBlocks.TERRAFORMER.get().defaultBlockState());
        TerraformerBlockEntity be = (TerraformerBlockEntity) level.getBlockEntity(TERRAFORMER);
        be.setItem(0, new ItemStack(Items.SNOW_BLOCK, 64));
        be.setItem(1, new ItemStack(Items.SNOW_BLOCK, 64));
        be.setItem(2, new ItemStack(Items.OAK_SAPLING, 16));
        be.setItem(3, new ItemStack(Items.DIAMOND));
        be.aim(Biomes.SNOWY_PLAINS);
        level.setBlockAndUpdate(TERRAFORMER.south(), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    /* Rewrites a block entity's saved state, for what no method sets: a turbine already up to speed */
    static void retag(ServerLevel level, BlockPos pos, Consumer<CompoundTag> edit) {
        BlockEntity be = level.getBlockEntity(pos);
        CompoundTag tag = be.saveWithoutMetadata(level.registryAccess());
        edit.accept(tag);
        be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
    }
}
