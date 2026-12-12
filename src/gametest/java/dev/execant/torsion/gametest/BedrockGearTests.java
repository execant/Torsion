/*
 * In-world tests of the bedrock tools
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import dev.execant.torsion.gear.BedrockArmourItem;
import dev.execant.torsion.gear.BedrockGear;
import dev.execant.torsion.gear.BedrockSword;
import dev.execant.torsion.item.SpawnerItem;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

final class BedrockGearTests {
    static final int MAX_TICKS = 100;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("bedrock_tools_dig_at_their_own_speeds", BedrockGearTests::speeds),
            Map.entry("bedrock_tool_breaks_once_dulled", BedrockGearTests::dulled),
            Map.entry("bedrock_pickaxe_frees_infested_stone", BedrockGearTests::infested),
            Map.entry("bedrock_pickaxe_takes_a_spawner_whole", BedrockGearTests::spawner),
            Map.entry("bedrock_axe_fells_a_whole_tree", BedrockGearTests::fells),
            Map.entry("bedrock_hoe_tills_and_sows_five_by_five", BedrockGearTests::tills),
            Map.entry("bedrock_sword_tears_at_armour", BedrockGearTests::sword),
            Map.entry("bedrock_shears_take_any_block_whole", BedrockGearTests::shears),
            Map.entry("bedrock_sickle_cuts_leaves_whole", BedrockGearTests::sickle),
            Map.entry("bedrock_armour_comes_enchanted_and_unmoved", BedrockGearTests::armour),
            Map.entry("bedrock_armour_takes_33_35ths_of_a_blow", BedrockGearTests::blow),
            Map.entry("bedrock_suit_caps_what_reaches_a_player", BedrockGearTests::suit));

    private BedrockGearTests() {
    }

    private static ItemStack made(GameTestHelper h, Item item) {
        return BedrockGear.stack(item, h.getLevel().registryAccess());
    }

    /* The helper's mock player is always in creative, where nothing drops */
    private static ServerPlayer holding(GameTestHelper h, Item tool) {
        ServerPlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_tester"));
        p.setItemInHand(InteractionHand.MAIN_HAND, made(h, tool));
        return p;
    }

    private static int dropped(GameTestHelper h, Item item) {
        return h.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem)
                .filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static void speeds(GameTestHelper h) {
        ItemStack pick = made(h, TorsionItems.BEDROCK_PICKAXE.get());
        h.assertValueEqual(pick.getDestroySpeed(Blocks.OBSIDIAN.defaultBlockState()), 48F, "pickaxe on obsidian");
        h.assertValueEqual(pick.getDestroySpeed(TorsionBlocks.BLAST_GLASS.get().defaultBlockState()), 48F,
                "pickaxe on blast glass");
        h.assertValueEqual(pick.getDestroySpeed(TorsionBlocks.BLAST_PANE.get().defaultBlockState()), 32F,
                "pickaxe on blast glass pane");
        h.assertValueEqual(pick.getDestroySpeed(Blocks.DIAMOND_ORE.defaultBlockState()), 24F, "pickaxe on ore");
        h.assertValueEqual(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()), 12F, "pickaxe on stone");
        h.assertValueEqual(pick.getDestroySpeed(Blocks.DIRT.defaultBlockState()), 6F, "pickaxe on dirt");
        h.assertTrue(pick.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "obsidian not mined");
        ItemStack axe = made(h, TorsionItems.BEDROCK_AXE.get());
        h.assertValueEqual(axe.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState()), 20F, "axe on a log");
        h.assertValueEqual(axe.getDestroySpeed(Blocks.STONE.defaultBlockState()), 1F, "axe on stone");
        ItemStack shovel = made(h, TorsionItems.BEDROCK_SHOVEL.get());
        h.assertValueEqual(shovel.getDestroySpeed(Blocks.DIRT.defaultBlockState()), 24F, "shovel on dirt");
        h.assertFalse(pick.isDamageableItem(), "pickaxe wears");
        h.succeed();
    }

    /* Carried by a zombie, since a fresh player shrugs off harm for its first few seconds */
    private static void dulled(GameTestHelper h) {
        LivingEntity holder = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 4));
        ItemStack kept = made(h, TorsionItems.BEDROCK_SWORD.get());
        ItemStack bare = new ItemStack(TorsionItems.BEDROCK_SWORD.get());
        kept.inventoryTick(h.getLevel(), holder, EquipmentSlot.MAINHAND);
        h.assertValueEqual(kept.getCount(), 1, "enchanted sword");
        h.assertValueEqual(holder.getHealth(), holder.getMaxHealth(), "health with an enchanted sword");
        bare.inventoryTick(h.getLevel(), holder, EquipmentSlot.MAINHAND);
        h.assertTrue(bare.isEmpty(), "bare sword kept");
        h.assertValueEqual(holder.getHealth(), holder.getMaxHealth() - 10, "health after the bare sword broke");
        h.succeed();
    }

    private static void infested(GameTestHelper h) {
        BlockPos pos = new BlockPos(5, 1, 4);
        h.setBlock(pos, Blocks.INFESTED_STONE);
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_PICKAXE.get());
        p.gameMode.destroyBlock(h.absolutePos(pos));
        h.assertBlockPresent(Blocks.AIR, pos);
        h.assertValueEqual(dropped(h, Items.STONE), 1, "stone freed");
        h.assertEntityNotPresent(EntityTypes.SILVERFISH);
        h.assertEntityPresent(EntityTypes.EXPERIENCE_ORB);
        h.succeed();
    }

    static boolean spawnerDropped(GameTestHelper h, EntityType<?> mob) {
        return h.getEntities(EntityTypes.ITEM).stream().map(ItemEntity::getItem).anyMatch(s ->
                s.is(TorsionItems.SPAWNER.get()) && s.get(TorsionComponents.SPAWNER_MOB.get()) == mob);
    }

    /*
     * A spawner comes away with its zombie and sets down again with it; a fake player lets nothing
     * out, a player breaking it by hand a swarm
     */
    private static void spawner(GameTestHelper h) {
        BlockPos pos = new BlockPos(5, 2, 4);
        BlockPos at = h.absolutePos(pos);
        h.setBlock(pos, Blocks.SPAWNER);
        h.getBlockEntity(pos, SpawnerBlockEntity.class).setEntityId(EntityTypes.ZOMBIE, h.getLevel().getRandom());
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_PICKAXE.get());
        p.gameMode.destroyBlock(at);
        h.assertBlockPresent(Blocks.AIR, pos);
        h.assertTrue(spawnerDropped(h, EntityTypes.ZOMBIE), "no zombie spawner");
        h.assertEntityNotPresent(EntityTypes.ZOMBIE);
        ItemStack item = SpawnerItem.of(EntityTypes.ZOMBIE);
        h.assertValueEqual(item.getHoverName().getString(), "Zombie Spawner", "name");
        p.setItemInHand(InteractionHand.MAIN_HAND, item);
        item.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
        h.assertBlockPresent(Blocks.SPAWNER, pos);
        h.assertTrue(item.isEmpty(), "spawner item kept");
        SpawnerBlockEntity placed = h.getBlockEntity(pos, SpawnerBlockEntity.class);
        h.assertValueEqual(SpawnerItem.mob(h.getLevel(), at, placed), EntityTypes.ZOMBIE, "placed creature");
        ServerPlayer hand = h.makeMockServerPlayerInLevel();
        hand.setItemInHand(InteractionHand.MAIN_HAND, made(h, TorsionItems.BEDROCK_PICKAXE.get()));
        hand.gameMode.destroyBlock(at);
        h.assertBlockPresent(Blocks.AIR, pos);
        int swarm = h.getEntities(EntityTypes.ZOMBIE).size();
        h.assertTrue(swarm >= 1 && swarm <= 36, "swarm of " + swarm);
        h.succeed();
    }

    /* A trunk of 5 under a crown of wild leaves; a kept leaf and a lone log beside it stay */
    private static void fells(GameTestHelper h) {
        BlockState wild = Blocks.OAK_LEAVES.defaultBlockState();
        for (int x = 3; x <= 7; x++) {
            for (int y = 4; y <= 6; y++) {
                for (int z = 2; z <= 6; z++) {
                    h.setBlock(new BlockPos(x, y, z), wild);
                }
            }
        }
        for (int y = 1; y <= 5; y++) {
            h.setBlock(new BlockPos(5, y, 4), Blocks.OAK_LOG);
        }
        BlockPos kept = new BlockPos(8, 5, 4);
        h.setBlock(kept, wild.setValue(LeavesBlock.PERSISTENT, true));
        BlockPos lone = new BlockPos(10, 1, 4);
        h.setBlock(lone, Blocks.OAK_LOG);
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_AXE.get());
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(5, 1, 4)));
        h.assertBlockNotPresent(Blocks.OAK_LOG, new BlockPos(5, 5, 4));
        h.assertBlockNotPresent(Blocks.OAK_LEAVES, new BlockPos(3, 6, 2));
        h.assertBlockPresent(Blocks.OAK_LEAVES, kept);
        h.assertBlockPresent(Blocks.OAK_LOG, lone);
        h.assertValueEqual(dropped(h, Items.OAK_LOG), 5, "logs felled");
        h.succeed();
    }

    private static UseOnContext click(GameTestHelper h, ServerPlayer p, BlockPos pos) {
        BlockPos abs = h.absolutePos(pos);
        return new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs).add(0, 0.5, 0), Direction.UP, abs, false));
    }

    /* Tilled from x 3 and sown from x 9, 5 by 5 each; sowing runs out after 10 seeds */
    private static void tills(GameTestHelper h) {
        for (int x = 0; x < 12; x++) {
            for (int z = 1; z < 8; z++) {
                h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
            }
        }
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_HOE.get());
        ItemStack hoe = p.getMainHandItem();
        hoe.useOn(click(h, p, new BlockPos(3, 1, 4)));
        int tilled = 0;
        for (int x = 1; x <= 5; x++) {
            for (int z = 2; z <= 6; z++) {
                BlockState s = h.getBlockState(new BlockPos(x, 1, z));
                if (s.is(Blocks.FARMLAND) && s.getValue(FarmlandBlock.MOISTURE) == 2) {
                    tilled++;
                }
            }
        }
        h.assertValueEqual(tilled, 25, "furrows half wet");
        h.assertBlockPresent(Blocks.DIRT, new BlockPos(0, 1, 4));
        p.getInventory().add(new ItemStack(Items.WHEAT_SEEDS, 10));
        p.setShiftKeyDown(true);
        hoe.useOn(click(h, p, new BlockPos(9, 1, 4)));
        int sown = 0;
        for (int x = 7; x <= 11; x++) {
            for (int z = 2; z <= 6; z++) {
                sown += h.getBlockState(new BlockPos(x, 1, z)).is(Blocks.GRASS_BLOCK) ? 1 : 0;
            }
        }
        h.assertValueEqual(sown, 10, "grass sown");
        h.assertValueEqual(p.getInventory().countItem(Items.WHEAT_SEEDS), 0, "seeds left");
        h.succeed();
    }

    private static void sword(GameTestHelper h) {
        LivingEntity zombie = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 4));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_SWORD.get());
        ItemStack sword = p.getMainHandItem();
        sword.getItem().hurtEnemy(sword, zombie, p);
        h.assertValueEqual(zombie.getItemBySlot(EquipmentSlot.HEAD).getDamageValue(), BedrockSword.ARMOUR_WEAR,
                "helmet wear");
        double blow = sword.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .compute(Attributes.ATTACK_DAMAGE, 0, EquipmentSlot.MAINHAND);
        h.assertValueEqual(blow, (double) BedrockSword.DAMAGE, "blow on top of the fist");
        h.succeed();
    }

    private static void shears(GameTestHelper h) {
        BlockPos stone = new BlockPos(4, 1, 4);
        BlockPos ore = new BlockPos(6, 1, 4);
        h.setBlock(stone, Blocks.STONE);
        h.setBlock(ore, Blocks.DIAMOND_ORE);
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_SHEARS.get());
        p.gameMode.destroyBlock(h.absolutePos(stone));
        p.gameMode.destroyBlock(h.absolutePos(ore));
        h.assertValueEqual(dropped(h, Items.STONE), 1, "stone whole");
        h.assertValueEqual(dropped(h, Items.DIAMOND_ORE), 1, "ore whole");
        h.assertValueEqual(dropped(h, Items.COBBLESTONE) + dropped(h, Items.DIAMOND), 0, "broken drops");
        h.succeed();
    }

    private static void wear(LivingEntity e, GameTestHelper h) {
        e.setItemSlot(EquipmentSlot.HEAD, made(h, TorsionItems.BEDROCK_HELMET.get()));
        e.setItemSlot(EquipmentSlot.CHEST, made(h, TorsionItems.BEDROCK_CHESTPLATE.get()));
        e.setItemSlot(EquipmentSlot.LEGS, made(h, TorsionItems.BEDROCK_LEGGINGS.get()));
        e.setItemSlot(EquipmentSlot.FEET, made(h, TorsionItems.BEDROCK_BOOTS.get()));
    }

    private static void armour(GameTestHelper h) {
        LivingEntity stand = h.spawn(EntityTypes.ARMOR_STAND, new BlockPos(5, 1, 4));
        wear(stand, h);
        ItemStack helmet = stand.getItemBySlot(EquipmentSlot.HEAD);
        int respiration = helmet.getEnchantmentLevel(
                h.getLevel().registryAccess().getOrThrow(Enchantments.RESPIRATION));
        h.assertValueEqual(respiration, 3, "helmet respiration");
        h.assertFalse(helmet.isDamageableItem(), "helmet wears");
        h.runAfterDelay(2, () -> {
            /* 33 points, but the armour attribute stops at 30 */
            h.assertValueEqual(stand.getArmorValue(), 30, "armour points");
            h.assertValueEqual(stand.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 1.0,
                    "knockback resistance");
            h.succeed();
        });
    }

    /* A skeleton has no armour of its own to add; cactus is a plain blow */
    private static void blow(GameTestHelper h) {
        LivingEntity skeleton = h.spawnWithNoFreeWill(EntityTypes.SKELETON, new BlockPos(5, 1, 4));
        wear(skeleton, h);
        h.runAfterDelay(2, () -> {
            skeleton.hurtServer(h.getLevel(), h.getLevel().damageSources().cactus(), 20);
            float taken = skeleton.getMaxHealth() - skeleton.getHealth();
            h.assertTrue(Math.abs(taken - 20 * 2 / 35F) < 1e-3, "harm taken " + taken);
            h.succeed();
        });
    }

    private static LivingIncomingDamageEvent hit(LivingEntity e, DamageSource source, float amount) {
        LivingIncomingDamageEvent event = new LivingIncomingDamageEvent(e, new DamageContainer(source, amount));
        BedrockArmourItem.onIncomingDamage(event);
        return event;
    }

    private static void suit(GameTestHelper h) {
        ServerPlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_tester"));
        wear(p, h);
        DamageSources hurt = h.getLevel().damageSources();
        LivingEntity zombie = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 4));
        LivingIncomingDamageEvent blow = hit(p, hurt.mobAttack(zombie), 40);
        h.assertFalse(blow.isCanceled(), "blow stopped");
        h.assertValueEqual(blow.getAmount(), 5F, "blow capped");
        h.assertTrue(hit(p, hurt.cactus(), 3).isCanceled(), "cactus felt");
        h.assertTrue(hit(p, hurt.generic(), 1).isCanceled(), "a scratch felt");
        LivingIncomingDamageEvent drown = hit(p, hurt.drown(), 1);
        h.assertFalse(drown.isCanceled(), "drowning stopped");
        h.assertTrue(Math.abs(drown.getAmount() - (1 - 33 / 75F)) < 1e-4, "drowning " + drown.getAmount());
        h.assertFalse(hit(p, hurt.fellOutOfWorld(), 4).isCanceled(), "the void stopped");
        h.succeed();
    }

    /* Leaves reach 6 across: the whole 5 by 5 sheet goes, each leaf as itself */
    private static void sickle(GameTestHelper h) {
        Block oak = Blocks.OAK_LEAVES;
        for (int x = 3; x <= 7; x++) {
            for (int z = 2; z <= 6; z++) {
                h.setBlock(new BlockPos(x, 2, z), oak);
            }
        }
        ServerPlayer p = holding(h, TorsionItems.BEDROCK_SICKLE.get());
        p.gameMode.destroyBlock(h.absolutePos(new BlockPos(5, 2, 4)));
        h.assertValueEqual(dropped(h, Items.OAK_LEAVES), 25, "leaves cut whole");
        h.assertValueEqual(p.getMainHandItem().getDamageValue(), 0, "sickle wear");
        h.succeed();
    }
}
