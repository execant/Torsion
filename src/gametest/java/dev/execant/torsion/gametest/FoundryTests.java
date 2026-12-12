/*
 * In-world tests of the foundry
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import static dev.execant.torsion.foundry.FoundryBlockEntity.ADDITIVES;
import static dev.execant.torsion.foundry.FoundryBlockEntity.OUTPUTS;
import static dev.execant.torsion.foundry.FoundryBlockEntity.PATTERN;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.foundry.FoundryBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionRecipes;
import dev.execant.torsion.tool.CraftingPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

final class FoundryTests {
    static final int MAX_TICKS = 400;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "foundry_heats_next_to_lava", FoundryTests::heatsNextToLava,
            "foundry_makes_steel", FoundryTests::makesSteel,
            "foundry_needs_its_temperature", FoundryTests::needsItsTemperature,
            "foundry_melts_exactly_nine_scrap", FoundryTests::meltsExactlyNineScrap,
            "foundry_unused_additive_slots_stay_empty", FoundryTests::unusedAdditiveSlotsStayEmpty,
            "foundry_routes_hopper_items", FoundryTests::routesHopperItems,
            "foundry_grid_follows_its_pattern", FoundryTests::followsPattern,
            "foundry_makes_spring_tungsten", FoundryTests::springTungsten);

    private static final BlockPos AT = new BlockPos(1, 2, 1);

    private FoundryTests() {
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.getValue(Torsion.id(name));
    }

    private static FoundryBlockEntity foundry(GameTestHelper h) {
        h.setBlock(AT, TorsionBlocks.FOUNDRY.get());
        return h.getBlockEntity(AT, FoundryBlockEntity.class);
    }

    private static void steelCharge(FoundryBlockEntity f, int ingots) {
        for (int i = 0; i < ingots; i++) {
            f.setItem(i, new ItemStack(Items.IRON_INGOT));
        }
        f.setItem(ADDITIVES, new ItemStack(Items.COAL, 16));
        f.setItem(ADDITIVES + 1, new ItemStack(Items.GUNPOWDER, 16));
        f.setItem(ADDITIVES + 2, new ItemStack(Items.SAND, 16));
    }

    private static boolean matchesAny(GameTestHelper h, FoundryBlockEntity f) {
        return h.getLevel().recipeAccess().getRecipeFor(TorsionRecipes.ALLOYING.get(), f.input(), h.getLevel())
                .isPresent();
    }

    private static void heatsNextToLava(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        h.setBlock(AT.east(), Blocks.LAVA);
        int start = f.temperature();
        h.succeedWhen(() -> h.assertTrue(f.temperature() >= start + 4, "still at " + f.temperature()));
    }

    private static void makesSteel(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        steelCharge(f, 9);
        f.addTemperature(700);
        h.succeedWhen(() -> {
            ItemStack out = f.getItem(OUTPUTS);
            h.assertTrue(out.is(item("steel_ingot")) && out.getCount() == 9, "made " + out);
            h.assertTrue(f.getItem(0).isEmpty(), "iron left in the grid");
            h.assertTrue(f.getItem(ADDITIVES).getCount() == 15, "coal left: " + f.getItem(ADDITIVES));
        });
    }

    private static void needsItsTemperature(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        steelCharge(f, 1);
        f.addTemperature(599 - f.temperature());
        h.assertFalse(matchesAny(h, f), "steel made at 599 °C");
        f.addTemperature(1);
        h.assertTrue(matchesAny(h, f), "no steel at 600 °C");
        h.succeed();
    }

    private static void springTungsten(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        f.setItem(0, new ItemStack(item("spring_steel_ingot")));
        f.setItem(ADDITIVES, new ItemStack(item("tungsten_flakes"), 4));
        f.setItem(ADDITIVES + 2, new ItemStack(Items.OBSIDIAN, 4));
        f.addTemperature(1099 - f.temperature());
        h.assertFalse(matchesAny(h, f), "spring tungsten made at 1099 °C");
        f.addTemperature(1);
        h.assertTrue(matchesAny(h, f), "no spring tungsten at 1100 °C");
        f.addTemperature(200);
        h.succeedWhen(() -> h.assertTrue(f.getItem(OUTPUTS).is(item("spring_tungsten_ingot")),
                "no spring tungsten: " + f.getItem(OUTPUTS)));
    }

    private static void meltsExactlyNineScrap(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        f.addTemperature(600);
        for (int i = 0; i < 8; i++) {
            f.setItem(i, new ItemStack(item("scrap")));
        }
        h.assertFalse(matchesAny(h, f), "eight scrap melted");
        f.setItem(8, new ItemStack(item("scrap")));
        h.assertTrue(matchesAny(h, f), "nine scrap did not melt");
        h.succeed();
    }

    private static void unusedAdditiveSlotsStayEmpty(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        f.addTemperature(500);
        f.setItem(0, new ItemStack(Items.COAL));
        h.assertTrue(matchesAny(h, f), "coal does not coke");
        f.setItem(ADDITIVES + 2, new ItemStack(Items.SAND));
        h.assertFalse(matchesAny(h, f), "coal coked with sand beside it");
        h.succeed();
    }

    /* A pattern overrides the grid's own routing and locks, and leaves the additives alone */
    private static void followsPattern(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        f.toggleLock(4);
        f.setItem(PATTERN, BenchTests.pattern(CraftingPattern.Mode.FOUNDRY, 16, Items.IRON_INGOT, 4));
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        h.assertTrue(f.canPlaceItem(4, iron), "iron refused where the pattern wants it");
        h.assertFalse(f.canPlaceItem(0, iron), "iron let into a slot the pattern leaves empty");
        f.setItem(4, new ItemStack(Items.IRON_INGOT, 16));
        h.assertFalse(f.canPlaceItem(4, iron), "iron let in past the limit");
        h.assertTrue(f.canPlaceItem(ADDITIVES + 1, new ItemStack(Items.GUNPOWDER)), "gunpowder refused");
        h.assertFalse(f.canTakeItemThroughFace(PATTERN, f.getItem(PATTERN), Direction.DOWN), "pattern taken out");
        h.succeed();
    }

    private static void routesHopperItems(GameTestHelper h) {
        FoundryBlockEntity f = foundry(h);
        ItemStack gunpowder = new ItemStack(Items.GUNPOWDER);
        h.assertTrue(f.canPlaceItem(ADDITIVES + 1, gunpowder), "gunpowder refused as second additive");
        h.assertFalse(f.canPlaceItem(ADDITIVES, gunpowder), "gunpowder taken as first additive");
        h.assertFalse(f.canPlaceItem(0, gunpowder), "gunpowder taken by the grid");
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        f.setItem(4, iron.copy());
        h.assertTrue(f.canPlaceItem(4, iron), "iron refused where iron is");
        h.assertFalse(f.canPlaceItem(0, iron), "iron spread to an empty slot");
        f.toggleLock(4);
        h.assertFalse(f.canPlaceItem(4, iron), "locked slot filled");
        h.assertFalse(f.canPlaceItem(OUTPUTS, iron), "output slot filled");
        h.succeed();
    }
}
