/*
 * Client scenes for the engines past the DC engine
 *
 * Built at z = 84 and beyond, clear of the earlier scenes.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.engine.EngineControlUnitBlockEntity;
import dev.execant.torsion.engine.GasTurbineBlockEntity;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.MagnetizerBlock;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.ShaftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ObserverBlock;

final class EngineScenes {
    private static final int Y = -60;
    private static final int Z = 84;
    private static final BlockPos STEAM = new BlockPos(2, Y + 2, Z);
    /* Facing west, so the wind comes from the open land to the east */
    private static final BlockPos WIND = new BlockPos(8, Y + 2, Z + 4);
    private static final BlockPos GASOLINE = new BlockPos(2, Y + 1, Z + 8);
    private static final BlockPos PERFORMANCE = new BlockPos(5, Y + 1, Z + 8);
    /* Charges the cores AC engines run on */
    private static final BlockPos MAGNETIZER = new BlockPos(1, Y + 1, Z + 12);
    /* Driven by two observers watching each other, a two-tick clock */
    private static final BlockPos AC = new BlockPos(6, Y + 1, Z + 12);
    private static final BlockPos MICROTURBINE = new BlockPos(10, Y + 1, Z + 8);
    private static final BlockPos GAS_TURBINE = new BlockPos(12, Y + 1, Z + 12);
    /* On the ground, clear of the wind engine's air; its water falls 16 blocks down a glass shaft */
    private static final BlockPos HYDRO = new BlockPos(16, Y, Z - 4);
    private static final int FALL = 16;
    /* A gasoline engine at half speed over a control unit fed by fuel line */
    private static final BlockPos ECU = new BlockPos(16, Y + 1, Z + 8);

    /* Torsion's sounds the client resolved and played while the scenes ran */
    private static final Set<String> HEARD = new TreeSet<>();

    private EngineScenes() {
    }

    static void add(Script s) {
        s.command("fill -4 " + Y + " " + (Z - 4) + " 20 " + (Y + 8) + " " + (Z + 8) + " air")
                .server(EngineScenes::build)
                .after(100)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle())
                .client(mc -> mc.getSoundManager().addListener((sound, events, range) -> {
                    if (sound.getIdentifier().getNamespace().equals(Torsion.MODID)) {
                        HEARD.add(sound.getIdentifier().getPath());
                    }
                }));
        s.serverNote(level -> "steam engine: " + ((DriveBlockEntity) level.getBlockEntity(STEAM)).output()
                + " at " + ((EngineBlockEntity) level.getBlockEntity(STEAM)).temperature() + " C");
        s.look(STEAM.getX() + 3.5, Y + 3.5, STEAM.getZ() + 3.5, 135, 25).shot("m4_steam_engine");
        s.server(level -> MaterialScenes.player(level).openMenu((EngineBlockEntity) level.getBlockEntity(STEAM),
                buf -> buf.writeEnum(((EngineBlockEntity) level.getBlockEntity(STEAM)).type())))
                .after(30).shot("m4_steam_engine_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "wind engine: " + ((DriveBlockEntity) level.getBlockEntity(WIND)).output());
        s.look(WIND.getX() + 5.5, Y + 4, WIND.getZ() + 5.5, 135, 15).shot("m4_wind_engine");
        s.serverNote(level -> "gasoline engine: " + ((DriveBlockEntity) level.getBlockEntity(GASOLINE)).output()
                + ", performance engine: " + ((DriveBlockEntity) level.getBlockEntity(PERFORMANCE)).output());
        s.look(GASOLINE.getX() + 1.5, Y + 3.5, GASOLINE.getZ() + 4.5, 160, 30).shot("m4_combustion_engines");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (EngineBlockEntity) level.getBlockEntity(PERFORMANCE), buf -> buf.writeEnum(EngineType.PERFORMANCE)))
                .after(30).shot("m4_performance_engine_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "AC engine: " + ((DriveBlockEntity) level.getBlockEntity(AC)).output());
        s.look(MAGNETIZER.getX() + 2.5, Y + 3, MAGNETIZER.getZ() + 2.5, 135, 30).shot("m4_magnetizer");
        s.look(AC.getX() + 2.5, Y + 3, AC.getZ() + 3.5, 145, 30).shot("m4_ac_engine");
        s.serverNote(level -> "microturbine: " + ((DriveBlockEntity) level.getBlockEntity(MICROTURBINE)).output());
        s.look(MICROTURBINE.getX() - 1.5, Y + 3, MICROTURBINE.getZ() + 3.5, 220, 30).shot("m4_microturbine");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (EngineBlockEntity) level.getBlockEntity(MICROTURBINE), buf -> buf.writeEnum(EngineType.MICROTURBINE)))
                .after(30).shot("m4_microturbine_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "gas turbine: " + ((DriveBlockEntity) level.getBlockEntity(GAS_TURBINE)).output()
                + ", damage " + ((GasTurbineBlockEntity) level.getBlockEntity(GAS_TURBINE)).damage()
                + " at " + ((EngineBlockEntity) level.getBlockEntity(GAS_TURBINE)).temperature() + " C");
        s.look(GAS_TURBINE.getX() + 0.5, Y + 3.5, GAS_TURBINE.getZ() - 3.5, 0, 30).shot("m4_gas_turbine");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (EngineBlockEntity) level.getBlockEntity(GAS_TURBINE), buf -> buf.writeEnum(EngineType.GAS_TURBINE)))
                .after(30).shot("m4_gas_turbine_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "hydrokinetic engine: " + ((DriveBlockEntity) level.getBlockEntity(HYDRO)).output());
        s.look(HYDRO.getX() + 4.5, Y + 4, HYDRO.getZ() - 3.5, 45, 20).shot("m4_hydrokinetic_engine");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (MagnetizerBlockEntity) level.getBlockEntity(MAGNETIZER))).after(30).shot("m4_magnetizer_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "controlled engine: " + ((DriveBlockEntity) level.getBlockEntity(ECU.above())).output());
        s.look(ECU.getX() + 2.5, Y + 3.5, ECU.getZ() + 2.5, 135, 30).shot("m4_engine_control_unit");
        s.server(level -> MaterialScenes.player(level)
                .openMenu((EngineControlUnitBlockEntity) level.getBlockEntity(ECU)))
                .after(30).shot("m4_engine_control_unit_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.note(mc -> "engine sounds heard: " + String.join(", ", HEARD));
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    private static void build(ServerLevel level) {
        hydro(level);
        level.setBlockAndUpdate(ECU, TorsionBlocks.ENGINE_CONTROL_UNIT.get().defaultBlockState());
        level.setBlockAndUpdate(ECU.above(), TorsionBlocks.GASOLINE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        ((EngineControlUnitBlockEntity) level.getBlockEntity(ECU)).select(EngineControlUnitBlockEntity.Setting.MEDIUM);
        level.setBlockAndUpdate(ECU.south(), TorsionBlocks.FUEL_LINE.get().defaultBlockState());
        ((FluidPipeBlockEntity) level.getBlockEntity(ECU.south())).fill(TorsionFluids.ETHANOL.source().get(), 8000);
        level.setBlockAndUpdate(ECU.above().east(), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(GAS_TURBINE, TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        for (int i = 0; i < 40; i++) {
            ((EngineBlockEntity) level.getBlockEntity(GAS_TURBINE)).use(
                    new ItemStack(TorsionFluids.JET_FUEL.bucket().get()), MaterialScenes.player(level),
                    InteractionHand.OFF_HAND);
        }
        level.setBlockAndUpdate(GAS_TURBINE.east(), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        ItemEntity gravel = new ItemEntity(level, GAS_TURBINE.getX() - 3.5, GAS_TURBINE.getY(),
                GAS_TURBINE.getZ() + 0.5, new ItemStack(Items.GRAVEL));
        level.addFreshEntity(gravel);
        level.setBlockAndUpdate(MICROTURBINE, TorsionBlocks.MICROTURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        for (int i = 0; i < 40; i++) {
            ((EngineBlockEntity) level.getBlockEntity(MICROTURBINE)).use(
                    new ItemStack(TorsionFluids.JET_FUEL.bucket().get()), MaterialScenes.player(level),
                    InteractionHand.OFF_HAND);
        }
        level.setBlockAndUpdate(MICROTURBINE.east(), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(AC, TorsionBlocks.AC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        ItemStack charged = new ItemStack(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.STEEL).get());
        MagnetizerBlockEntity.magnetize(charged, 40);
        ((EngineBlockEntity) level.getBlockEntity(AC)).items().setItem(0, charged);
        level.setBlockAndUpdate(AC.east(), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(AC.north(), Blocks.OBSERVER.defaultBlockState()
                .setValue(ObserverBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(AC.north(2), Blocks.OBSERVER.defaultBlockState()
                .setValue(ObserverBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(MAGNETIZER, TorsionBlocks.MAGNETIZER.get().defaultBlockState()
                .setValue(MagnetizerBlock.FACING, Direction.EAST));
        ItemStack core = new ItemStack(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.STEEL).get());
        MagnetizerBlockEntity.magnetize(core, 12);
        ((MagnetizerBlockEntity) level.getBlockEntity(MAGNETIZER)).slot().setItem(0, core);
        level.setBlockAndUpdate(MAGNETIZER.east(), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(ShaftBlock.FACING, Direction.WEST));
        for (BlockPos pos : new BlockPos[] {GASOLINE, PERFORMANCE}) {
            Block block = pos == GASOLINE ? TorsionBlocks.GASOLINE_ENGINE.get()
                    : TorsionBlocks.PERFORMANCE_ENGINE.get();
            level.setBlockAndUpdate(pos, block.defaultBlockState().setValue(EngineBlock.FACING, Direction.EAST));
            EngineBlockEntity be = (EngineBlockEntity) level.getBlockEntity(pos);
            be.items().setItem(0, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 8));
            if (pos == PERFORMANCE) {
                be.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 6));
                for (int i = 0; i < 12; i++) {
                    be.use(new ItemStack(Items.WATER_BUCKET), MaterialScenes.player(level), InteractionHand.OFF_HAND);
                }
            }
            level.setBlockAndUpdate(pos.east(), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                    .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        }
        level.setBlockAndUpdate(WIND, TorsionBlocks.WIND_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.WEST));
        for (int x = 1; x <= 3; x++) {
            level.setBlockAndUpdate(WIND.west(x), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                    .defaultBlockState().setValue(ShaftBlock.FACING, Direction.WEST));
        }
        level.setBlockAndUpdate(STEAM.below(2), Blocks.NETHERRACK.defaultBlockState());
        level.setBlockAndUpdate(STEAM.below(), Blocks.FIRE.defaultBlockState());
        level.setBlockAndUpdate(STEAM, TorsionBlocks.STEAM_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity steam = (EngineBlockEntity) level.getBlockEntity(STEAM);
        for (int i = 0; i < 20; i++) {
            steam.use(new ItemStack(Items.WATER_BUCKET), MaterialScenes.player(level), InteractionHand.OFF_HAND);
        }
        steam.addTemperature(0);
        steam.addTemperature(110 - steam.temperature());
        for (int x = 1; x <= 3; x++) {
            level.setBlockAndUpdate(STEAM.east(x), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                    .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        }
    }

    /*
     * The wheel's sweep runs north-south through the engine; the column stands at
     * its south end. Glass closes in the sweep and the column so the water stays put.
     */
    private static void hydro(ServerLevel level) {
        Set<BlockPos> wet = new HashSet<>();
        for (int d = -1; d <= 1; d++) {
            for (int h = -1; h <= 1; h++) {
                wet.add(HYDRO.south(d).above(h));
            }
        }
        for (int h = 0; h < FALL; h++) {
            wet.add(HYDRO.south().above(h));
        }
        BlockPos shaft = HYDRO.east();
        for (BlockPos c : wet) {
            level.setBlockAndUpdate(c, Blocks.AIR.defaultBlockState());
        }
        for (BlockPos c : wet) {
            for (Direction d : Direction.values()) {
                BlockPos n = c.relative(d);
                if (!wet.contains(n) && !n.equals(shaft) && level.getBlockState(n).isAir()) {
                    level.setBlockAndUpdate(n, Blocks.GLASS.defaultBlockState());
                }
            }
        }
        level.setBlockAndUpdate(HYDRO, TorsionBlocks.HYDROKINETIC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(shaft, TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        for (int h = 0; h < FALL; h++) {
            level.setBlockAndUpdate(HYDRO.south().above(h), Blocks.WATER.defaultBlockState());
        }
        ((EngineBlockEntity) level.getBlockEntity(HYDRO)).use(new ItemStack(TorsionFluids.LUBRICANT.bucket().get()),
                MaterialScenes.player(level), InteractionHand.OFF_HAND);
    }
}
