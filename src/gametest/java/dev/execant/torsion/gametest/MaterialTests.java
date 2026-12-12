/*
 * In-world tests of material and part recipes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ItemLike;

final class MaterialTests {
    static final int MAX_TICKS = 20;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "steel_makes_gears_and_rods", MaterialTests::steelMakesGearsAndRods,
            "gear_units_build_and_split", MaterialTests::gearUnitsBuildAndSplit,
            "wood_parts_use_sticks", MaterialTests::woodPartsUseSticks,
            "pipe_and_glass_parts_have_recipes", MaterialTests::pipeAndGlassParts,
            "dynamometer_comes_four_to_silicon", MaterialTests::dynamometers,
            "dusts_and_by_products_make_everyday_things", MaterialTests::sundries);

    private MaterialTests() {
    }

    /** Crafts a 3x3 grid given as rows of items, null for empty. */
    private static ItemStack craft(GameTestHelper h, ItemLike... grid) {
        List<ItemStack> stacks = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < grid.length; i++) {
            if (grid[i] != null) {
                stacks.set(i, new ItemStack(grid[i]));
            }
        }
        CraftingInput in = CraftingInput.of(3, 3, stacks);
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
                .map(RecipeHolder::value)
                .map(r -> r.assemble(in))
                .orElse(ItemStack.EMPTY);
    }

    private static void assertCrafts(GameTestHelper h, ItemStack got, ItemLike item, int count) {
        h.assertTrue(got.is(item.asItem()) && got.getCount() == count,
                "expected " + count + " " + item.asItem() + ", got " + got);
    }

    /* An ender pearl makes two dynamometers on the bench, silicon in its place four */
    private static void dynamometers(GameTestHelper h) {
        Item dynamometer = FoundryTests.item("dynamometer");
        for (Item core : List.of(Items.ENDER_PEARL, TorsionItems.named("silicon"))) {
            List<ItemStack> grid = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
            grid.set(1, new ItemStack(FoundryTests.item("steel_shaft")));
            grid.set(4, new ItemStack(core));
            grid.set(7, new ItemStack(TorsionItems.named("machine_mount")));
            grid.set(8, new ItemStack(TorsionItems.named("lcd_screen")));
            assertCrafts(h, CraftingPattern.result(CraftingPattern.Mode.BENCH, h.getLevel(), grid), dynamometer,
                    core == Items.ENDER_PEARL ? 2 : 4);
        }
        h.succeed();
    }

    private static void pipeAndGlassParts(GameTestHelper h) {
        ItemLike s = TorsionItems.STEEL_INGOT.get();
        ItemLike p = FoundryTests.item("pipe");
        ItemLike g = Items.GOLD_INGOT;
        ItemLike d = Items.DIAMOND;
        ItemLike b = TorsionItems.BLAST_GLASS.get();
        ItemLike o = Items.OBSIDIAN;
        assertCrafts(h, craft(h, g, g, g, p, p, p, s, s, s), TorsionItems.named("radiator"), 1);
        assertCrafts(h, craft(h, s, p, s, p, s, p, s, p, s), TorsionItems.named("condenser"), 2);
        assertCrafts(h, craft(h, null, d, null, d, b, d, null, d, null), TorsionItems.named("lens"), 1);
        assertCrafts(h, craft(h, b, b, b, b, b, b), TorsionItems.BLAST_PANE.get(), 16);
        assertCrafts(h, craft(h, o, o, o, Items.GLOWSTONE, TorsionItems.named("tungsten_ingot"), b, o, o, o),
                TorsionItems.named("barrel"), 1);
        h.succeed();
    }

    private static void sundries(GameTestHelper h) {
        ItemLike w = TorsionItems.named("sawdust");
        ItemLike n = TorsionItems.named("ammonium_nitrate");
        ItemLike d = TorsionItems.named("bedrock_dust");
        assertCrafts(h, craft(h, w, w, null, w, w), Items.OAK_LOG, 1);
        assertCrafts(h, craft(h, w, w, Items.DYE.red(), w, w), Items.JUNGLE_LOG, 1);
        assertCrafts(h, craft(h, Items.SUGAR, n, Items.SUGAR, n, Items.SAND, n, Items.SUGAR, n, Items.SUGAR),
                Items.TNT, 2);
        assertCrafts(h, craft(h, TorsionItems.named("coke"), null, null, Items.STICK), Items.TORCH, 8);
        assertCrafts(h, craft(h, d, d, d, d, Items.STONE, d, d, d, d), Items.BEDROCK, 1);
        assertCrafts(h, craft(h, TorsionItems.named("salt"), TorsionItems.named("silver_ingot")),
                TorsionItems.named("silver_iodide"), 1);
        assertCrafts(h, craft(h, Items.GUNPOWDER, Items.REDSTONE, TorsionItems.named("salt"),
                TorsionItems.named("coal_dust")), n, 4);
        assertCrafts(h, craft(h, TorsionItems.part(GearPart.SHAFT_CORE, ShaftMaterial.DIAMOND)), Items.DIAMOND, 1);
        SingleRecipeInput flour = new SingleRecipeInput(new ItemStack(TorsionItems.named("flour")));
        h.assertTrue(h.getLevel().recipeAccess().getRecipeFor(RecipeType.SMELTING, flour, h.getLevel())
                .map(r -> r.value().assemble(flour).is(Items.BREAD)).orElse(false), "flour does not bake");
        h.succeed();
    }

    private static void steelMakesGearsAndRods(GameTestHelper h) {
        ItemLike s = TorsionItems.STEEL_INGOT.get();
        assertCrafts(h, craft(h, null, s, null, s, s, s, null, s, null),
                TorsionItems.part(GearPart.GEAR, ShaftMaterial.STEEL), 3);
        assertCrafts(h, craft(h, null, null, s, null, s, null, s, null, null),
                TorsionItems.part(GearPart.ROD, ShaftMaterial.STEEL), 3);
        h.succeed();
    }

    private static void gearUnitsBuildAndSplit(GameTestHelper h) {
        ShaftMaterial m = ShaftMaterial.STONE;
        ItemLike gear = TorsionItems.part(GearPart.GEAR, m);
        ItemLike rod = TorsionItems.part(GearPart.ROD, m);
        assertCrafts(h, craft(h, null, gear, rod, rod, gear, null), TorsionItems.part(GearPart.UNIT_2, m), 1);
        ItemLike unit4 = TorsionItems.part(GearPart.UNIT_4, m);
        assertCrafts(h, craft(h, null, unit4, rod, rod, unit4, null), TorsionItems.part(GearPart.UNIT_16, m), 1);
        assertCrafts(h, craft(h, TorsionItems.part(GearPart.UNIT_16, m)), unit4, 2);
        h.succeed();
    }

    private static void woodPartsUseSticks(GameTestHelper h) {
        ItemLike p = Items.OAK_PLANKS;
        ItemLike gear = TorsionItems.part(GearPart.GEAR, ShaftMaterial.WOOD);
        assertCrafts(h, craft(h, null, p, null, p, p, p, null, p, null), gear, 1);
        assertCrafts(h, craft(h, null, gear, Items.STICK, Items.STICK, gear, null),
                TorsionItems.part(GearPart.UNIT_2, ShaftMaterial.WOOD), 1);
        h.succeed();
    }
}
