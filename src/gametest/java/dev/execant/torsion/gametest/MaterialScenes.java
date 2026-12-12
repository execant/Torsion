/*
 * Client scenes for materials: the foundry at work, its screen, part icons
 *
 * Built at z = 40 and beyond, clear of the power core scenes.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import static dev.execant.torsion.foundry.FoundryBlockEntity.ADDITIVES;

import java.util.List;

import dev.execant.torsion.bench.BenchBlock;
import dev.execant.torsion.bench.BenchBlockEntity;
import dev.execant.torsion.foundry.FoundryBlock;
import dev.execant.torsion.foundry.FoundryBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredItem;

final class MaterialScenes {
    private static final int Y = -60;
    private static final BlockPos HOT = new BlockPos(2, Y, 42);
    private static final BlockPos COLD = new BlockPos(5, Y, 42);
    private static final BlockPos BENCH = new BlockPos(8, Y, 42);
    private static final BlockPos LUBRICANT = new BlockPos(11, Y - 1, 42);

    private MaterialScenes() {
    }

    static void add(Script s) {
        s.command("fill -4 " + Y + " 34 14 " + (Y + 8) + " 50 air")
                .server(MaterialScenes::build)
                .after(60)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.look(5.5, Y + 1.6, 37.5, 0, 12).shot("m2_foundries");
        s.look(11.5, Y + 1.5, 39.5, 0, 35).shot("m2_lubricant");
        s.serverNote(level -> "foundry lit over lava: " + level.getBlockState(HOT).getValue(FoundryBlock.LIT)
                + ", cold foundry lit: " + level.getBlockState(COLD).getValue(FoundryBlock.LIT));
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
        s.look(2.5, Y, 40.5, 0, 20);
        s.server(level -> {
            FoundryBlockEntity f = (FoundryBlockEntity) level.getBlockEntity(HOT);
            f.toggleKeepLast();
            f.toggleLock(ADDITIVES + 2);
            player(level).openMenu(f);
        }).after(30).shot("m2_foundry_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(level -> {
            BenchBlockEntity b = (BenchBlockEntity) level.getBlockEntity(BENCH);
            b.setItem(1, new ItemStack(FoundryTests.item("steel_rod"), 5));
            b.setItem(4, new ItemStack(FoundryTests.item("machine_mount"), 3));
            b.setItem(BenchBlockEntity.TRAY, new ItemStack(FoundryTests.item("scrap"), 15));
            b.setItem(BenchBlockEntity.PATTERN, BenchTests.pattern(CraftingPattern.Mode.BENCH, 64,
                    FoundryTests.item("steel_rod"), 1));
            player(level).openMenu(b);
        }).after(30).shot("m2_bench_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        icons(s);
    }

    static ServerPlayer player(ServerLevel level) {
        return level.getServer().getPlayerList().getPlayers().getFirst();
    }

    private static void build(ServerLevel level) {
        for (BlockPos pos : List.of(HOT, COLD)) {
            level.setBlockAndUpdate(pos, TorsionBlocks.FOUNDRY.get().defaultBlockState()
                    .setValue(FoundryBlock.FACING, Direction.NORTH));
        }
        level.setBlockAndUpdate(HOT.below(), Blocks.LAVA.defaultBlockState());
        level.setBlockAndUpdate(BENCH, TorsionBlocks.ENGINEERING_BENCH.get().defaultBlockState()
                .setValue(BenchBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(LUBRICANT, TorsionFluids.LUBRICANT.block().get().defaultBlockState());
        FoundryBlockEntity f = (FoundryBlockEntity) level.getBlockEntity(HOT);
        for (int i = 0; i < 9; i++) {
            f.setItem(i, new ItemStack(Items.IRON_INGOT, 8));
        }
        f.setItem(ADDITIVES, new ItemStack(Items.COAL, 12));
        f.setItem(ADDITIVES + 1, new ItemStack(Items.GUNPOWDER, 5));
        f.setItem(ADDITIVES + 2, new ItemStack(Items.SAND, 3));
        f.addTemperature(1200);
        f.setItem(FoundryBlockEntity.PATTERN, BenchTests.pattern(CraftingPattern.Mode.FOUNDRY, 8, Items.IRON_INGOT,
                0, 1, 2, 3, 4, 5, 6, 7, 8));
    }

    /* Pages of 36 part icons in the survival inventory */
    private static void icons(Script s) {
        List<DeferredItem<?>> parts = List.copyOf(TorsionItems.INGREDIENTS);
        for (int page = 0; page * 36 < parts.size(); page++) {
            int first = page * 36;
            s.server(level -> {
                ServerPlayer p = player(level);
                p.getInventory().clearContent();
                for (int i = 0; i < 36 && first + i < parts.size(); i++) {
                    p.getInventory().setItem(i, new ItemStack(parts.get(first + i).get()));
                }
            }).after(10);
            s.client(mc -> mc.gui.setScreen(new InventoryScreen(mc.player))).after(15).shot("m2_parts_" + page);
            s.client(mc -> mc.gui.setScreen(null));
        }
        s.note(mc -> "part count: " + parts.size());
    }
}
