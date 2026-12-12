/*
 * In-world tests of the decorative tank: filling, placing, settings, joining
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.decor.DecorativeTankBlock;
import dev.execant.torsion.decor.DecorativeTankBlockEntity;
import dev.execant.torsion.decor.DecorativeTankItem;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

final class DecorativeTankTests {
    static final int MAX_TICKS = 200;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "decorative_tank_fills_at_a_filling_station", DecorativeTankTests::station,
            "decorative_tank_places_full_and_drops_its_lava", DecorativeTankTests::place,
            "decorative_tank_settings_turn_over_in_crafting", DecorativeTankTests::settings,
            "decorative_tank_joins_the_tanks_beside_it", DecorativeTankTests::joins,
            "decorative_tank_resistant_stands_an_explosion", DecorativeTankTests::explosion);

    private DecorativeTankTests() {
    }

    /* The station pours 25 mB of water and moves the full tank on */
    private static void station(GameTestHelper h) {
        FillingStationBlockEntity be = FillingStationTests.station(h);
        FillingStationTests.pipe(be, Fluids.WATER, 1000);
        be.setItem(FillingStationBlockEntity.INPUT, new ItemStack(TorsionItems.DECORATIVE_TANK.get(), 2));
        h.succeedWhen(() -> {
            ItemStack out = be.getItem(FillingStationBlockEntity.OUTPUT);
            h.assertValueEqual(FuelHolder.amount(out), DecorativeTankItem.FILL, "water in the finished tank");
            h.assertTrue(FuelHolder.fuel(out).getFluid().isSame(Fluids.WATER), "tank holds water");
        });
    }

    /* A tank item filled as the station fills it, offered more than it takes */
    private static ItemStack full(Fluid fluid) {
        ItemStack stack = new ItemStack(TorsionItems.DECORATIVE_TANK.get());
        FuelHolder.fill(stack, fluid, 1000);
        return stack;
    }

    /* Placed by hand on stone, it shows its lava, glows with it and drops it again */
    private static void place(GameTestHelper h) {
        BlockPos floor = new BlockPos(1, 1, 1);
        h.setBlock(floor, Blocks.STONE);
        ItemStack stack = full(Fluids.LAVA);
        h.assertValueEqual(FuelHolder.amount(stack), DecorativeTankItem.FILL, "lava taken");
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos abs = h.absolutePos(floor);
        stack.useOn(new UseOnContext(h.getLevel(), p, InteractionHand.MAIN_HAND, stack,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false)));
        BlockPos pos = floor.above();
        DecorativeTankBlockEntity be = h.getBlockEntity(pos, DecorativeTankBlockEntity.class);
        h.assertTrue(be.fluid().isSame(Fluids.LAVA), "tank holds " + be.fluid());
        BlockState state = h.getBlockState(pos);
        h.assertValueEqual(state.getLightEmission(h.getLevel(), h.absolutePos(pos)), 15, "light");
        List<ItemStack> drops = Block.getDrops(state, h.getLevel(), h.absolutePos(pos), be);
        h.assertValueEqual(drops.size(), 1, "drops");
        SimpleFluidContent held = drops.getFirst().get(TorsionComponents.STORED_FLUID);
        h.assertTrue(held != null && held.is(Fluids.LAVA) && held.getAmount() == DecorativeTankItem.FILL,
                "lava kept");
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, ItemStack... grid) {
        List<ItemStack> stacks = new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
        for (int i = 0; i < grid.length; i++) {
            stacks.set(i, grid[i]);
        }
        CraftingInput in = CraftingInput.of(3, 3, stacks);
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, in, h.getLevel())
                .map(RecipeHolder::value).map(r -> r.assemble(in)).orElse(ItemStack.EMPTY);
    }

    private static boolean on(ItemStack stack, BooleanProperty p) {
        BlockItemStateProperties s = stack.get(DataComponents.BLOCK_STATE);
        return s != null && Boolean.TRUE.equals(s.get(p));
    }

    /* Glass panes and glowstone dust turn two settings on; panes again turn clear glass off */
    private static void settings(GameTestHelper h) {
        ItemStack tank = full(Fluids.WATER);
        ItemStack once = craft(h, tank, new ItemStack(Items.GLASS_PANE), new ItemStack(Items.GLOWSTONE_DUST),
                new ItemStack(Items.GLASS_PANE));
        h.assertTrue(on(once, DecorativeTankBlock.CLEAR) && on(once, DecorativeTankBlock.GLOWING),
                "clear and glowing");
        h.assertFalse(on(once, DecorativeTankBlock.RESISTANT), "not resistant");
        h.assertValueEqual(FuelHolder.amount(once), DecorativeTankItem.FILL, "water kept");
        ItemStack twice = craft(h, once, new ItemStack(Items.GLASS_PANE));
        h.assertFalse(on(twice, DecorativeTankBlock.CLEAR), "clear turned off");
        h.assertTrue(on(twice, DecorativeTankBlock.GLOWING), "still glowing");
        h.assertTrue(craft(h, tank, new ItemStack(Items.STICK)).isEmpty(), "a stick sets nothing");
        ItemStack steel = new ItemStack(TorsionItems.STEEL_INGOT.get());
        ItemStack pane = new ItemStack(Items.GLASS_PANE);
        h.assertValueEqual(craft(h, steel, pane, steel, pane, pane, pane, steel, pane, steel).getCount(), 4,
                "tanks made");
        h.succeed();
    }

    /* Two tanks side by side join; the one set against stone does not */
    private static void joins(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 1, 1);
        BlockPos b = a.east();
        h.setBlock(a.west(), Blocks.STONE);
        h.setBlock(a, TorsionItems.DECORATIVE_TANK.get().getBlock().defaultBlockState());
        h.setBlock(b, TorsionItems.DECORATIVE_TANK.get().getBlock().defaultBlockState());
        h.succeedWhen(() -> {
            h.assertTrue(h.getBlockState(a).getValue(DecorativeTankBlock.JOINED.get(Direction.EAST)), "a joins b");
            h.assertTrue(h.getBlockState(b).getValue(DecorativeTankBlock.JOINED.get(Direction.WEST)), "b joins a");
            h.assertFalse(h.getBlockState(a).getValue(DecorativeTankBlock.JOINED.get(Direction.WEST)),
                    "a joins stone");
        });
    }

    /* TNT-sized blasts between two tanks: only the resistant one stands */
    private static void explosion(GameTestHelper h) {
        BlockPos plain = new BlockPos(1, 1, 2);
        BlockPos resistant = new BlockPos(3, 1, 2);
        BlockState tank = TorsionItems.DECORATIVE_TANK.get().getBlock().defaultBlockState();
        h.setBlock(plain, tank);
        h.setBlock(resistant, tank.setValue(DecorativeTankBlock.RESISTANT, true));
        Vec3 at = Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 1, 2)));
        h.getLevel().explode(null, at.x, at.y, at.z, 4, Level.ExplosionInteraction.BLOCK);
        h.assertBlockNotPresent(TorsionItems.DECORATIVE_TANK.get().getBlock(), plain);
        h.assertBlockPresent(TorsionItems.DECORATIVE_TANK.get().getBlock(), resistant);
        h.succeed();
    }
}
