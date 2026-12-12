/*
 * In-world tests of tools, weapons and armour
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.gear.SteelGear;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class GearTests {
    static final int MAX_TICKS = 100;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "steel_tools_cut_a_fifth_faster_than_iron", GearTests::speeds,
            "steel_sickle_reaps_ripe_wheat_and_replants_it", GearTests::reapsWheat,
            "steel_sickle_clears_a_tree_of_its_leaves", GearTests::clearsLeaves,
            "steel_sickle_strikes_the_kind_it_hits", GearTests::strikesKind,
            "steel_armour_gives_eighteen_points", GearTests::armour);

    private GearTests() {
    }

    private static void speeds(GameTestHelper h) {
        ItemStack pick = new ItemStack(TorsionItems.STEEL_PICKAXE.get());
        ItemStack axe = new ItemStack(TorsionItems.STEEL_AXE.get());
        BlockState stone = Blocks.STONE.defaultBlockState();
        h.assertValueEqual(new ItemStack(Items.IRON_PICKAXE).getDestroySpeed(stone), 6F, "iron pickaxe on stone");
        h.assertValueEqual(pick.getDestroySpeed(stone), 7.2F, "steel pickaxe on stone");
        h.assertValueEqual(pick.getDestroySpeed(Blocks.GLASS.defaultBlockState()), SteelGear.GLASS_SPEED,
                "steel pickaxe on glass");
        h.assertTrue(pick.isCorrectToolForDrops(Blocks.DIAMOND_ORE.defaultBlockState()), "diamond ore not mined");
        h.assertFalse(pick.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "obsidian mined");
        h.assertValueEqual(axe.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()), 7.2F, "steel axe on a log");
        h.assertValueEqual(axe.getDestroySpeed(Blocks.OAK_LEAVES.defaultBlockState()), SteelGear.LEAF_SPEED,
                "steel axe on leaves");
        h.assertValueEqual(pick.getMaxDamage(), SteelGear.DURABILITY, "pickaxe uses");
        h.succeed();
    }

    @SuppressWarnings("removal")
    private static ServerPlayer reaper(GameTestHelper h, Item tool) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.getAbilities().instabuild = false;
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
        return p;
    }

    private static BlockState wheat(int age) {
        return ((CropBlock) Blocks.WHEAT).getStateForAge(age);
    }

    private static int age(GameTestHelper h, BlockPos pos) {
        return h.getBlockState(pos).getValue(CropBlock.AGE);
    }

    /* Reaped from x 2, crops reach 4 across: the column at x 7 is out of reach */
    private static void reapsWheat(GameTestHelper h) {
        for (int x = 0; x < 8; x++) {
            for (int z = 0; z < 5; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND);
                h.setBlock(new BlockPos(x, 2, z), wheat(7));
            }
        }
        BlockPos green = new BlockPos(1, 2, 1);
        h.setBlock(green, wheat(3));
        ServerPlayer p = reaper(h, TorsionItems.STEEL_SICKLE.get());
        BlockPos origin = new BlockPos(2, 2, 2);
        p.gameMode.destroyBlock(h.absolutePos(origin));
        h.assertValueEqual(age(h, origin), 0, "reaped wheat");
        h.assertValueEqual(age(h, new BlockPos(6, 2, 4)), 0, "wheat 4 across");
        h.assertValueEqual(age(h, new BlockPos(7, 2, 0)), 7, "wheat out of reach");
        h.assertValueEqual(age(h, green), 3, "green wheat");
        int sheaves = h.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(Items.WHEAT)).mapToInt(ItemStack::getCount).sum();
        h.assertValueEqual(sheaves, 34, "wheat reaped");
        h.assertValueEqual(p.getMainHandItem().getDamageValue(), 17, "sickle wear for 34 crops");
        h.succeed();
    }

    private static void clearsLeaves(GameTestHelper h) {
        BlockState oak = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = 1; x < 6; x++) {
            for (int y = 1; y < 3; y++) {
                for (int z = 0; z < 5; z++) {
                    h.setBlock(new BlockPos(x, y, z), oak);
                }
            }
        }
        BlockPos birch = new BlockPos(5, 1, 0);
        h.setBlock(birch, Blocks.BIRCH_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        ServerPlayer p = reaper(h, TorsionItems.STEEL_SICKLE.get());
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(3, 2, 2)));
        for (int x = 1; x < 6; x++) {
            h.assertBlockNotPresent(Blocks.OAK_LEAVES, new BlockPos(x, 1, 4));
        }
        h.assertBlockPresent(Blocks.BIRCH_LEAVES, birch);
        h.assertValueEqual(p.getMainHandItem().getDamageValue(), 4, "sickle wear for 49 leaves");
        h.succeed();
    }

    private static void strikesKind(GameTestHelper h) {
        LivingEntity struck = h.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(1, 1, 1));
        LivingEntity near = h.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(4, 1, 3));
        LivingEntity far = h.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(7, 1, 4));
        LivingEntity monster = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(2, 1, 3));
        ServerPlayer p = reaper(h, TorsionItems.STEEL_SICKLE.get());
        p.snapTo(h.absoluteVec(Vec3.atCenterOf(new BlockPos(7, 1, 0))));
        ItemStack sickle = p.getMainHandItem();
        sickle.getItem().onLeftClickEntity(sickle, p, struck);
        h.assertTrue(near.getHealth() < near.getMaxHealth(), "cow 3 blocks off unhurt");
        h.assertValueEqual(far.getHealth(), far.getMaxHealth(), "cow 6 blocks off");
        h.assertValueEqual(monster.getHealth(), monster.getMaxHealth(), "zombie beside the cow");
        h.assertValueEqual(struck.getHealth(), struck.getMaxHealth(), "the cow struck, before the blow lands");
        AABB zone = new AABB(struck.position(), struck.position()).inflate(4, 2, 4);
        int inside = h.getLevel().getEntitiesOfClass(LivingEntity.class, zone).size();
        h.assertValueEqual(sickle.getDamageValue(), 10 * inside, "sickle wear");
        h.succeed();
    }

    private static void armour(GameTestHelper h) {
        LivingEntity stand = h.spawn(EntityTypes.ARMOR_STAND, new BlockPos(3, 1, 2));
        stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(TorsionItems.STEEL_HELMET.get()));
        stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(TorsionItems.STEEL_CHESTPLATE.get()));
        stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(TorsionItems.STEEL_LEGGINGS.get()));
        stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(TorsionItems.STEEL_BOOTS.get()));
        h.runAfterDelay(2, () -> {
            h.assertValueEqual(stand.getArmorValue(), 18, "armour points");
            h.assertValueEqual(new ItemStack(TorsionItems.STEEL_HELMET.get()).getMaxDamage(), 24 * 11,
                    "helmet uses");
            h.succeed();
        });
    }
}
