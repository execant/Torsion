/*
 * In-world tests of gearbox wear, lubricant and bearings
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.bench.BenchBlockEntity;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

final class WearTests {
    /* Starvation needs 100 ticks, then wears with chance 1/40 a tick */
    static final int MAX_TICKS = 600;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "worn_gearbox_loses_torque", WearTests::wornGearboxLosesTorque,
            "dry_gearbox_wears", WearTests::dryGearboxWears,
            "lubricant_bucket_fills_gearbox", WearTests::bucketFillsGearbox,
            "gearbox_mends_with_its_gear", WearTests::mendsWithItsGear,
            "gearbox_takes_bearings", WearTests::takesBearings,
            "gearbox_keeps_wear_as_item", WearTests::keepsWearAsItem);

    private static final BlockPos ENGINE = new BlockPos(1, 1, 2);
    private static final BlockPos BOX = new BlockPos(2, 1, 2);

    private WearTests() {
    }

    private static ItemStack gearboxItem(int wear, int lubricant) {
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get());
        stack.set(TorsionComponents.RATIO, 4);
        stack.set(TorsionComponents.WEAR, wear);
        stack.set(TorsionComponents.LUBRICANT, lubricant);
        return stack;
    }

    private static GearboxBlockEntity gearbox(GameTestHelper h, ItemStack stack, boolean driven) {
        if (driven) {
            h.setBlock(ENGINE, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
            h.setBlock(ENGINE.west(), Blocks.REDSTONE_BLOCK);
        }
        h.setBlock(BOX, TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        GearboxBlockEntity be = h.getBlockEntity(BOX, GearboxBlockEntity.class);
        be.applyComponentsFromItemStack(stack);
        return be;
    }

    private static Item bearing(ShaftMaterial m) {
        return TorsionItems.part(GearPart.BEARING, m);
    }

    private static void use(GameTestHelper h, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        h.useBlock(BOX, player);
    }

    /* 16 N·m at 0.99^69, just under half */
    private static void wornGearboxLosesTorque(GameTestHelper h) {
        GearboxBlockEntity be = gearbox(h, gearboxItem(69, 1000), true);
        h.succeedWhen(() -> h.assertValueEqual(be.output(), new Drive(7, 64), "worn output"));
    }

    private static void dryGearboxWears(GameTestHelper h) {
        GearboxBlockEntity be = gearbox(h, gearboxItem(0, 0), true);
        h.succeedWhen(() -> h.assertTrue(be.damage() > 0, "dry gearbox not worn"));
    }

    private static void bucketFillsGearbox(GameTestHelper h) {
        GearboxBlockEntity be = gearbox(h, gearboxItem(0, 11000), false);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        use(h, player, new ItemStack(TorsionFluids.LUBRICANT.bucket().get()));
        h.assertValueEqual(be.lubricant(), 12000, "lubricant after a bucket");
        h.assertTrue(player.getMainHandItem().is(Items.BUCKET), "bucket not returned");
        h.assertValueEqual(be.signal(), 7, "comparator signal");

        player.setShiftKeyDown(true);
        use(h, player, new ItemStack(Items.BUCKET));
        h.assertValueEqual(be.lubricant(), 0, "lubricant after draining");

        be.addLubricant(23500);
        player.setShiftKeyDown(false);
        use(h, player, new ItemStack(TorsionFluids.LUBRICANT.bucket().get()));
        h.assertValueEqual(be.lubricant(), 23500, "overfilled");
        h.succeed();
    }

    private static void mendsWithItsGear(GameTestHelper h) {
        GearboxBlockEntity be = gearbox(h, gearboxItem(400, 1000), false);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        use(h, player, new ItemStack(TorsionItems.part(GearPart.GEAR, ShaftMaterial.STONE), 2));
        h.assertValueEqual(be.damage(), 400, "mended by a stone gear");
        use(h, player, new ItemStack(TorsionItems.part(GearPart.GEAR, ShaftMaterial.STEEL), 2));
        h.assertTrue(be.damage() < 400, "steel gear did not mend");
        h.assertValueEqual(player.getMainHandItem().getCount(), 1, "gears left");
        h.succeed();
    }

    private static void takesBearings(GameTestHelper h) {
        GearboxBlockEntity be = gearbox(h, gearboxItem(0, 1000), false);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        use(h, player, new ItemStack(bearing(ShaftMaterial.BEDROCK)));
        h.assertValueEqual(be.bearing(), ShaftMaterial.STEEL, "bearing three tiers up");
        h.assertValueEqual(player.getMainHandItem().getCount(), 1, "refused bearing used up");

        use(h, player, new ItemStack(bearing(ShaftMaterial.DIAMOND)));
        h.assertValueEqual(be.bearing(), ShaftMaterial.DIAMOND, "bearing");
        h.assertTrue(player.getMainHandItem().isEmpty(), "diamond bearing not used up");
        use(h, player, new ItemStack(bearing(ShaftMaterial.TUNGSTEN)));
        h.assertValueEqual(be.bearing(), ShaftMaterial.TUNGSTEN, "bearing");
        h.assertItemEntityPresent(bearing(ShaftMaterial.DIAMOND), BOX, 2);
        h.succeed();
    }

    private static void keepsWearAsItem(GameTestHelper h) {
        GearboxBlockEntity be = gearbox(h, gearboxItem(30, 4000), false);
        be.fitBearing(ShaftMaterial.DIAMOND);
        h.getLevel().destroyBlock(h.absolutePos(BOX), true);
        List<ItemEntity> drops = h.getLevel().getEntities(EntityTypes.ITEM, new AABB(h.absolutePos(BOX)).inflate(2),
                e -> e.getItem().is(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get()));
        h.assertValueEqual(drops.size(), 1, "gearbox drops");
        ItemStack drop = drops.getFirst().getItem();
        h.assertValueEqual(drop.get(TorsionComponents.WEAR), 30, "wear");
        h.assertValueEqual(drop.get(TorsionComponents.LUBRICANT), 4000, "lubricant");
        h.assertValueEqual(drop.get(TorsionComponents.BEARING), ShaftMaterial.DIAMOND, "bearing");

        h.setBlock(BOX, TorsionBlocks.ENGINEERING_BENCH.get());
        BenchBlockEntity bench = h.getBlockEntity(BOX, BenchBlockEntity.class);
        bench.setItem(4, drop);
        h.assertFalse(bench.takeApart(h.getLevel()), "worn gearbox taken apart");
        h.succeed();
    }
}
