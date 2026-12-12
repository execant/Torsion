/*
 * In-world tests of the spring-charged tools and the bench's bedrock upgrades
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import dev.execant.torsion.bench.BenchBlockEntity;
import dev.execant.torsion.gear.BedrockGear;
import dev.execant.torsion.gear.NightSight;
import dev.execant.torsion.gear.SpringBootsItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.tool.FireballLauncherItem;
import dev.execant.torsion.tool.GravelGunItem;
import dev.execant.torsion.tool.HandPumpItem;
import dev.execant.torsion.tool.PatternMenu;
import dev.execant.torsion.tool.StunGunItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.EnderManAngerEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

final class ToolTests {
    static final int MAX_TICKS = 100;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("bench_trades_a_tools_charge_with_a_coil", ToolTests::swap),
            Map.entry("range_finder_spends_a_kj_on_a_reading", ToolTests::rangeFinder),
            Map.entry("ultrasound_hears_ore_below", ToolTests::ultrasound),
            Map.entry("motion_tracker_names_what_it_sees", ToolTests::tracker),
            Map.entry("goggles_see_in_the_dark_while_wound", ToolTests::goggles),
            Map.entry("bench_fits_night_vision_and_a_visor", ToolTests::upgrades),
            Map.entry("visor_keeps_endermen_calm", ToolTests::visor),
            Map.entry("spring_boots_spring_while_wound", ToolTests::springBoots),
            Map.entry("bench_fits_springs_to_bedrock_boots", ToolTests::bedrockSprings),
            Map.entry("stun_gun_throws_back_what_it_faces", ToolTests::stun),
            Map.entry("stun_gun_shakes_loose_and_brittle_blocks", ToolTests::shake),
            Map.entry("vacuum_draws_items_and_empties_chests", ToolTests::vacuum),
            Map.entry("gravel_gun_fires_gravel_by_the_charge", ToolTests::gravelGun),
            Map.entry("gravel_gun_shot_climbs_with_the_charge", ToolTests::gravelDamage),
            Map.entry("gravel_gun_wounds_through_any_armour", ToolTests::gravelArmour),
            Map.entry("fireball_launcher_wants_fire_charges", ToolTests::launcherCharges),
            Map.entry("fireball_launcher_blast_grows_with_the_draw", ToolTests::launcher),
            Map.entry("hand_crafter_crafts_away_from_a_table", ToolTests::handCrafter),
            Map.entry("crafting_pattern_takes_down_a_recipe_for_each_machine", ToolTests::pattern),
            Map.entry("hand_pump_takes_up_a_pool_with_aqua_affinity", ToolTests::pumpPool),
            Map.entry("hand_pump_fills_a_tank_and_puts_a_source_down", ToolTests::pumpTank),
            Map.entry("handheld_piston_pushes_a_block_or_a_line", ToolTests::piston),
            Map.entry("handheld_piston_leaves_a_line_it_cannot_move", ToolTests::pistonBlocked));

    private ToolTests() {
    }

    /* A fake player that keeps what it is told */
    private static final class Listener extends FakePlayer {
        final List<Component> heard = new ArrayList<>();

        Listener(GameTestHelper h) {
            super(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_tester"));
        }

        @Override
        public void sendSystemMessage(Component message, boolean overlay) {
            heard.add(message);
        }

        boolean heard(String key) {
            return heard.stream().anyMatch(c -> c.getContents() instanceof TranslatableContents t
                    && t.getKey().equals(key));
        }
    }

    private static Listener holding(GameTestHelper h, Item tool, int charge, BlockPos at, float yaw, float pitch) {
        Listener p = new Listener(h);
        ItemStack stack = new ItemStack(tool);
        TensionCoilItem.setCharge(stack, charge);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        Vec3 v = h.absoluteVec(Vec3.atBottomCenterOf(at));
        p.snapTo(v.x, v.y, v.z, yaw, pitch);
        /* A living entity looks the way its head faces */
        p.setYHeadRot(yaw);
        p.yHeadRotO = yaw;
        return p;
    }

    private static int use(GameTestHelper h, Listener p) {
        ItemStack stack = p.getMainHandItem();
        stack.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        return TensionCoilItem.charge(stack);
    }

    private static void swap(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, TorsionBlocks.ENGINEERING_BENCH.get());
        BenchBlockEntity bench = h.getBlockEntity(pos, BenchBlockEntity.class);
        ItemStack tool = new ItemStack(TorsionItems.ULTRASOUND.get());
        TensionCoilItem.setCharge(tool, 7);
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, 500);
        bench.setItem(0, tool);
        bench.setItem(4, coil);
        h.assertValueEqual(TensionCoilItem.charge(bench.result(h.getLevel())), 500, "tool charge shown");
        ItemStack out = bench.craft(h.getLevel());
        h.assertTrue(out.is(TorsionItems.ULTRASOUND.get()), "tool out");
        h.assertValueEqual(TensionCoilItem.charge(out), 500, "tool charge");
        h.assertTrue(bench.getItem(0).isEmpty(), "tool left in the grid");
        h.assertValueEqual(TensionCoilItem.charge(bench.getItem(4)), 7, "coil charge");
        bench.setItem(1, new ItemStack(Items.STICK));
        h.assertTrue(bench.result(h.getLevel()).isEmpty(), "swap with a stick beside");
        h.succeed();
    }

    /* Facing east at a stone pillar 6 blocks off */
    private static void rangeFinder(GameTestHelper h) {
        h.setBlock(new BlockPos(7, 1, 2), Blocks.STONE);
        h.setBlock(new BlockPos(7, 2, 2), Blocks.STONE);
        Listener p = holding(h, TorsionItems.RANGE_FINDER.get(), 10, new BlockPos(1, 1, 2), -90, 0);
        h.assertValueEqual(use(h, p), 9, "charge after a reading");
        /* Feet to the corner of the pillar's upper block, which the eye meets: 5.612, in any locale */
        h.assertTrue(p.heard.stream().anyMatch(c -> c.getString().matches(".*5.612.*")), "reading: " + p.heard);
        Listener empty = holding(h, TorsionItems.RANGE_FINDER.get(), 0, new BlockPos(1, 1, 2), -90, 0);
        h.assertValueEqual(use(h, empty), 0, "charge of a run-down tool");
        h.assertTrue(empty.heard("message.torsion.charge.spent"), "run-down tool silent");
        h.succeed();
    }

    private static void ultrasound(GameTestHelper h) {
        h.setBlock(new BlockPos(3, 1, 2), Blocks.IRON_ORE);
        Listener p = holding(h, TorsionItems.ULTRASOUND.get(), 32, new BlockPos(3, 2, 2), 0, 90);
        h.assertValueEqual(use(h, p), 31, "charge after a sounding");
        h.assertTrue(p.heard("message.torsion.charge.low"), "low charge untold");
        h.assertTrue(p.heard("message.torsion.ultrasound.ore"), "ore unheard");
        h.succeed();
    }

    private static void tracker(GameTestHelper h) {
        h.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(6, 1, 2));
        Listener p = holding(h, TorsionItems.MOTION_TRACKER.get(), 10, new BlockPos(1, 1, 2), -90, 15);
        h.assertValueEqual(use(h, p), 9, "charge after a sweep");
        h.assertTrue(p.heard("message.torsion.motion_tracker"), "cow unseen");
        h.succeed();
    }

    private static boolean seesInTheDark(Listener p) {
        return p.hasEffect(MobEffects.NIGHT_VISION);
    }

    /* Worn goggles run down a kJ at a time and give night vision until spent; taking them off clears it */
    private static void goggles(GameTestHelper h) {
        Listener p = holding(h, Items.AIR, 0, new BlockPos(1, 1, 1), 0, 0);
        ItemStack goggles = new ItemStack(TorsionItems.NIGHT_VISION_GOGGLES.get());
        TensionCoilItem.setCharge(goggles, 1);
        p.setItemSlot(EquipmentSlot.HEAD, goggles);
        goggles.inventoryTick(h.getLevel(), p, EquipmentSlot.HEAD);
        h.assertTrue(seesInTheDark(p), "no night vision from wound goggles");
        for (int i = 0; i < 5000 && TensionCoilItem.charge(goggles) > 0; i++) {
            goggles.inventoryTick(h.getLevel(), p, EquipmentSlot.HEAD);
        }
        h.assertValueEqual(TensionCoilItem.charge(goggles), 0, "charge after 5000 ticks");
        h.assertTrue(p.heard("message.torsion.charge.spent"), "spent goggles silent");
        NightSight.onEquipmentChange(new LivingEquipmentChangeEvent(p, EquipmentSlot.HEAD, goggles, ItemStack.EMPTY));
        h.assertFalse(seesInTheDark(p), "night vision left after the goggles came off");

        p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 3600));
        NightSight.onEquipmentChange(new LivingEquipmentChangeEvent(p, EquipmentSlot.HEAD, goggles, ItemStack.EMPTY));
        h.assertTrue(seesInTheDark(p), "a potion's night vision taken away");
        p.removeEffect(MobEffects.NIGHT_VISION);

        ItemStack helmet = BedrockGear.stack(TorsionItems.BEDROCK_HELMET.get(), h.getLevel().registryAccess());
        helmet.set(TorsionComponents.NIGHT_VISION, Unit.INSTANCE);
        p.setItemSlot(EquipmentSlot.HEAD, helmet);
        helmet.inventoryTick(h.getLevel(), p, EquipmentSlot.HEAD);
        h.assertTrue(seesInTheDark(p), "no night vision from the fitted helmet");
        h.succeed();
    }

    private static void upgrades(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, TorsionBlocks.ENGINEERING_BENCH.get());
        BenchBlockEntity bench = h.getBlockEntity(pos, BenchBlockEntity.class);
        bench.setItem(3, BedrockGear.stack(TorsionItems.BEDROCK_HELMET.get(), h.getLevel().registryAccess()));
        bench.setItem(7, new ItemStack(TorsionItems.NIGHT_VISION_GOGGLES.get()));
        ItemStack helmet = bench.craft(h.getLevel());
        h.assertTrue(helmet.has(TorsionComponents.NIGHT_VISION), "no night vision fitted");
        h.assertTrue(bench.getItem(3).isEmpty() && bench.getItem(7).isEmpty(), "grid not used up");

        bench.setItem(0, new ItemStack(Items.STAINED_GLASS.red(), 2));
        bench.setItem(1, new ItemStack(Items.DIAMOND));
        bench.setItem(2, new ItemStack(Items.STAINED_GLASS.blue()));
        bench.setItem(4, helmet);
        ItemStack visored = bench.craft(h.getLevel());
        h.assertTrue(visored.has(TorsionComponents.VISOR) && visored.has(TorsionComponents.NIGHT_VISION),
                "visor not fitted beside night vision");
        h.assertValueEqual(bench.getItem(0).getCount(), 1, "red glass left");
        h.assertTrue(bench.getItem(1).isEmpty() && bench.getItem(4).isEmpty(), "diamond or helmet left");

        bench.setItem(0, new ItemStack(Items.STAINED_GLASS.red()));
        bench.setItem(1, new ItemStack(Items.DIAMOND));
        bench.setItem(2, new ItemStack(Items.GLASS));
        bench.setItem(4, BedrockGear.stack(TorsionItems.BEDROCK_HELMET.get(), h.getLevel().registryAccess()));
        h.assertTrue(bench.result(h.getLevel()).isEmpty(), "visor of clear glass");
        h.succeed();
    }

    private static void visor(GameTestHelper h) {
        EnderMan e = h.spawnWithNoFreeWill(EntityTypes.ENDERMAN, new BlockPos(3, 1, 3));
        Listener p = holding(h, Items.AIR, 0, new BlockPos(1, 1, 1), 0, 0);
        ItemStack helmet = BedrockGear.stack(TorsionItems.BEDROCK_HELMET.get(), h.getLevel().registryAccess());
        p.setItemSlot(EquipmentSlot.HEAD, helmet);
        h.assertFalse(NeoForge.EVENT_BUS.post(new EnderManAngerEvent(e, p)).isCanceled(), "bare helmet calms");
        helmet.set(TorsionComponents.VISOR, Unit.INSTANCE);
        h.assertTrue(NeoForge.EVENT_BUS.post(new EnderManAngerEvent(e, p)).isCanceled(), "visor angers");
        h.succeed();
    }

    private static double step(Listener p) {
        return p.getAttributeValue(Attributes.STEP_HEIGHT);
    }

    /* Wound boots give jump boost IV, speed III and a tall step, crouching aside; off, the step goes */
    private static void springBoots(GameTestHelper h) {
        Listener p = holding(h, Items.AIR, 0, new BlockPos(1, 1, 1), 0, 0);
        double usual = step(p);
        ItemStack boots = new ItemStack(TorsionItems.SPRING_BOOTS.get());
        p.setItemSlot(EquipmentSlot.FEET, boots);
        boots.inventoryTick(h.getLevel(), p, EquipmentSlot.FEET);
        h.assertFalse(p.hasEffect(MobEffects.JUMP_BOOST), "run-down boots spring");
        TensionCoilItem.setCharge(boots, 100);
        boots.inventoryTick(h.getLevel(), p, EquipmentSlot.FEET);
        h.assertValueEqual(p.getEffect(MobEffects.JUMP_BOOST).getAmplifier(), 3, "jump boost amplifier");
        h.assertValueEqual(p.getEffect(MobEffects.SPEED).getAmplifier(), 2, "speed amplifier");
        h.assertValueEqual(step(p), usual + SpringBootsItem.STEP, "step height");
        p.setShiftKeyDown(true);
        boots.inventoryTick(h.getLevel(), p, EquipmentSlot.FEET);
        h.assertValueEqual(step(p), usual, "step height crouching");
        p.setShiftKeyDown(false);
        boots.inventoryTick(h.getLevel(), p, EquipmentSlot.FEET);
        SpringBootsItem.onEquipmentChange(
                new LivingEquipmentChangeEvent(p, EquipmentSlot.FEET, boots, ItemStack.EMPTY));
        h.assertValueEqual(step(p), usual, "step height with the boots off");
        h.succeed();
    }

    private static void bedrockSprings(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, TorsionBlocks.ENGINEERING_BENCH.get());
        BenchBlockEntity bench = h.getBlockEntity(pos, BenchBlockEntity.class);
        bench.setItem(2, new ItemStack(TorsionItems.SPRING_BOOTS.get()));
        bench.setItem(6, BedrockGear.stack(TorsionItems.BEDROCK_BOOTS.get(), h.getLevel().registryAccess()));
        ItemStack boots = bench.craft(h.getLevel());
        h.assertTrue(boots.is(TorsionItems.BEDROCK_SPRING_BOOTS.get()), "no bedrock spring boots");
        h.assertValueEqual(boots.getEnchantmentLevel(h.getLevel().registryAccess()
                .getOrThrow(Enchantments.FEATHER_FALLING)), 4, "feather falling");

        Listener p = holding(h, Items.AIR, 0, new BlockPos(1, 1, 1), 0, 0);
        p.setItemSlot(EquipmentSlot.FEET, boots);
        boots.inventoryTick(h.getLevel(), p, EquipmentSlot.FEET);
        h.assertTrue(p.hasEffect(MobEffects.JUMP_BOOST), "bedrock springs need winding");
        h.assertValueEqual(boots.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .compute(Attributes.ARMOR, 0, EquipmentSlot.FEET), 5.0, "armour of bedrock spring boots");
        h.succeed();
    }

    /* A cow 3 blocks east is thrown further east */
    private static void stun(GameTestHelper h) {
        Cow cow = h.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(4, 1, 2));
        Listener p = holding(h, TorsionItems.STUN_GUN.get(), 10, new BlockPos(1, 1, 2), -90, 20);
        h.assertValueEqual(use(h, p), 9, "charge after a blast");
        h.assertTrue(cow.getDeltaMovement().x > 0.5, "cow not thrown back: " + cow.getDeltaMovement());
        h.succeed();
    }

    private static UseOnContext aim(GameTestHelper h, Listener p, BlockPos at) {
        BlockPos abs = h.absolutePos(at);
        return new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false));
    }

    /* A row of 7 glass loses the 5 within 4 blocks of the one struck; a gravel patch goes whole */
    private static void shake(GameTestHelper h) {
        for (int x = 0; x < 7; x++) {
            h.setBlock(new BlockPos(x, 1, 1), Blocks.GLASS);
            h.setBlock(new BlockPos(x, 1, 3), Blocks.GRAVEL);
        }
        Listener p = holding(h, TorsionItems.STUN_GUN.get(), 100, new BlockPos(1, 1, 2), 0, 0);
        p.setShiftKeyDown(true);
        ItemStack gun = p.getMainHandItem();
        gun.useOn(aim(h, p, new BlockPos(0, 1, 1)));
        h.assertBlockPresent(Blocks.GLASS, new BlockPos(0, 1, 1));
        TensionCoilItem.setCharge(gun, StunGunItem.SHAKE_CHARGE + 10);
        gun.useOn(aim(h, p, new BlockPos(0, 1, 1)));
        for (int x = 0; x < 5; x++) {
            h.assertBlockNotPresent(Blocks.GLASS, new BlockPos(x, 1, 1));
        }
        h.assertBlockPresent(Blocks.GLASS, new BlockPos(5, 1, 1));
        gun.useOn(aim(h, p, new BlockPos(3, 1, 3)));
        for (int x = 0; x < 7; x++) {
            h.assertBlockNotPresent(Blocks.GRAVEL, new BlockPos(x, 1, 3));
        }
        h.assertValueEqual(TensionCoilItem.charge(gun), StunGunItem.SHAKE_CHARGE + 6, "charge after two shakes");
        h.succeed();
    }

    private static void vacuum(GameTestHelper h) {
        ItemEntity loose = h.spawnItem(Items.STICK, new Vec3(6.5, 1, 2.5));
        loose.setDeltaMovement(Vec3.ZERO);
        Listener p = holding(h, TorsionItems.HAND_VACUUM.get(), 10, new BlockPos(1, 1, 2), -90, 30);
        h.assertValueEqual(use(h, p), 9, "charge after drawing");
        h.assertTrue(loose.getDeltaMovement().x < -0.05, "item not drawn in: " + loose.getDeltaMovement());

        BlockPos chest = new BlockPos(3, 1, 2);
        h.setBlock(chest, Blocks.CHEST);
        h.getBlockEntity(chest, ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIAMOND, 3));
        p.setShiftKeyDown(true);
        h.assertValueEqual(use(h, p), 7, "charge after emptying");
        h.assertTrue(h.getBlockEntity(chest, ChestBlockEntity.class).isEmpty(), "chest not emptied");
        h.assertItemEntityPresent(Items.DIAMOND);
        h.succeed();
    }

    /* A cow 6 blocks east, untouched until there is gravel to fire, then all but killed by 100 kJ */
    private static void gravelGun(GameTestHelper h) {
        Cow cow = h.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(7, 1, 2));
        Listener p = holding(h, TorsionItems.GRAVEL_GUN.get(), 100, new BlockPos(1, 1, 2), -90, 10);
        h.assertValueEqual(use(h, p), 100, "charge after firing without gravel");
        h.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "cow health without gravel");
        p.getInventory().add(new ItemStack(Items.GRAVEL, 2));
        h.assertValueEqual(use(h, p), 100 - GravelGunItem.cost(100), "charge after a shot");
        h.assertTrue(cow.isAlive() && cow.getHealth() < 1, "cow health after a 9.6 shot: " + cow.getHealth());
        h.assertValueEqual(p.getInventory().countItem(Items.GRAVEL), 1, "gravel left");
        h.succeed();
    }

    private static void gravelDamage(GameTestHelper h) {
        h.assertValueEqual(GravelGunItem.damage(0), 0F, "damage spent");
        h.assertValueEqual(GravelGunItem.damage(1), 1F, "damage at 1 kJ");
        h.assertTrue(Math.abs(GravelGunItem.damage(100) - 9.564F) < 0.01, "damage at 100 kJ");
        h.assertTrue(Math.abs(GravelGunItem.damage(4096) - 29.30F) < 0.05, "damage at 4096 kJ");
        h.assertTrue(GravelGunItem.damage(TensionCoilItem.MAX_CHARGE) > 2000, "damage at a full spring");
        h.assertValueEqual(GravelGunItem.cost(1), 1, "cost at 1 kJ");
        h.assertValueEqual(GravelGunItem.cost(4096), 12, "cost at 4096 kJ");
        h.succeed();
    }

    /* Diamond armour would take most of a 9.6 shot; the zombie loses all of it */
    private static void gravelArmour(GameTestHelper h) {
        Zombie z = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(5, 1, 2));
        z.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        z.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        z.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.DIAMOND_LEGGINGS));
        z.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.DIAMOND_BOOTS));
        Listener p = holding(h, TorsionItems.GRAVEL_GUN.get(), 100, new BlockPos(1, 1, 2), -90, 10);
        p.getInventory().add(new ItemStack(Items.GRAVEL));
        use(h, p);
        float left = z.getMaxHealth() - GravelGunItem.damage(100);
        h.assertTrue(Math.abs(z.getHealth() - left) < 0.01, "zombie health " + z.getHealth() + ", not " + left);
        h.succeed();
    }

    private static void launcherCharges(GameTestHelper h) {
        Listener p = holding(h, TorsionItems.FIREBALL_LAUNCHER.get(), 10, new BlockPos(1, 1, 2), -90, 0);
        ItemStack launcher = p.getMainHandItem();
        h.assertValueEqual(launcher.use(h.getLevel(), p, InteractionHand.MAIN_HAND), InteractionResult.FAIL,
                "drawing without fire charges");
        p.getInventory().add(new ItemStack(Items.FIRE_CHARGE));
        h.assertValueEqual(launcher.use(h.getLevel(), p, InteractionHand.MAIN_HAND), InteractionResult.CONSUME,
                "drawing with a fire charge");
        h.assertTrue(p.isUsingItem(), "launcher drawn");
        h.succeed();
    }

    /* Held 2 seconds, a fireball of power 5 flies east for 2 kJ */
    private static void launcher(GameTestHelper h) {
        h.assertValueEqual(FireballLauncherItem.power(0.05F), 0, "power of a flick");
        h.assertValueEqual(FireballLauncherItem.power(0.1F), 1, "power at 0.1 s");
        h.assertValueEqual(FireballLauncherItem.power(2), 5, "power at 2 s");
        h.assertValueEqual(FireballLauncherItem.power(9), 8, "power at 9 s");
        Listener p = holding(h, TorsionItems.FIREBALL_LAUNCHER.get(), 10, new BlockPos(1, 1, 2), -90, 0);
        p.getInventory().add(new ItemStack(Items.FIRE_CHARGE));
        ItemStack launcher = p.getMainHandItem();
        launcher.releaseUsing(h.getLevel(), p, launcher.getUseDuration(p) - 40);
        h.assertValueEqual(TensionCoilItem.charge(launcher), 8, "charge after a power 5 shot");
        List<LargeFireball> balls = h.getLevel().getEntitiesOfClass(LargeFireball.class,
                new AABB(h.absolutePos(BlockPos.ZERO)).inflate(16));
        h.assertValueEqual(balls.size(), 1, "fireballs");
        LargeFireball ball = balls.getFirst();
        ball.discard();
        h.assertTrue(ball.getDeltaMovement().x > 0.19, "fireball heading east: " + ball.getDeltaMovement());
        h.succeed();
    }

    /* Two planks make sticks in its grid, which stays open on the move and empties back on close */
    @SuppressWarnings("removal")
    /* Nine water sources, x 2 to 4 and z 1 to 3, walled in; the pump looks down over the wall at the middle */
    private static Listener pool(GameTestHelper h, int charge) {
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(1, 1, 0), new BlockPos(5, 1, 4))) {
            h.setBlock(q.immutable(), Blocks.STONE);
        }
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(2, 1, 1), new BlockPos(4, 1, 3))) {
            h.setBlock(q.immutable(), Blocks.WATER);
        }
        return holding(h, TorsionItems.HAND_PUMP.get(), charge, new BlockPos(0, 1, 2), -90, 14);
    }

    private static void pumpPool(GameTestHelper h) {
        Listener p = pool(h, 20);
        ItemStack pump = p.getMainHandItem();
        pump.enchant(h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.AQUA_AFFINITY), 1);
        h.assertValueEqual(use(h, p), 11, "charge after nine sources");
        for (BlockPos q : BlockPos.betweenClosed(new BlockPos(2, 1, 1), new BlockPos(4, 1, 3))) {
            h.assertBlockPresent(Blocks.AIR, q.immutable());
        }
        h.assertTrue(HandPumpItem.held(pump).is(Fluids.WATER), "pump holds water");
        h.assertValueEqual(HandPumpItem.held(pump).getAmount(), 9000, "mB in the pump");
        h.succeed();
    }

    /* One source without Aqua Affinity; tank work costs nothing, setting a source down a kJ */
    private static void pumpTank(GameTestHelper h) {
        Listener p = pool(h, 20);
        ItemStack pump = p.getMainHandItem();
        h.assertValueEqual(use(h, p), 19, "charge after a source");
        h.assertBlockPresent(Blocks.WATER, new BlockPos(2, 1, 1));
        BlockPos tank = new BlockPos(7, 1, 2);
        h.setBlock(tank, TorsionBlocks.RESERVOIR.get());
        pump.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(
                h.absoluteVec(new Vec3(7.5, 2, 2.5)), Direction.UP, h.absolutePos(tank), false)));
        ReservoirBlockEntity r = h.getBlockEntity(tank, ReservoirBlockEntity.class);
        h.assertValueEqual(r.amount(), 1000, "mB poured into the reservoir");
        h.assertTrue(HandPumpItem.held(pump).isEmpty(), "pump not emptied");

        p.setShiftKeyDown(true);
        use(h, p);
        p.setShiftKeyDown(false);
        h.assertTrue(HandPumpItem.placing(pump), "pump not set to put liquid out");
        pump.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(
                h.absoluteVec(new Vec3(7.5, 2, 2.5)), Direction.UP, h.absolutePos(tank), false)));
        h.assertValueEqual(r.amount(), 0, "mB left in the reservoir");
        BlockPos floor = new BlockPos(7, 1, 4);
        h.setBlock(floor, Blocks.STONE);
        pump.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(
                h.absoluteVec(new Vec3(7.5, 2, 4.5)), Direction.UP, h.absolutePos(floor), false)));
        h.assertValueEqual(TensionCoilItem.charge(pump), 18, "charge after setting a source down");
        h.assertTrue(h.getBlockState(floor.above()).getFluidState().isSource(), "no source set down");
        h.assertTrue(HandPumpItem.held(pump).isEmpty(), "pump not emptied onto the floor");
        h.succeed();
    }

    private static void push(GameTestHelper h, Listener p, BlockPos pos) {
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(
                h.absoluteVec(Vec3.atCenterOf(pos).add(-0.5, 0, 0)), Direction.WEST, h.absolutePos(pos), false)));
    }

    /*
     * Stone at x 2 pushed to 3 for a kJ; then stone, stone, obsidian from x 3 pushed on, 2 + 8 kJ for the two
     * behind the one used on and 2 for the space they move into
     */
    private static void piston(GameTestHelper h) {
        Listener p = holding(h, TorsionItems.HANDHELD_PISTON.get(), 20, new BlockPos(0, 1, 2), -90, 0);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        push(h, p, new BlockPos(2, 1, 2));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2));
        h.assertBlockPresent(Blocks.STONE, new BlockPos(3, 1, 2));
        h.assertValueEqual(TensionCoilItem.charge(p.getMainHandItem()), 19, "charge after a block");

        h.setBlock(new BlockPos(4, 1, 2), Blocks.STONE);
        h.setBlock(new BlockPos(5, 1, 2), Blocks.OBSIDIAN);
        p.setShiftKeyDown(true);
        push(h, p, new BlockPos(3, 1, 2));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 2));
        h.assertBlockPresent(Blocks.STONE, new BlockPos(4, 1, 2));
        h.assertBlockPresent(Blocks.STONE, new BlockPos(5, 1, 2));
        h.assertBlockPresent(Blocks.OBSIDIAN, new BlockPos(6, 1, 2));
        h.assertValueEqual(TensionCoilItem.charge(p.getMainHandItem()), 7, "charge after a line");
        h.succeed();
    }

    /* A chest at the end of the line, then bedrock, then a spring too weak for the line */
    private static void pistonBlocked(GameTestHelper h) {
        Listener p = holding(h, TorsionItems.HANDHELD_PISTON.get(), 20, new BlockPos(0, 1, 2), -90, 0);
        p.setShiftKeyDown(true);
        h.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        h.setBlock(new BlockPos(3, 1, 2), Blocks.STONE);
        h.setBlock(new BlockPos(4, 1, 2), Blocks.CHEST);
        push(h, p, new BlockPos(2, 1, 2));
        h.setBlock(new BlockPos(4, 1, 2), Blocks.BEDROCK);
        push(h, p, new BlockPos(2, 1, 2));
        h.setBlock(new BlockPos(4, 1, 2), Blocks.AIR);
        TensionCoilItem.setCharge(p.getMainHandItem(), 3);
        push(h, p, new BlockPos(2, 1, 2));
        h.assertBlockPresent(Blocks.STONE, new BlockPos(2, 1, 2));
        h.assertBlockPresent(Blocks.STONE, new BlockPos(3, 1, 2));
        h.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 2));
        h.assertValueEqual(TensionCoilItem.charge(p.getMainHandItem()), 3, "charge after nothing moved");
        h.succeed();
    }

    private static void ghosts(PatternMenu m, Player p, Item item, int... slots) {
        m.setCarried(new ItemStack(item, 5));
        for (int slot : slots) {
            m.clicked(slot, 0, ContainerInput.PICKUP, p);
        }
    }

    /* Clicks set single ghost items, written into the held pattern with what they make */
    private static void pattern(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.CRAFTING_PATTERN.get()));
        PatternMenu m = new PatternMenu(0, p.getInventory(), InteractionHand.MAIN_HAND);
        ghosts(m, p, Items.OAK_PLANKS, 0, 1, 3, 4);
        h.assertValueEqual(m.getCarried().getCount(), 5, "planks still carried");
        CraftingPattern table = CraftingPattern.of(p.getMainHandItem());
        h.assertTrue(table.result().is(Items.CRAFTING_TABLE), "crafting table taken down: " + table.result());
        h.assertValueEqual(table.items().get(4).getCount(), 1, "planks in a slot");
        m.clickMenuButton(p, 2);
        m.clickMenuButton(p, 4);
        h.assertValueEqual(m.pattern().limit(), 47, "limit after -1 and -16");
        m.clickMenuButton(p, PatternMenu.MODE_BUTTON);
        h.assertValueEqual(m.pattern().mode(), CraftingPattern.Mode.BENCH, "mode");
        h.assertTrue(m.pattern().items().stream().allMatch(ItemStack::isEmpty), "grid wiped by a new mode");
        m.clickMenuButton(p, PatternMenu.MODE_BUTTON);
        ghosts(m, p, TorsionItems.named("bedrock_alloy_ingot"), 0, 1, 2, 3, 4, 5, 7);
        h.assertTrue(m.pattern().result().is(TorsionItems.named("bedrock_drill_bit")),
                "foundry pattern ignores the heat: " + m.pattern().result());
        p.setShiftKeyDown(true);
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertValueEqual(CraftingPattern.of(p.getMainHandItem()), CraftingPattern.BLANK, "wiped pattern");
        h.succeed();
    }

    private static void handCrafter(GameTestHelper h) {
        Player p = h.makeMockServerPlayerInLevel();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.HAND_CRAFTER.get()));
        p.getMainHandItem().use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertTrue(p.containerMenu instanceof CraftingMenu, "grid open: " + p.containerMenu);
        AbstractContainerMenu grid = p.containerMenu;
        grid.getSlot(1).set(new ItemStack(Items.OAK_PLANKS));
        grid.getSlot(4).set(new ItemStack(Items.OAK_PLANKS));
        h.assertValueEqual(grid.getSlot(0).getItem().getCount(), 4, "sticks offered");
        p.teleportTo(p.getX() + 64, p.getY(), p.getZ());
        h.assertTrue(grid.stillValid(p), "grid open 64 blocks on");
        p.closeContainer();
        h.assertValueEqual(p.getInventory().countItem(Items.OAK_PLANKS), 2, "planks back in the inventory");
        h.succeed();
    }
}
