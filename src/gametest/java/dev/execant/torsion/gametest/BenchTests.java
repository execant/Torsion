/*
 * In-world tests of the engineering bench
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import static dev.execant.torsion.bench.BenchBlockEntity.PATTERN;
import static dev.execant.torsion.bench.BenchBlockEntity.TRAY;
import static dev.execant.torsion.gametest.FoundryTests.item;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import dev.execant.torsion.bench.BenchBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.tool.PatternSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;

final class BenchTests {
    static final int MAX_TICKS = 20;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "bench_crafts_machines", BenchTests::craftsMachines,
            "crafting_table_refuses_machines", BenchTests::craftingTableRefusesMachines,
            "bench_crafts_ordinary_recipes", BenchTests::craftsOrdinaryRecipes,
            "bench_recycles_steel_parts", BenchTests::recyclesSteelParts,
            "bench_takes_machines_apart", BenchTests::takesMachinesApart,
            "bench_crafts_on_redstone", BenchTests::craftsOnRedstone,
            "bench_crafts_on_its_own_clock", BenchTests::craftsOnClock,
            "bench_lets_in_only_what_its_pattern_names", BenchTests::followsPattern);

    private static final BlockPos AT = new BlockPos(1, 2, 1);

    private BenchTests() {
    }

    private static BenchBlockEntity bench(GameTestHelper h) {
        h.setBlock(AT, TorsionBlocks.ENGINEERING_BENCH.get());
        return h.getBlockEntity(AT, BenchBlockEntity.class);
    }

    static ItemStack pattern(CraftingPattern.Mode mode, int limit, Item item, int... slots) {
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(CraftingPattern.SIZE, ItemStack.EMPTY));
        for (int s : slots) {
            grid.set(s, new ItemStack(item));
        }
        ItemStack stack = new ItemStack(TorsionItems.CRAFTING_PATTERN.get());
        stack.set(TorsionComponents.CRAFTING_PATTERN.get(),
                new CraftingPattern(mode, limit, ItemContainerContents.fromItems(grid), Optional.empty()));
        return stack;
    }

    /* With a pattern in place, machines feed the grid only the pattern's items, up to its limit */
    private static void followsPattern(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        ItemStack plank = new ItemStack(Items.OAK_PLANKS);
        ItemStack stick = new ItemStack(Items.STICK);
        h.assertTrue(b.canPlaceItemThroughFace(0, stick, Direction.UP), "stick refused without a pattern");
        b.setItem(PATTERN, pattern(CraftingPattern.Mode.BENCH, 3, Items.OAK_PLANKS, 4));
        h.assertFalse(b.canPlaceItemThroughFace(0, plank, Direction.UP), "plank let into a slot left empty");
        h.assertFalse(b.canPlaceItemThroughFace(4, stick, Direction.UP), "stick let into the plank's slot");
        b.setItem(4, new ItemStack(Items.OAK_PLANKS, 2));
        h.assertTrue(b.canPlaceItemThroughFace(4, plank, Direction.UP), "third plank refused");
        b.setItem(4, new ItemStack(Items.OAK_PLANKS, 3));
        h.assertFalse(b.canPlaceItemThroughFace(4, plank, Direction.UP), "plank let in past the limit");
        h.assertFalse(b.canTakeItemThroughFace(PATTERN, b.getItem(PATTERN), Direction.DOWN), "pattern taken out");
        h.assertFalse(PatternSlot.fits(pattern(CraftingPattern.Mode.FOUNDRY, 64, Items.OAK_PLANKS, 4),
                CraftingPattern.Mode.BENCH), "foundry pattern fits the bench");
        h.succeed();
    }

    private static void steelShaftGrid(BenchBlockEntity b) {
        b.setItem(1, new ItemStack(item("steel_rod")));
        b.setItem(4, new ItemStack(item("machine_mount")));
    }

    private static void assertHolds(GameTestHelper h, ItemStack got, Item item, int count) {
        h.assertTrue(got.is(item) && got.getCount() == count, "expected " + count + " " + item + ", got " + got);
    }

    private static void craftsMachines(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        steelShaftGrid(b);
        assertHolds(h, b.result(h.getLevel()), item("steel_shaft"), 8);
        assertHolds(h, b.craft(h.getLevel()), item("steel_shaft"), 8);
        h.assertTrue(b.getItem(1).isEmpty() && b.getItem(4).isEmpty(), "parts left in the grid");
        h.succeed();
    }

    private static void craftingTableRefusesMachines(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        steelShaftGrid(b);
        CraftingInput in = CraftingInput.of(3, 3, b.items().subList(0, TRAY));
        h.assertTrue(h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel()).isEmpty(),
                "a crafting table makes shafts");
        h.succeed();
    }

    private static void craftsOrdinaryRecipes(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        b.setItem(4, new ItemStack(Items.HONEY_BOTTLE));
        assertHolds(h, b.craft(h.getLevel()), Items.SUGAR, 3);
        assertHolds(h, b.getItem(4), Items.GLASS_BOTTLE, 1);
        h.succeed();
    }

    private static void recyclesSteelParts(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        b.setItem(2, new ItemStack(item("steel_gear_unit_16")));
        h.assertTrue(b.takeApart(h.getLevel()), "unit not recycled");
        assertHolds(h, b.getItem(TRAY), item("scrap"), 64);
        assertHolds(h, b.getItem(TRAY + 3), item("scrap"), 52);
        h.assertTrue(b.getItem(2).isEmpty(), "unit still in the grid");
        h.succeed();
    }

    private static void takesMachinesApart(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        b.setItem(4, new ItemStack(item("clutch")));
        h.assertTrue(b.takeApart(h.getLevel()), "clutch not taken apart");
        assertHolds(h, b.getItem(TRAY), item("steel_rod"), 1);
        assertHolds(h, b.getItem(TRAY + 3), item("machine_mount"), 1);
        assertHolds(h, b.getItem(TRAY + 6), Items.REDSTONE, 1);

        ItemStack box = new ItemStack(item("steel_gearbox"));
        box.set(TorsionComponents.RATIO, 4);
        b.setItem(4, box);
        h.assertFalse(b.takeApart(h.getLevel()), "gearbox split onto a full tray slot");
        b.setItem(TRAY, ItemStack.EMPTY);
        b.setItem(TRAY + 3, ItemStack.EMPTY);
        h.assertTrue(b.takeApart(h.getLevel()), "gearbox not taken apart");
        assertHolds(h, b.getItem(TRAY), item("steel_gear_unit_4"), 1);
        h.succeed();
    }

    private static void craftsOnRedstone(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        steelShaftGrid(b);
        b.setPowered(h.getLevel(), true);
        assertHolds(h, b.getItem(TRAY + 4), item("steel_shaft"), 8);
        h.succeed();
    }

    private static void craftsOnClock(GameTestHelper h) {
        BenchBlockEntity b = bench(h);
        steelShaftGrid(b);
        ItemStack upgrade = new ItemStack(TorsionItems.REDSTONE_UPGRADE.get());
        h.assertTrue(EngineTests.useFirst(h, h.makeMockPlayer(GameType.SURVIVAL), upgrade, AT).consumesAction(),
                "redstone upgrade not taken");
        h.succeedWhen(() -> assertHolds(h, b.getItem(TRAY + 4), item("steel_shaft"), 8));
    }
}
