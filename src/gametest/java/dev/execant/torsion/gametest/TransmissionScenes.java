/*
 * Client scenes for the transmission machines: flywheels, splitter, clutches
 *
 * Built at z = 60 and beyond, clear of the earlier scenes.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.AccumulatorBlock;
import dev.execant.torsion.transmission.AccumulatorBlockEntity;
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
import dev.execant.torsion.transmission.PowerBusBlockEntity;
import dev.execant.torsion.transmission.PulleyBlock;
import dev.execant.torsion.transmission.PulleyBlockEntity;
import dev.execant.torsion.transmission.SelectorClutchBlock;
import dev.execant.torsion.transmission.SelectorClutchBlockEntity;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.transmission.SplitterBlock;
import dev.execant.torsion.transmission.SplitterBlockEntity;
import dev.execant.torsion.transmission.WinderBlock;
import dev.execant.torsion.transmission.WinderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

final class TransmissionScenes {
    private static final int Y = -60;
    private static final int Z = 62;
    private static final BlockPos SPLITTER = new BlockPos(4, Y, Z + 8);
    private static final BlockPos SELECTOR = new BlockPos(9, Y, Z + 8);
    private static final BlockPos DISTRIBUTION = new BlockPos(15, Y, Z + 8);
    private static final BlockPos CVT = new BlockPos(19, Y, Z + 6);
    private static final BlockPos ACCUMULATOR = new BlockPos(16, Y, Z + 5);
    private static final BlockPos BELT = new BlockPos(-2, Y, Z - 4);
    private static final BlockPos WINDER = new BlockPos(13, Y, Z + 5);
    private static final BlockPos BUS = new BlockPos(6, Y, Z - 4);
    private static final BlockPos CHAIN = new BlockPos(-2, Y, Z - 1);
    /* High enough for the nether, whose matching block is at an eighth of x and z */
    private static final BlockPos PORTAL = new BlockPos(9, 64, 72);
    private static final BlockPos NETHER_PORTAL = new BlockPos(1, 64, 9);

    private TransmissionScenes() {
    }

    static void add(Script s) {
        s.command("fill -4 " + Y + " 56 20 " + (Y + 8) + " 70 air")
                .server(TransmissionScenes::build)
                .after(100)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.serverNote(level -> "spinning flywheel output: "
                + ((DriveBlockEntity) level.getBlockEntity(new BlockPos(3, Y, Z + 3))).output());
        s.look(7.5, Y + 2.2, Z - 5.5, 0, 20).shot("m3_flywheels");
        s.serverNote(level -> "belt output: " + output(level, BELT.above(3).east()) + ", chain output: "
                + output(level, CHAIN.south(3).east()));
        s.look(2.5, Y + 3, Z - 6, 42, 17).shot("m3_pulleys");
        s.look(0.5, Y + 1.2, Z + 4.5, 153, 17).shot("m3_dynamometer");
        s.serverNote(level -> "bus outputs: " + output(level, BUS.north()) + " north, "
                + output(level, BUS.east()) + " east");
        s.look(BUS.getX() + 3.5, Y + 2.5, BUS.getZ() + 3.5, 135, 30).shot("m3_power_bus");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (PowerBusBlockEntity) level.getBlockEntity(BUS))).after(30).shot("m3_power_bus_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "split outputs: " + output(level, SPLITTER.east()) + " in line, "
                + output(level, SPLITTER.north()) + " branch");
        s.look(SPLITTER.getX() + 0.5, Y + 2.6, SPLITTER.getZ() + 3.5, 180, 30).shot("m3_splitter");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (SplitterBlockEntity) level.getBlockEntity(SPLITTER))).after(30).shot("m3_splitter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu(
                (SelectorClutchBlockEntity) level.getBlockEntity(SELECTOR))).after(30).shot("m3_selector_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        /* Menus close on the server when the player is more than 8 blocks away */
        s.look(DISTRIBUTION.getX() + 0.5, Y + 2.6, DISTRIBUTION.getZ() + 3.5, 180, 30).shot("m3_clutches");
        s.server(level -> MaterialScenes.player(level).openMenu(
                (DistributionClutchBlockEntity) level.getBlockEntity(DISTRIBUTION))).after(20);
        s.client(mc -> ClientPacketDistributor.sendToServer(new SetValuePayload(
                mc.player.containerMenu.containerId, Direction.NORTH.get2DDataValue(), 3))).after(30);
        s.serverNote(level -> "distribution outputs: " + output(level, DISTRIBUTION.north()) + " north, "
                + output(level, DISTRIBUTION.east()) + " in line");
        s.shot("m3_distribution_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu(
                (CvtBlockEntity) level.getBlockEntity(CVT))).after(30).shot("m3_cvt_screen");
        s.serverNote(level -> "cvt output: " + output(level, CVT.east()));
        s.serverNote(level -> {
            ServerLevel nether = level.getServer().getLevel(Level.NETHER);
            return "through the portal: " + output(nether, NETHER_PORTAL.south()) + ", then "
                    + output(nether, NETHER_PORTAL.south(2));
        });
        s.look(13.5, 66, 67, 35, 12).shot("m3_portal_shaft");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu(
                (AccumulatorBlockEntity) level.getBlockEntity(ACCUMULATOR))).after(30).shot("m3_accumulator_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> MaterialScenes.player(level).openMenu(
                (WinderBlockEntity) level.getBlockEntity(WINDER))).after(30).shot("m3_winder_screen");
        s.serverNote(level -> "winder input: " + ((WinderBlockEntity) level.getBlockEntity(WINDER)).input());
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    private static Drive output(ServerLevel level, BlockPos pos) {
        return ((DriveBlockEntity) level.getBlockEntity(pos)).output();
    }

    /* An engine through a 16:1 gearbox into a splitter sharing 3:1 */
    private static void splitter(ServerLevel level) {
        BlockPos engine = SPLITTER.west(2);
        level.setBlockAndUpdate(engine.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        gearbox(level, engine.east());
        level.setBlockAndUpdate(SPLITTER, TorsionBlocks.SPLITTER.get().defaultBlockState()
                .setValue(SplitterBlock.FACING, Direction.EAST).setValue(SplitterBlock.BEND, Direction.NORTH));
        ((SplitterBlockEntity) level.getBlockEntity(SPLITTER)).setRatio(4);
        for (Direction d : new Direction[] {Direction.EAST, Direction.NORTH}) {
            shaft(level, SPLITTER.relative(d), d);
        }

        BlockPos engine2 = SELECTOR.west();
        level.setBlockAndUpdate(engine2.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine2, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(SELECTOR, TorsionBlocks.SELECTOR_CLUTCH.get().defaultBlockState()
                .setValue(SelectorClutchBlock.INPUT, Direction.WEST));
        SelectorClutchBlockEntity be = (SelectorClutchBlockEntity) level.getBlockEntity(SELECTOR);
        for (int i = 0; i < 3; i++) {
            be.cycle(0);
        }
        shaft(level, SELECTOR.north(), Direction.NORTH);

        BlockPos engine3 = DISTRIBUTION.west();
        level.setBlockAndUpdate(engine3.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine3, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(DISTRIBUTION, TorsionBlocks.DISTRIBUTION_CLUTCH.get().defaultBlockState()
                .setValue(DistributionClutchBlock.INPUT, Direction.WEST));
        ((DistributionClutchBlockEntity) level.getBlockEntity(DISTRIBUTION)).toggle(Direction.NORTH);
        shaft(level, DISTRIBUTION.north(), Direction.NORTH);
        shaft(level, DISTRIBUTION.east(), Direction.EAST);

        BlockPos engine4 = CVT.west();
        level.setBlockAndUpdate(engine4.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine4, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(CVT, TorsionBlocks.CVT.get().defaultBlockState()
                .setValue(CvtBlock.FACING, Direction.EAST));
        CvtBlockEntity cvt = (CvtBlockEntity) level.getBlockEntity(CVT);
        for (int i : new int[] {0, 1, 2, CvtBlockEntity.BELTS - 1}) {
            cvt.belts().setItem(i, new ItemStack(TorsionItems.DRIVE_BELT.get()));
        }
        cvt.addLubricant(1000);
        cvt.setRatio(-4);
        shaft(level, CVT.east(), Direction.EAST);

        level.setBlockAndUpdate(ACCUMULATOR, TorsionBlocks.BEDROCK_ACCUMULATOR.get().defaultBlockState()
                .setValue(AccumulatorBlock.FACING, Direction.EAST));
        ItemStack spring = new ItemStack(TorsionItems.BEDROCK_ACCUMULATOR.get());
        spring.set(TorsionComponents.STORED_ENERGY, 20 * 3_456_789_000L);
        AccumulatorBlockEntity acc = (AccumulatorBlockEntity) level.getBlockEntity(ACCUMULATOR);
        acc.applyComponentsFromItemStack(spring);
        acc.setRelease(512, 64);
    }

    private static void shaft(ServerLevel level, BlockPos pos, Direction out) {
        level.setBlockAndUpdate(pos, TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(ShaftBlock.FACING, out));
    }

    private static void gearbox(ServerLevel level, BlockPos box) {
        level.setBlockAndUpdate(box, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        stack.set(TorsionComponents.RATIO, 16);
        stack.set(TorsionComponents.LUBRICANT, 24000);
        ((GearboxBlockEntity) level.getBlockEntity(box)).applyComponentsFromItemStack(stack);
    }

    /* An engine into a driving pulley, belted to a driven one at {@code far} that turns a shaft east */
    private static void belted(ServerLevel level, BlockPos driver, BlockPos far, PulleyBlock block) {
        BlockPos engine = driver.west();
        level.setBlockAndUpdate(engine.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(driver, block.defaultBlockState().setValue(PulleyBlock.FACING, Direction.WEST));
        level.setBlockAndUpdate(far, block.defaultBlockState().setValue(PulleyBlock.FACING, Direction.EAST)
                .setValue(PulleyBlock.DRIVEN, true));
        shaft(level, far.east(), Direction.EAST);
        ((PulleyBlockEntity) level.getBlockEntity(driver)).link((PulleyBlockEntity) level.getBlockEntity(far));
    }

    /* Lit portals in the air on both sides, an engine driving a shaft into one and two shafts past the other */
    private static void portal(ServerLevel level) {
        ServerLevel nether = level.getServer().getLevel(Level.NETHER);
        nether.setChunkForced(NETHER_PORTAL.getX() >> 4, NETHER_PORTAL.getZ() >> 4, true);
        lit(level, PORTAL);
        lit(nether, NETHER_PORTAL);
        shaft(level, PORTAL.north(), Direction.SOUTH);
        level.setBlockAndUpdate(PORTAL.north(2), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(PORTAL.north(3), Blocks.REDSTONE_BLOCK.defaultBlockState());
        shaft(nether, NETHER_PORTAL.south(), Direction.SOUTH);
        shaft(nether, NETHER_PORTAL.south(2), Direction.SOUTH);
    }

    /* The whole frame first: a portal block next to an unfinished frame goes out */
    private static void lit(ServerLevel level, BlockPos corner) {
        for (int x = -1; x <= 2; x++) {
            for (int y = -1; y <= 3; y++) {
                if (x == -1 || x == 2 || y == -1 || y == 3) {
                    level.setBlockAndUpdate(corner.offset(x, y, 0), Blocks.OBSIDIAN.defaultBlockState());
                }
            }
        }
        for (int x = 0; x <= 1; x++) {
            for (int y = 0; y <= 2; y++) {
                level.setBlockAndUpdate(corner.offset(x, y, 0), Blocks.NETHER_PORTAL.defaultBlockState());
            }
        }
    }

    private static void build(ServerLevel level) {
        portal(level);
        belted(level, BELT, BELT.above(3), TorsionBlocks.PULLEY.get());
        level.setBlockAndUpdate(WINDER.west(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(WINDER.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(WINDER, TorsionBlocks.WINDER.get().defaultBlockState()
                .setValue(WinderBlock.FACING, Direction.WEST));
        ((WinderBlockEntity) level.getBlockEntity(WINDER)).coil().setItem(0,
                new ItemStack(TorsionItems.TENSION_COIL.get()));
        belted(level, CHAIN, CHAIN.south(3), TorsionBlocks.SPROCKET.get());

        BlockPos controller = BUS.west();
        level.setBlockAndUpdate(controller.west(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(controller.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(controller, TorsionBlocks.BUS_CONTROLLER.get().defaultBlockState()
                .setValue(BusControllerBlock.FACING, Direction.WEST));
        ((BusControllerBlockEntity) level.getBlockEntity(controller)).addLubricant(4000);
        level.setBlockAndUpdate(BUS, TorsionBlocks.POWER_BUS.get().defaultBlockState());
        level.setBlockAndUpdate(BUS.above(), TorsionBlocks.POWER_BUS.get().defaultBlockState());
        PowerBusBlockEntity bus = (PowerBusBlockEntity) level.getBlockEntity(BUS);
        bus.insert(Direction.NORTH, new ItemStack(TorsionItems.part(GearPart.UNIT_2, ShaftMaterial.STEEL)));
        bus.insert(Direction.EAST, new ItemStack(TorsionItems.part(GearPart.UNIT_4, ShaftMaterial.DIAMOND)));
        bus.toggleMode(Direction.NORTH);
        ((PowerBusBlockEntity) level.getBlockEntity(BUS.above())).insert(Direction.SOUTH,
                new ItemStack(TorsionItems.part(GearPart.UNIT_8, ShaftMaterial.STEEL)));
        shaft(level, BUS.north(), Direction.NORTH);
        shaft(level, BUS.east(), Direction.EAST);
        shaft(level, BUS.above().south(), Direction.SOUTH);
        level.setBlockAndUpdate(CHAIN.south(3).east(), TorsionBlocks.DYNAMOMETER.get().defaultBlockState()
                .setValue(DynamometerBlock.FACING, Direction.EAST));
        FlywheelMaterial[] all = FlywheelMaterial.values();
        for (int i = 0; i < all.length; i++) {
            level.setBlockAndUpdate(new BlockPos(1 + 2 * i, Y, Z), TorsionBlocks.FLYWHEELS.get(all[i]).get()
                    .defaultBlockState().setValue(FlywheelBlock.FACING, Direction.EAST));
        }
        level.setBlockAndUpdate(new BlockPos(13, Y, Z + 3), TorsionBlocks.FLYWHEELS.get(FlywheelMaterial.GOLD).get()
                .defaultBlockState().setValue(FlywheelBlock.FACING, Direction.EAST)
                .setValue(FlywheelBlock.BURST, true));

        BlockPos engine = new BlockPos(1, Y, Z + 3);
        level.setBlockAndUpdate(engine.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        BlockPos box = engine.east();
        gearbox(level, box);
        level.setBlockAndUpdate(box.east(), TorsionBlocks.FLYWHEELS.get(FlywheelMaterial.WOOD).get()
                .defaultBlockState().setValue(FlywheelBlock.FACING, Direction.EAST));
        splitter(level);
    }
}
