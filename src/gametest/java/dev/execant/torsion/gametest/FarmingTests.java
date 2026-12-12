/*
 * In-world tests of canola and the compost bin
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.farming.CanolaBlock;
import dev.execant.torsion.farming.ComposterBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.loot.LootModifierManager;
import net.neoforged.neoforge.resource.NeoForgeReloadListeners;

final class FarmingTests {
    static final int MAX_TICKS = 100;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "canola_grows_with_bone_meal", FarmingTests::grows,
            "canola_dies_when_its_farmland_dries", FarmingTests::dries,
            "grown_canola_drops_seeds", FarmingTests::harvest,
            "dense_canola_seeds_sow_three_by_three", FarmingTests::dense,
            "canola_seeds_are_added_to_grass_and_chest_loot", FarmingTests::lootModifiers,
            "compost_bin_rots_meat_while_warm", FarmingTests::compost,
            "compost_bin_kills_its_yeast_when_hot", FarmingTests::tooHot);

    private FarmingTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    private static void farmland(GameTestHelper h, BlockPos pos, int moisture) {
        h.setBlock(pos, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, moisture));
    }

    private static ComposterBlockEntity composter(GameTestHelper h, int temperature) {
        h.setBlock(at(2, 2), TorsionBlocks.COMPOSTER.get());
        ComposterBlockEntity be = h.getBlockEntity(at(2, 2), ComposterBlockEntity.class);
        be.setItem(ComposterBlockEntity.MATTER, new ItemStack(Items.BEEF, 4));
        be.setItem(ComposterBlockEntity.YEAST, new ItemStack(TorsionItems.YEAST.get(), 8));
        be.addTemperature(temperature);
        return be;
    }

    /* At 50 degrees a batch takes 34 ticks, and beef makes four compost */
    private static void compost(GameTestHelper h) {
        ComposterBlockEntity be = composter(h, 50);
        h.succeedWhen(() -> h.assertTrue(be.getItem(ComposterBlockEntity.OUTPUT).is(TorsionItems.COMPOST.get())
                && be.getItem(ComposterBlockEntity.OUTPUT).getCount() >= 4, "compost"));
    }

    private static void tooHot(GameTestHelper h) {
        ComposterBlockEntity be = composter(h, 90);
        h.runAfterDelay(60, () -> {
            h.assertTrue(be.getItem(ComposterBlockEntity.OUTPUT).isEmpty(), "compost at " + be.temperature());
            h.assertTrue(be.getItem(ComposterBlockEntity.MATTER).getCount() == 4, "beef");
            h.succeed();
        });
    }

    private static BlockPos planted(GameTestHelper h, int age) {
        farmland(h, at(2, 2), FarmlandBlock.MAX_MOISTURE);
        h.setBlock(at(3, 2), Blocks.WATER);
        BlockPos pos = at(2, 2).above();
        h.setBlock(pos, TorsionBlocks.CANOLA.get().defaultBlockState().setValue(CanolaBlock.AGE, age));
        return pos;
    }

    private static void grows(GameTestHelper h) {
        BlockPos pos = planted(h, 0);
        CanolaBlock block = TorsionBlocks.CANOLA.get();
        for (int i = 0; i < CanolaBlock.GROWN; i++) {
            BlockState s = h.getBlockState(pos);
            if (block.isValidBonemealTarget(h.getLevel(), h.absolutePos(pos), s)) {
                block.performBonemeal(h.getLevel(), h.getLevel().getRandom(), h.absolutePos(pos), s);
            }
        }
        h.assertValueEqual(h.getBlockState(pos).getValue(CanolaBlock.AGE), CanolaBlock.GROWN, "age");
        h.assertFalse(block.isValidBonemealTarget(h.getLevel(), h.absolutePos(pos), h.getBlockState(pos)),
                "grown canola takes bone meal");
        h.succeed();
    }

    private static void dries(GameTestHelper h) {
        BlockPos pos = planted(h, 4);
        farmland(h, at(2, 2), 0);
        h.succeedWhen(() -> {
            h.assertBlockNotPresent(TorsionBlocks.CANOLA.get(), pos);
            h.assertItemEntityPresent(TorsionItems.CANOLA_SEEDS.get(), pos, 2);
        });
    }

    private static void harvest(GameTestHelper h) {
        BlockPos pos = planted(h, CanolaBlock.GROWN);
        h.getLevel().destroyBlock(h.absolutePos(pos), true);
        h.succeedWhen(() -> {
            int seeds = h.getEntities(EntityTypes.ITEM, pos, 2).stream()
                    .mapToInt(e -> e.getItem().getCount()).sum();
            h.assertTrue(seeds >= 2, "seeds dropped: " + seeds);
        });
    }

    private static void dense(GameTestHelper h) {
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                farmland(h, at(x, z), FarmlandBlock.MAX_MOISTURE);
            }
        }
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(TorsionItems.DENSE_CANOLA_SEEDS.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos soil = h.absolutePos(at(2, 2));
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(soil), Direction.UP, soil, false)));
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                h.assertBlockPresent(TorsionBlocks.CANOLA.get(), at(x, z).above());
            }
        }
        h.assertValueEqual(stack.getCount(), 1, "dense seeds left");
        h.succeed();
    }

    /* Every file under loot_modifiers is a modifier now: no index to list them in */
    private static void lootModifiers(GameTestHelper h) {
        LootModifierManager m = h.getLevel().getServer().getServerResources().managers()
                .getListener(NeoForgeReloadListeners.LOOT_MODIFIERS_KEY);
        for (String name : List.of("canola_from_grass", "canola_in_dungeons", "canola_in_mineshafts")) {
            h.assertTrue(m.getModifier(Torsion.id(name)) != null, name + " not loaded");
        }
        h.succeed();
    }
}
