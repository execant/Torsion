/*
 * In-world tests of the pulse jet furnace, which takes a while to heat
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.PulseJetFurnaceBlockEntity;
import dev.execant.torsion.processing.PulseJetRecipe;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionRecipes;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.material.Fluids;

final class PulseJetTests {
    static final int MAX_TICKS = 1200;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "pulse_jet_furnace_makes_blast_glass", PulseJetTests::blastGlass,
            "pulse_jet_furnace_turns_iron_to_steel_uncooled", PulseJetTests::steel,
            "pulse_jet_furnace_kept_by_water_below_steel_heat", PulseJetTests::cooled,
            "pulse_jet_furnace_melts_down_steel_gear", PulseJetTests::steelGear);

    private PulseJetTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /* Bedrock, as steel would shatter at these speeds */
    private static void speedUp(GameTestHelper h, BlockPos pos, int ratio) {
        ShaftMaterial m = ShaftMaterial.BEDROCK;
        h.setBlock(pos, TorsionBlocks.GEARBOXES.get(m).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
        stack.set(TorsionComponents.RATIO, ratio);
        h.getBlockEntity(pos, GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(m).get();
        BlockPos box = h.absolutePos(pos);
        block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
    }

    /*
     * A performance engine at 1024 rad/s geared up 16 and then 8 times to
     * 131 072 rad/s, turned up into a furnace at (4, 2, 2) with jet fuel piped in
     */
    private static PulseJetFurnaceBlockEntity furnace(GameTestHelper h, ItemStack input) {
        h.setBlock(at(1, 2), TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(at(1, 2), EngineBlockEntity.class);
        for (int i = 0; i < 8; i++) {
            for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                    new ItemStack(Items.WATER_BUCKET)}) {
                engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
            }
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 32));
        speedUp(h, at(2, 2), 16);
        speedUp(h, at(3, 2), 8);
        TransmissionTests.bevel(h, at(4, 2), Direction.WEST, Direction.UP);
        BlockPos pos = at(4, 2).above();
        h.setBlock(pos, TorsionBlocks.PULSE_JET_FURNACE.get());
        PulseJetFurnaceBlockEntity be = h.getBlockEntity(pos, PulseJetFurnaceBlockEntity.class);
        be.setItem(PulseJetFurnaceBlockEntity.INPUT, input);
        h.setBlock(pos.south(), TorsionBlocks.FUEL_LINE.get());
        h.getBlockEntity(pos.south(), FluidPipeBlockEntity.class).fill(TorsionFluids.JET_FUEL.source().get(), 8000);
        return be;
    }

    private static void blastGlass(GameTestHelper h) {
        PulseJetFurnaceBlockEntity be = furnace(h, new ItemStack(Items.OBSIDIAN, 2));
        h.succeedWhen(() -> h.assertTrue(be.getItem(PulseJetFurnaceBlockEntity.OUTPUT)
                .is(TorsionItems.BLAST_GLASS.get()), "blast glass made"));
    }

    private static void steel(GameTestHelper h) {
        PulseJetFurnaceBlockEntity be = furnace(h, new ItemStack(Items.IRON_INGOT, 2));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(PulseJetFurnaceBlockEntity.OUTPUT).is(TorsionItems.STEEL_INGOT.get()),
                    "steel made");
            h.assertValueEqual(be.getItem(PulseJetFurnaceBlockEntity.OUTPUT).getCount() % 2, 0, "steel by twos");
        });
    }

    /* Steel tools and armour go back to their ingots at 685 degrees, as many as went into them */
    private static void steelGear(GameTestHelper h) {
        Map<Item, Integer> ingots = Map.of(TorsionItems.STEEL_PICKAXE.get(), 3, TorsionItems.STEEL_SICKLE.get(), 3,
                TorsionItems.STEEL_CHESTPLATE.get(), 8, TorsionItems.STEEL_HOE.get(), 2);
        ingots.forEach((item, n) -> {
            PulseJetRecipe r = h.getLevel().recipeAccess().getRecipeFor(TorsionRecipes.PULSE_JET.get(),
                    new SingleRecipeInput(new ItemStack(item)), h.getLevel()).orElseThrow().value();
            h.assertTrue(r.result().create().is(TorsionItems.STEEL_INGOT.get()), item + " gives steel");
            h.assertValueEqual(r.result().count(), n, item + " ingots");
            h.assertValueEqual(r.temperature(), 685, item + " temperature");
        });
        h.succeed();
    }

    /* Water holds it near 875 degrees: past obsidian's 850, short of iron's 900 */
    private static void cooled(GameTestHelper h) {
        PulseJetFurnaceBlockEntity be = furnace(h, new ItemStack(Items.IRON_INGOT, 2));
        BlockPos pos = at(4, 2).above();
        h.setBlock(pos.north(), TorsionBlocks.PIPE.get());
        h.getBlockEntity(pos.north(), FluidPipeBlockEntity.class).fill(Fluids.WATER, 3000);
        h.runAfterDelay(900, () -> {
            h.assertTrue(be.temperature() > 850 && be.temperature() < 900, "temperature " + be.temperature());
            h.assertTrue(be.getItem(PulseJetFurnaceBlockEntity.OUTPUT).isEmpty(), "steel made while cooled");
            h.succeed();
        });
    }
}
