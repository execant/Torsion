/*
 * Client scenes for the power core: every M1 block running, tools in use
 *
 * Rows run along x from a powered DC engine at x = 1, four blocks apart in
 * z, on the first air layer of a default flat world.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import dev.execant.torsion.client.HandbookScreen;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.item.Handbook.Chapter;
import dev.execant.torsion.item.Handbook;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.ClutchBlock;
import dev.execant.torsion.transmission.CrossShaftBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.GearboxItem;
import dev.execant.torsion.transmission.ShaftBlock;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class PowerScenes {
    private static final int Y = -60;
    private static final ShaftMaterial[] MATERIALS = ShaftMaterial.values();

    private PowerScenes() {
    }

    static void add(Script s) {
        s.command("fill -4 " + Y + " -8 14 " + (Y + 8) + " 30 air")
                .server(PowerScenes::build)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.look(4, Y + 14, -7, 0, 55).shot("m1_overview");
        String[] rows = {"shafts", "gearboxes", "clutch_open", "clutch_closed", "bevel_gears", "cross_shaft",
                "snapped_shaft"};
        for (int i = 0; i < rows.length; i++) {
            s.look(4.5, Y + 1.4, i * 4 - 3.2, 0, 12).shot("m1_" + rows[i]);
        }
        s.look(2.5, Y + 4, 20.5, 0, 90).shot("m1_cross_shaft_top");
        s.look(9.5, Y + 0.8, 2.0, 40, 10).shot("m1_gearbox_end");
        spinCheck(s);
        tools(s);
        placement(s);
        inventory(s);
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, Y, z);
    }

    private static void build(ServerLevel level) {
        for (int i = 0; i < MATERIALS.length; i++) {
            shaft(level, at(2 + i, 0), MATERIALS[i], Direction.EAST);
            gearbox(level, at(2 + i, 4), MATERIALS[i], 2);
        }
        engine(level, 0);
        engine(level, 4);

        for (int z : new int[] {8, 12}) {
            engine(level, z);
            shaft(level, at(2, z), ShaftMaterial.STEEL, Direction.EAST);
            level.setBlockAndUpdate(at(3, z), TorsionBlocks.CLUTCH.get().defaultBlockState()
                    .setValue(ClutchBlock.FACING, Direction.EAST));
            shaft(level, at(4, z), ShaftMaterial.STEEL, Direction.EAST);
        }
        level.setBlockAndUpdate(at(3, 12).above(), Blocks.REDSTONE_BLOCK.defaultBlockState());

        engine(level, 16);
        level.setBlockAndUpdate(at(2, 16), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST)
                .setValue(BevelGearBlock.FACING, Direction.UP));
        for (int y = 1; y <= 3; y++) {
            shaft(level, at(2, 16).above(y), ShaftMaterial.STEEL, Direction.UP);
        }

        engine(level, 20);
        level.setBlockAndUpdate(at(2, 19), engineState(Direction.SOUTH));
        level.setBlockAndUpdate(at(2, 18), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(at(2, 20), TorsionBlocks.CROSS_SHAFT.get().defaultBlockState()
                .setValue(CrossShaftBlock.FACING, Direction.EAST));
        shaft(level, at(3, 20), ShaftMaterial.STEEL, Direction.EAST);
        shaft(level, at(2, 21), ShaftMaterial.STEEL, Direction.SOUTH);

        engine(level, 24);
        gearbox(level, at(2, 24), ShaftMaterial.STEEL, 16);
        gearbox(level, at(3, 24), ShaftMaterial.STEEL, 16);
        shaft(level, at(4, 24), ShaftMaterial.WOOD, Direction.EAST);
    }

    private static BlockState engineState(Direction out) {
        return TorsionBlocks.DC_ENGINE.get().defaultBlockState().setValue(EngineBlock.FACING, out);
    }

    private static void engine(ServerLevel level, int z) {
        level.setBlockAndUpdate(at(1, z), engineState(Direction.EAST));
        level.setBlockAndUpdate(at(0, z), Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    private static void shaft(ServerLevel level, BlockPos pos, ShaftMaterial m, Direction out) {
        level.setBlockAndUpdate(pos, TorsionBlocks.SHAFTS.get(m).get().defaultBlockState()
                .setValue(ShaftBlock.FACING, out));
    }

    private static void gearbox(ServerLevel level, BlockPos pos, ShaftMaterial m, int ratio) {
        level.setBlockAndUpdate(pos, TorsionBlocks.GEARBOXES.get(m).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
        stack.set(TorsionComponents.RATIO, ratio);
        ((GearboxBlockEntity) level.getBlockEntity(pos)).applyComponentsFromItemStack(stack);
    }

    /* The client accumulates the angle itself; it must move between frames */
    private static void spinCheck(Script s) {
        BlockPos pos = at(4, 0);
        float[] first = new float[1];
        s.client(mc -> first[0] = angle(mc, pos))
                .after(5)
                .note(mc -> String.format(Locale.ROOT, "spin of steel shaft over 5 ticks: %.1f -> %.1f degrees",
                        first[0], angle(mc, pos)));
    }

    private static float angle(Minecraft mc, BlockPos pos) {
        return ((DriveBlockEntity) mc.level.getBlockEntity(pos)).outputSpin.degrees(0);
    }

    private static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    private static Script hold(Script s, ItemLike item) {
        return s.server(level -> player(level).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item)))
                .after(5);
    }

    /* Through the client's game mode, the same path a right click takes */
    private static Script use(Script s, BlockPos pos, Direction face) {
        return s.client(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5), face, pos, false))).after(5);
    }

    private static void tools(Script s) {
        s.command("gamemode creative @p").client(mc -> mc.gui.hud.toggle());
        s.look(4.5, Y, -2.5, 0, 35);
        hold(s, TorsionItems.POWER_GAUGE.get());
        use(s, at(4, 0), Direction.NORTH).after(10).shot("m1_power_gauge");
        s.look(2.5, Y + 1, 14.2, 0, 20);
        hold(s, Items.AIR);
        use(s, at(2, 16), Direction.NORTH).after(20).shot("m1_bevel_gears_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        Chapter engines = Handbook.CHAPTERS.get(1);
        s.client(mc -> HandbookScreen.open(null, null)).after(10).shot("m1_handbook_contents");
        s.client(mc -> HandbookScreen.open(engines, null)).after(10).shot("m1_handbook_chapter");
        s.client(mc -> HandbookScreen.open(engines, engines.pages().get(2))).after(10).shot("m1_handbook_page");
        s.client(mc -> HandbookScreen.open(Handbook.CHAPTERS.get(0), Handbook.CHAPTERS.get(0).pages().get(0)))
                .after(10).shot("m1_handbook_note");
        Chapter materials = Handbook.CHAPTERS.getLast();
        s.client(mc -> HandbookScreen.open(materials, materials.pages().get(8))).after(10)
                .shot("m1_handbook_family");
        s.client(mc -> mc.gui.setScreen(null)).after(5);

        BlockPos box = at(3, 4);
        s.look(3.5, Y, 2.5, 0, 35);
        hold(s, TorsionItems.SCREWDRIVER.get());
        s.serverNote(level -> "gearbox facing before screwdriver: " + level.getBlockState(box)
                .getValue(GearboxBlock.FACING));
        use(s, box, Direction.NORTH);
        s.serverNote(level -> "gearbox facing after screwdriver: " + level.getBlockState(box)
                .getValue(GearboxBlock.FACING));
    }

    /* Where a shaft's output points after the player places it looking each way */
    private static void placement(Script s) {
        float[][] looks = {{0, 0}, {-90, 0}, {180, 0}, {90, 0}, {0, 80}, {0, -80}};
        for (int i = 0; i < looks.length; i++) {
            BlockPos ground = new BlockPos(10 + i * 2, Y - 1, 28);
            float yaw = looks[i][0];
            float pitch = looks[i][1];
            s.look(ground.getX() + 0.5, Y, ground.getZ() - 1.5, yaw, pitch);
            hold(s, TorsionItems.SHAFTS.get(ShaftMaterial.STEEL).get());
            use(s, ground, Direction.UP);
            s.serverNote(level -> String.format(Locale.ROOT, "shaft placed looking yaw %.0f pitch %.0f: output %s",
                    yaw, pitch, describe(level.getBlockState(ground.above()))));
        }
    }

    private static String describe(BlockState state) {
        return state.hasProperty(ShaftBlock.FACING) ? state.getValue(ShaftBlock.FACING).toString()
                : "not placed (" + state + ")";
    }

    private static void inventory(Script s) {
        /* The creative screen would hide the inventory slots */
        s.command("gamemode survival @p").server(level -> {
            ServerPlayer p = player(level);
            p.getInventory().clearContent();
            int slot = 0;
            for (Item item : BuiltInRegistries.ITEM) {
                if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("torsion")
                        || TorsionItems.INGREDIENTS.stream().anyMatch(i -> i.get() == item)) {
                    continue;
                }
                ItemStack stack = new ItemStack(item);
                if (item instanceof GearboxItem) {
                    stack.set(TorsionComponents.RATIO, 8);
                }
                p.getInventory().setItem(slot++, stack);
            }
        }).after(10);
        s.client(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))).after(20).shot("m1_inventory");
        s.note(mc -> {
            StringBuilder names = new StringBuilder("item names:");
            for (ItemStack stack : mc.player.getInventory().getNonEquipmentItems()) {
                if (!stack.isEmpty()) {
                    names.append("\n  ").append(stack.getHoverName().getString());
                }
            }
            return names.toString();
        });
        s.client(mc -> mc.gui.setScreen(null));
    }
}
