/*
 * In-world tests of the machines that work on the world round them
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import com.mojang.authlib.GameProfile;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.farming.DefoliatorBlockEntity;
import dev.execant.torsion.farming.FanBlock;
import dev.execant.torsion.farming.FertilizerBlockEntity;
import dev.execant.torsion.farming.HydratorBlockEntity;
import dev.execant.torsion.farming.SprinklerBlockEntity;
import dev.execant.torsion.farming.WoodcutterBlock;
import dev.execant.torsion.farming.WoodcutterBlockEntity;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.world.AerosolizerBlockEntity;
import dev.execant.torsion.world.AreaIgniterBlockEntity;
import dev.execant.torsion.world.AutoBreederBlockEntity;
import dev.execant.torsion.world.BaitBoxBlockEntity;
import dev.execant.torsion.world.BeamMirrorBlock;
import dev.execant.torsion.world.BeamMirrorBlockEntity;
import dev.execant.torsion.world.ChunkLoaderBlockEntity;
import dev.execant.torsion.world.FloodlightBlock;
import dev.execant.torsion.world.FloodlightBlockEntity;
import dev.execant.torsion.world.LampBlockEntity;
import dev.execant.torsion.world.LightBridgeBlock;
import dev.execant.torsion.world.LightBridgeBlockEntity;
import dev.execant.torsion.world.SpawnerControllerBlockEntity;
import dev.execant.torsion.world.TerraformerBlockEntity;
import dev.execant.torsion.world.WeatherControllerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.bee.Bee;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.TicketStorage;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class WorldTests {
    static final int MAX_TICKS = 300;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("fan_blows_items_downwind", WorldTests::blows),
            Map.entry("fan_tears_up_grass", WorldTests::grass),
            Map.entry("fan_harvests_ripe_wheat_and_replants_it", WorldTests::wheat),
            Map.entry("fan_needs_power", WorldTests::still),
            Map.entry("sprinkler_wets_farmland_and_puts_out_fire", WorldTests::sprinkles),
            Map.entry("sprinkler_needs_water", WorldTests::dry),
            Map.entry("lawn_sprinkler_soaks_farmland_round_it", WorldTests::lawn),
            Map.entry("hydrator_soaks_farmland_on_its_level", WorldTests::hydrates),
            Map.entry("fertilizer_grows_crops_and_spends_meal", WorldTests::fertilizes),
            Map.entry("fertilizer_needs_meal", WorldTests::unfed),
            Map.entry("fertilizer_reaches_further_with_power", WorldTests::fertilizerPower),
            Map.entry("woodcutter_fells_the_tree_and_replants_it", WorldTests::fells),
            Map.entry("woodcutter_fills_the_chest_below", WorldTests::stores),
            Map.entry("woodcutter_needs_power", WorldTests::blunt),
            Map.entry("woodcutter_replants_from_nothing_with_infinity", WorldTests::fellsInfinite),
            Map.entry("defoliator_kills_leaves_round_it", WorldTests::defoliates),
            Map.entry("defoliator_needs_poison", WorldTests::harmless),
            Map.entry("defoliator_pours_poison_potions_into_its_tank", WorldTests::pours),
            Map.entry("aerosolizer_mists_its_potion_over_the_room", WorldTests::mists),
            Map.entry("aerosolizer_strengthens_a_potion_held_twice", WorldTests::doubled),
            Map.entry("aerosolizer_keeps_three_doses_of_a_long_potion", WorldTests::doses),
            Map.entry("mob_harvester_kills_a_husk_over_it", WorldTests::harvests),
            Map.entry("mob_harvester_spares_villagers", WorldTests::spares),
            Map.entry("mob_harvester_needs_power", WorldTests::idle),
            Map.entry("mob_harvester_takes_all_a_mob_wears_with_infinity", WorldTests::harvestsAll),
            Map.entry("auto_breeder_feeds_two_cows_so_they_breed", WorldTests::breeds),
            Map.entry("auto_breeder_calls_a_cow_from_across_the_bench", WorldTests::calls),
            Map.entry("auto_breeder_gives_canola_husks_to_a_chicken", WorldTests::husks),
            Map.entry("auto_breeder_keeps_wheat_from_a_pig", WorldTests::picky),
            Map.entry("bait_box_draws_a_pig_with_carrots", WorldTests::lures),
            Map.entry("bait_box_makes_a_husk_drop_its_sword", WorldTests::disarms),
            Map.entry("bait_box_hatches_an_egg_by_a_fire", WorldTests::hatches),
            Map.entry("spawner_controller_takes_over_the_countdown", WorldTests::countdown),
            Map.entry("spawner_controller_silences_its_spawner", WorldTests::silences),
            Map.entry("spawner_controller_spawns_bees_that_stay", WorldTests::spawns),
            Map.entry("area_igniter_heats_on_coal_until_a_pig_burns", WorldTests::ignites),
            Map.entry("area_igniter_burns_lava_and_keeps_the_bucket", WorldTests::lava),
            Map.entry("area_igniter_stays_cold_without_fuel", WorldTests::cold),
            Map.entry("floodlight_lights_up_to_a_wall", WorldTests::floodlight),
            Map.entry("floodlight_lens_spreads_a_cone", WorldTests::cone),
            Map.entry("floodlight_goes_out_when_stopped", WorldTests::lightsOut),
            Map.entry("light_bridge_spans_to_a_wall", WorldTests::bridge),
            Map.entry("light_bridge_lays_one_block_that_holds_a_pig", WorldTests::shortBridge),
            Map.entry("light_bridge_needs_light_on_top", WorldTests::darkBridge),
            Map.entry("beam_mirror_lights_the_way_to_a_wall", WorldTests::beamMirror),
            Map.entry("beam_mirror_burns_a_helmeted_zombie_but_not_a_husk", WorldTests::sunburn),
            Map.entry("beam_mirror_needs_open_sky", WorldTests::shadedMirror),
            Map.entry("weather_controller_seeds_thunder_and_clears_the_sky", WorldTests::weather),
            Map.entry("chunk_loader_holds_its_chunk_at_two_million_rad_s", WorldTests::chunkLoader),
            Map.entry("lamp_lights_its_reach_until_the_coil_runs_down", WorldTests::lamp),
            Map.entry("lamp_stays_dark_on_a_redstone_signal", WorldTests::lampOff),
            Map.entry("block_entities_save_clear_of_vanilla_keys", WorldTests::savedKeys));

    /* Built on the quarry: a wolf running off needs more room than the bench gives */
    static final Map<String, Consumer<GameTestHelper>> QUARRY = Map.of(
            "bait_box_drives_off_a_wolf_with_gravel", WorldTests::scares);

    /* Biome changes reach well past the bench, so these run in a batch of their own */
    static final Map<String, Consumer<GameTestHelper>> TERRAFORM = Map.of(
            "terraformer_turns_plains_to_forest", WorldTests::terraforms,
            "terraformer_waits_for_a_redstone_signal", WorldTests::terraformerIdle,
            "tile_selector_chooses_the_terraformers_columns", WorldTests::selects);

    /* The fan at (1, 1, 2) blowing east, its engine to its west */
    private static final BlockPos FAN = new BlockPos(1, 1, 2);

    private WorldTests() {
    }

    private static void fan(GameTestHelper h, boolean powered) {
        h.setBlock(FAN, TorsionBlocks.FAN.get().defaultBlockState().setValue(FanBlock.FACING, Direction.EAST));
        if (powered) {
            ProcessingTests.engine(h, FAN.west());
        }
    }

    private static ItemEntity loose(GameTestHelper h) {
        Vec3 at = h.absoluteVec(new Vec3(3.5, 1.1, 2.5));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE), 0, 0, 0);
        e.setPickUpDelay(1000);
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static void blows(GameTestHelper h) {
        fan(h, true);
        ItemEntity e = loose(h);
        double from = e.getX();
        h.succeedWhen(() -> {
            h.assertTrue(e.getX() > from + 2, "cobblestone still near the fan");
            LogisticsTests.halt(h, FAN);
        });
    }

    private static void still(GameTestHelper h) {
        fan(h, false);
        ItemEntity e = loose(h);
        double from = e.getX();
        h.runAfterDelay(40, () -> {
            h.assertTrue(Math.abs(e.getX() - from) < 0.1, "cobblestone moved without power");
            h.succeed();
        });
    }

    /* Three rows of five ahead of the fan, on the ground it stands on */
    private static void field(GameTestHelper h, Runnable each, BlockPos.MutableBlockPos at) {
        for (int x = 2; x <= 6; x++) {
            for (int z = 1; z <= 3; z++) {
                at.set(x, 1, z);
                each.run();
            }
        }
    }

    private static int count(GameTestHelper h, Predicate<BlockPos> p) {
        int n = 0;
        for (int x = 2; x <= 6; x++) {
            for (int z = 1; z <= 3; z++) {
                n += p.test(new BlockPos(x, 1, z)) ? 1 : 0;
            }
        }
        return n;
    }

    private static void grass(GameTestHelper h) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        field(h, () -> {
            h.setBlock(at.below(), Blocks.GRASS_BLOCK);
            h.setBlock(at, Blocks.SHORT_GRASS);
        }, at);
        fan(h, true);
        h.succeedWhen(() -> {
            h.assertTrue(count(h, p -> h.getBlockState(p).isAir()) > 0, "no grass torn up");
            LogisticsTests.halt(h, FAN);
        });
    }

    private static void wheat(GameTestHelper h) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        field(h, () -> {
            h.setBlock(at.below(), Blocks.FARMLAND);
            h.setBlock(at, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        }, at);
        fan(h, true);
        h.succeedWhen(() -> {
            h.assertTrue(count(h, p -> h.getBlockState(p).is(Blocks.WHEAT)
                    && !((CropBlock) Blocks.WHEAT).isMaxAge(h.getBlockState(p))) > 0, "no wheat harvested");
            h.assertValueEqual(count(h, p -> !h.getBlockState(p).is(Blocks.WHEAT)), 0, "wheat not replanted");
            h.assertFalse(h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(FAN)).inflate(40),
                    e -> e.getItem().is(Items.WHEAT)).isEmpty(), "no wheat dropped");
            LogisticsTests.halt(h, FAN);
        });
    }

    /* A sprinkler at (2, 3, 2) under a pipe, dry farmland and a fire on the ground below */
    /* Wheat on the dry farmland, or a random tick can turn it to dirt before the spray reaches it */
    private static SprinklerBlockEntity sprinkler(GameTestHelper h, boolean fed) {
        h.setBlock(new BlockPos(4, 0, 3), Blocks.FARMLAND);
        h.setBlock(new BlockPos(4, 1, 3), Blocks.WHEAT);
        h.setBlock(new BlockPos(1, 0, 1), Blocks.NETHERRACK);
        h.setBlock(new BlockPos(1, 1, 1), Blocks.FIRE);
        h.setBlock(new BlockPos(2, 3, 2), TorsionBlocks.SPRINKLER.get());
        h.setBlock(new BlockPos(2, 4, 2), TorsionBlocks.PIPE.get());
        if (fed) {
            FluidPipeBlockEntity pipe = h.getBlockEntity(new BlockPos(2, 4, 2), FluidPipeBlockEntity.class);
            h.onEachTick(() -> pipe.fill(Fluids.WATER, 100));
        }
        return h.getBlockEntity(new BlockPos(2, 3, 2), SprinklerBlockEntity.class);
    }

    private static void sprinkles(GameTestHelper h) {
        sprinkler(h, true);
        h.succeedWhen(() -> {
            h.assertBlockProperty(new BlockPos(4, 0, 3), FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE);
            h.assertBlockNotPresent(Blocks.FIRE, new BlockPos(1, 1, 1));
        });
    }

    private static void dry(GameTestHelper h) {
        SprinklerBlockEntity be = sprinkler(h, false);
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(be.water(), 0, "water");
            h.assertBlockProperty(new BlockPos(4, 0, 3), FarmlandBlock.MOISTURE, 0);
            h.succeed();
        });
    }

    /* On a pipe at (2, 1, 2) in the middle of a dry patch of farmland five across */
    private static void lawn(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
            }
        }
        h.setBlock(new BlockPos(2, 1, 2), TorsionBlocks.PIPE.get());
        h.setBlock(new BlockPos(2, 2, 2), TorsionBlocks.LAWN_SPRINKLER.get());
        FluidPipeBlockEntity pipe = h.getBlockEntity(new BlockPos(2, 1, 2), FluidPipeBlockEntity.class);
        h.onEachTick(() -> pipe.fill(Fluids.WATER, 100));
        h.succeedWhen(() -> {
            int wet = 0;
            for (int x = 0; x <= 4; x++) {
                for (int z = 0; z <= 4; z++) {
                    BlockPos p = new BlockPos(x, 0, z);
                    if (h.getBlockState(p).is(Blocks.FARMLAND)
                            && h.getBlockState(p).getValue(FarmlandBlock.MOISTURE) == FarmlandBlock.MAX_MOISTURE) {
                        wet++;
                    }
                }
            }
            h.assertTrue(wet >= 5, "only " + wet + " of the farmland soaked");
        });
    }

    /* At (2, 0, 2) in dry farmland five across, sown so it keeps, with water poured in from above */
    private static void hydrates(GameTestHelper h) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                h.setBlock(new BlockPos(x, 0, z), Blocks.FARMLAND);
                h.setBlock(new BlockPos(x, 1, z), Blocks.WHEAT);
            }
        }
        h.setBlock(new BlockPos(2, 0, 2), TorsionBlocks.HYDRATOR.get());
        HydratorBlockEntity be = h.getBlockEntity(new BlockPos(2, 0, 2), HydratorBlockEntity.class);
        h.setBlock(new BlockPos(2, 1, 2), TorsionBlocks.PIPE.get());
        FluidPipeBlockEntity pipe = h.getBlockEntity(new BlockPos(2, 1, 2), FluidPipeBlockEntity.class);
        h.onEachTick(() -> pipe.fill(Fluids.WATER, 100));
        /* Spots are drawn at random; a third of the draws land in this patch */
        h.succeedWhen(() -> {
            int wet = 0;
            for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 4, 0, 4)) {
                BlockState s = h.getBlockState(p);
                if (s.is(Blocks.FARMLAND) && s.getValue(FarmlandBlock.MOISTURE) == FarmlandBlock.MAX_MOISTURE) {
                    wet++;
                }
            }
            h.assertTrue(wet >= 4, "only " + wet + " farmland soaked");
            h.assertTrue(be.water() > 0, "no water taken in");
        });
    }

    /*
     * At (2, 2, 2) on bevel gears turned from the west by a DC engine, a reach of 4, among young wheat on wet
     * farmland
     */
    private static FertilizerBlockEntity fertilizer(GameTestHelper h, boolean meal) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                if (z != 2 || x > 2) {
                    h.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND.defaultBlockState()
                            .setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE));
                    h.setBlock(new BlockPos(x, 2, z), Blocks.WHEAT);
                }
            }
        }
        h.setBlock(new BlockPos(0, 1, 2), Blocks.REDSTONE_BLOCK);
        h.setBlock(new BlockPos(1, 1, 2), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(new BlockPos(2, 1, 2), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        h.setBlock(new BlockPos(2, 2, 2), TorsionBlocks.FERTILIZER.get());
        FertilizerBlockEntity be = h.getBlockEntity(new BlockPos(2, 2, 2), FertilizerBlockEntity.class);
        be.water(1000);
        if (meal) {
            be.setItem(0, new ItemStack(Items.BONE_MEAL, 64));
        }
        return be;
    }

    private static int ages(GameTestHelper h) {
        int n = 0;
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                BlockState s = h.getBlockState(new BlockPos(x, 2, z));
                n += s.is(Blocks.WHEAT) ? s.getValue(CropBlock.AGE) : 0;
            }
        }
        return n;
    }

    private static void fertilizes(GameTestHelper h) {
        FertilizerBlockEntity be = fertilizer(h, true);
        h.succeedWhen(() -> {
            h.assertTrue(ages(h) >= 10, "wheat grown only " + ages(h) + " stages");
            h.assertTrue(be.water() < 1000, "no water spent");
        });
    }

    /* Power III on it, once running, reaches three blocks further */
    private static void fertilizerPower(GameTestHelper h) {
        FertilizerBlockEntity be = fertilizer(h, true);
        int[] base = new int[1];
        h.startSequence()
                .thenWaitUntil(() -> h.assertTrue(be.range() > 0, "no range"))
                .thenExecute(() -> {
                    base[0] = be.range();
                    DefenceTests.enchant(h, new BlockPos(2, 2, 2), Enchantments.POWER, 3);
                })
                .thenWaitUntil(() -> h.assertValueEqual(be.range(), base[0] + 3, "range with Power III"))
                .thenSucceed();
    }

    private static void unfed(GameTestHelper h) {
        FertilizerBlockEntity be = fertilizer(h, false);
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(be.water(), 1000, "water");
            h.succeed();
        });
    }

    /*
     * The woodcutter at (1, 1, 2) with its saw to the east and its engine to the west, an oak east of it: a
     * trunk four high on dirt and a crown of leaves round its top two logs and over it
     */
    private static WoodcutterBlockEntity woodcutter(GameTestHelper h, boolean powered) {
        h.setBlock(new BlockPos(2, 0, 2), Blocks.DIRT);
        for (int y = 1; y <= 4; y++) {
            h.setBlock(new BlockPos(2, y, 2), Blocks.OAK_LOG);
        }
        for (int y = 3; y <= 5; y++) {
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    int d = Math.abs(x - 2) + Math.abs(z - 2) + (y == 5 && (x != 2 || z != 2) ? 1 : 0);
                    if ((x != 2 || z != 2 || y == 5) && !(x == 1 && z == 2 && y < 5)) {
                        h.setBlock(new BlockPos(x, y, z), Blocks.OAK_LEAVES.defaultBlockState()
                                .setValue(LeavesBlock.DISTANCE, Math.max(1, d)));
                    }
                }
            }
        }
        h.setBlock(new BlockPos(1, 1, 2), TorsionBlocks.WOODCUTTER.get().defaultBlockState()
                .setValue(WoodcutterBlock.FACING, Direction.WEST));
        WoodcutterBlockEntity be = h.getBlockEntity(new BlockPos(1, 1, 2), WoodcutterBlockEntity.class);
        be.setSaplings(new ItemStack(Items.OAK_SAPLING, 4));
        if (powered) {
            ProcessingTests.engine(h, new BlockPos(0, 1, 2));
        }
        return be;
    }

    private static void felled(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(1, 2, 1), new BlockPos(3, 5, 3))) {
            BlockState s = h.getBlockState(p);
            h.assertFalse(s.is(Blocks.OAK_LOG) || s.is(Blocks.OAK_LEAVES), "tree left at " + p.toShortString());
        }
    }

    private static void fells(GameTestHelper h) {
        woodcutter(h, true);
        h.succeedWhen(() -> {
            felled(h);
            h.assertBlockPresent(Blocks.OAK_SAPLING, new BlockPos(2, 1, 2));
            h.assertFalse(h.getEntities(EntityTypes.ITEM, new BlockPos(2, 1, 2), 3).stream()
                    .noneMatch(e -> e.getItem().is(Items.OAK_LOG)), "no logs dropped");
        });
    }

    /* With Infinity it plants a sapling it never had, and keeps none of those the leaves drop */
    private static void fellsInfinite(GameTestHelper h) {
        WoodcutterBlockEntity be = woodcutter(h, true);
        be.setSaplings(ItemStack.EMPTY);
        DefenceTests.enchant(h, new BlockPos(1, 1, 2), Enchantments.INFINITY, 1);
        h.succeedWhen(() -> {
            felled(h);
            h.assertBlockPresent(Blocks.OAK_SAPLING, new BlockPos(2, 1, 2));
            h.assertTrue(be.saplings().isEmpty(), "saplings kept: " + be.saplings());
        });
    }

    private static void stores(GameTestHelper h) {
        woodcutter(h, true);
        h.setBlock(new BlockPos(1, 0, 2), Blocks.CHEST);
        h.succeedWhen(() -> {
            felled(h);
            ChestBlockEntity chest = h.getBlockEntity(new BlockPos(1, 0, 2), ChestBlockEntity.class);
            int logs = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                logs += chest.getItem(i).is(Items.OAK_LOG) ? chest.getItem(i).getCount() : 0;
            }
            h.assertValueEqual(logs, 4, "logs in the chest");
        });
    }

    private static void blunt(GameTestHelper h) {
        woodcutter(h, false);
        h.runAfterDelay(60, () -> {
            h.assertBlockPresent(Blocks.OAK_LOG, new BlockPos(2, 4, 2));
            h.assertBlockPresent(Blocks.OAK_LEAVES, new BlockPos(2, 5, 2));
            h.succeed();
        });
    }

    /* At (2, 2, 2), on bevel gears turned through a gearbox overdriving an engine 16 times: a reach of 32 */
    private static final BlockPos DEFOLIATOR = new BlockPos(2, 2, 2);

    /* Under a slab of kept leaves five by five and three deep */
    /* A gearbox facing east that speeds its shaft up sixteenfold */
    private static void overdrive(GameTestHelper h, BlockPos pos, ShaftMaterial m) {
        h.setBlock(pos, TorsionBlocks.GEARBOXES.get(m).get().defaultBlockState()
                .setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack ratio = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
        ratio.set(TorsionComponents.RATIO, 16);
        h.getBlockEntity(pos, GearboxBlockEntity.class).applyComponentsFromItemStack(ratio);
        BlockPos box = h.absolutePos(pos);
        TorsionBlocks.GEARBOXES.get(m).get().switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
    }

    private static DefoliatorBlockEntity defoliator(GameTestHelper h) {
        ProcessingTests.engine(h, new BlockPos(0, 1, 2));
        overdrive(h, new BlockPos(1, 1, 2), ShaftMaterial.STEEL);
        h.setBlock(new BlockPos(2, 1, 2), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        h.setBlock(DEFOLIATOR, TorsionBlocks.DEFOLIATOR.get());
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 3, 0), new BlockPos(4, 5, 4))) {
            h.setBlock(p, Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
        return h.getBlockEntity(DEFOLIATOR, DefoliatorBlockEntity.class);
    }

    private static int leaves(GameTestHelper h) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 3, 0), new BlockPos(4, 5, 4))) {
            n += h.getBlockState(p).is(Blocks.OAK_LEAVES) ? 1 : 0;
        }
        return n;
    }

    private static void defoliates(GameTestHelper h) {
        DefoliatorBlockEntity be = defoliator(h);
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.NORTH).insert(FluidResource.of(TorsionFluids.POISON.source().get()), 1000, tx);
            tx.commit();
        }
        h.succeedWhen(() -> {
            h.assertTrue(leaves(h) <= 70, "only " + (75 - leaves(h)) + " leaves killed");
            h.assertTrue(be.poison() < 1000, "no poison spent");
            LogisticsTests.halt(h, DEFOLIATOR);
        });
    }

    private static void harmless(GameTestHelper h) {
        defoliator(h);
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(leaves(h), 75, "leaves");
            LogisticsTests.halt(h, DEFOLIATOR);
            h.succeed();
        });
    }

    private static void pours(GameTestHelper h) {
        h.setBlock(DEFOLIATOR, TorsionBlocks.DEFOLIATOR.get());
        DefoliatorBlockEntity be = h.getBlockEntity(DEFOLIATOR, DefoliatorBlockEntity.class);
        Runnable potion = () -> be.setItem(DefoliatorBlockEntity.POTION,
                PotionContents.createItemStack(Items.POTION, Potions.POISON));
        potion.run();
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(be.poison(), DefoliatorBlockEntity.PER_POTION, "poison"))
                .thenExecute(potion)
                .thenWaitUntil(() -> {
                    h.assertValueEqual(be.poison(), 2 * DefoliatorBlockEntity.PER_POTION, "poison");
                    h.assertValueEqual(be.getItem(DefoliatorBlockEntity.BOTTLES).getCount(), 2, "bottles");
                    h.assertTrue(be.getItem(DefoliatorBlockEntity.POTION).isEmpty(), "potion left");
                })
                .thenSucceed();
    }

    /* At (2, 1, 2) with its engine to the west, and a pig that does not move at (4, 1, 2) */
    private static final BlockPos AEROSOLIZER = new BlockPos(2, 1, 2);

    @SafeVarargs
    private static Pig aerosolizer(GameTestHelper h, Holder<Potion>... potions) {
        ProcessingTests.engine(h, AEROSOLIZER.west());
        h.setBlock(AEROSOLIZER, TorsionBlocks.AEROSOLIZER.get());
        AerosolizerBlockEntity be = h.getBlockEntity(AEROSOLIZER, AerosolizerBlockEntity.class);
        for (int i = 0; i < potions.length; i++) {
            be.setItem(i, PotionContents.createItemStack(Items.POTION, potions[i]));
        }
        return h.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(4, 1, 2));
    }

    private static void mists(GameTestHelper h) {
        Pig pig = aerosolizer(h, Potions.SWIFTNESS);
        h.succeedWhen(() -> {
            MobEffectInstance e = pig.getEffect(MobEffects.SPEED);
            h.assertTrue(e != null && e.getAmplifier() == 0, "pig not quickened");
            LogisticsTests.halt(h, AEROSOLIZER);
        });
    }

    private static void doubled(GameTestHelper h) {
        Pig pig = aerosolizer(h, Potions.SWIFTNESS, Potions.SWIFTNESS);
        h.succeedWhen(() -> {
            MobEffectInstance e = pig.getEffect(MobEffects.SPEED);
            h.assertTrue(e != null && e.getAmplifier() == 1, "pig not quickened twice over");
            LogisticsTests.halt(h, AEROSOLIZER);
        });
    }

    private static void doses(GameTestHelper h) {
        h.setBlock(AEROSOLIZER, TorsionBlocks.AEROSOLIZER.get());
        AerosolizerBlockEntity be = h.getBlockEntity(AEROSOLIZER, AerosolizerBlockEntity.class);
        be.setItem(0, PotionContents.createItemStack(Items.POTION, Potions.LONG_SWIFTNESS));
        be.setItem(1, PotionContents.createItemStack(Items.POTION, Potions.SWIFTNESS));
        h.succeedWhen(() -> {
            h.assertValueEqual(be.doses(0), 3, "doses of the long potion");
            h.assertValueEqual(be.doses(1), 1, "doses of the plain one");
            h.assertTrue(be.getItem(0).is(Items.GLASS_BOTTLE), "bottle not left");
        });
    }

    /* Set in the floor so that a villager stands clear of the bench's top, its engine to the west */
    private static final BlockPos HARVESTER = new BlockPos(2, 0, 2);

    private static <T extends Mob> T harvester(GameTestHelper h, boolean powered, EntityType<T> type) {
        if (powered) {
            ProcessingTests.engine(h, HARVESTER.west());
        }
        h.setBlock(HARVESTER, TorsionBlocks.MOB_HARVESTER.get());
        return h.spawnWithNoFreeWill(type, HARVESTER.above());
    }

    private static void harvests(GameTestHelper h) {
        Husk husk = harvester(h, true, EntityTypes.HUSK);
        h.succeedWhen(() -> {
            h.assertFalse(husk.isAlive(), "husk still alive");
            h.assertFalse(h.getLevel().getEntitiesOfClass(ExperienceOrb.class,
                    new AABB(h.absolutePos(HARVESTER)).inflate(4)).isEmpty(), "no experience, so not a player's kill");
            LogisticsTests.halt(h, HARVESTER);
        });
    }

    /* A husk's sword and helmet, which it drops one time in twelve, always come with Infinity */
    private static void harvestsAll(GameTestHelper h) {
        Husk husk = harvester(h, true, EntityTypes.HUSK);
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        DefenceTests.enchant(h, HARVESTER, Enchantments.INFINITY, 1);
        h.succeedWhen(() -> {
            h.assertFalse(husk.isAlive(), "husk still alive");
            h.assertItemEntityPresent(Items.IRON_SWORD, HARVESTER.above(), 3);
            h.assertItemEntityPresent(Items.IRON_HELMET, HARVESTER.above(), 3);
            LogisticsTests.halt(h, HARVESTER);
        });
    }

    private static void spares(GameTestHelper h) {
        Villager villager = harvester(h, true, EntityTypes.VILLAGER);
        h.runAfterDelay(120, () -> {
            h.assertTrue(villager.isAlive() && villager.getHealth() == villager.getMaxHealth(), "villager hurt");
            LogisticsTests.halt(h, HARVESTER);
            h.succeed();
        });
    }

    private static void idle(GameTestHelper h) {
        Husk husk = harvester(h, false, EntityTypes.HUSK);
        h.runAfterDelay(60, () -> {
            h.assertTrue(husk.getHealth() == husk.getMaxHealth(), "husk hurt without power");
            h.succeed();
        });
    }

    /* At (2, 1, 2) over bevel gears turned from the west by an engine sunk in the floor */
    private static final BlockPos BREEDER = new BlockPos(2, 1, 2);

    private static AutoBreederBlockEntity breeder(GameTestHelper h, ItemStack feed) {
        ProcessingTests.engine(h, BREEDER.below().west());
        h.setBlock(BREEDER.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        h.setBlock(BREEDER, TorsionBlocks.AUTO_BREEDER.get());
        AutoBreederBlockEntity be = h.getBlockEntity(BREEDER, AutoBreederBlockEntity.class);
        be.setItem(0, feed);
        return be;
    }

    private static void breeds(GameTestHelper h) {
        AutoBreederBlockEntity be = breeder(h, new ItemStack(Items.WHEAT, 64));
        h.spawn(EntityTypes.COW, new BlockPos(3, 1, 2));
        h.spawn(EntityTypes.COW, new BlockPos(2, 1, 3));
        h.succeedWhen(() -> {
            h.assertTrue(h.getEntities(EntityTypes.COW).stream().anyMatch(Cow::isBaby), "no calf");
            h.assertValueEqual(be.getItem(0).getCount(), 62, "wheat left");
            LogisticsTests.halt(h, BREEDER);
        });
    }

    private static void calls(GameTestHelper h) {
        AutoBreederBlockEntity be = breeder(h, new ItemStack(Items.WHEAT, 64));
        Cow cow = h.spawn(EntityTypes.COW, new BlockPos(6, 1, 4));
        h.succeedWhen(() -> {
            h.assertTrue(cow.isInLove(), "cow not fed");
            h.assertValueEqual(be.getItem(0).getCount(), 63, "wheat left");
            LogisticsTests.halt(h, BREEDER);
        });
    }

    private static void husks(GameTestHelper h) {
        breeder(h, new ItemStack(TorsionItems.CANOLA_HUSKS.get(), 8));
        Chicken chicken = h.spawnWithNoFreeWill(EntityTypes.CHICKEN, new BlockPos(3, 1, 2));
        h.succeedWhen(() -> {
            h.assertTrue(chicken.isInLove(), "chicken not fed");
            LogisticsTests.halt(h, BREEDER);
        });
    }

    private static void picky(GameTestHelper h) {
        AutoBreederBlockEntity be = breeder(h, new ItemStack(Items.WHEAT, 64));
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(3, 1, 2));
        h.runAfterDelay(60, () -> {
            h.assertFalse(pig.isInLove(), "pig fed wheat");
            h.assertValueEqual(be.getItem(0).getCount(), 64, "wheat left");
            LogisticsTests.halt(h, BREEDER);
            h.succeed();
        });
    }

    /* At (2, 1, 2), its engine to the west */
    private static final BlockPos BAIT_BOX = new BlockPos(2, 1, 2);

    private static void baitBox(GameTestHelper h, ItemStack lure) {
        ProcessingTests.engine(h, BAIT_BOX.west());
        h.setBlock(BAIT_BOX, TorsionBlocks.BAIT_BOX.get());
        h.getBlockEntity(BAIT_BOX, BaitBoxBlockEntity.class).setItem(0, lure);
    }

    private static double fromBox(GameTestHelper h, Mob mob) {
        return mob.position().distanceTo(Vec3.atCenterOf(h.absolutePos(BAIT_BOX)));
    }

    private static void lures(GameTestHelper h) {
        baitBox(h, new ItemStack(Items.CARROT));
        Pig pig = h.spawn(EntityTypes.PIG, new BlockPos(6, 1, 4));
        h.succeedWhen(() -> {
            h.assertTrue(fromBox(h, pig) < 2, "pig not drawn in");
            LogisticsTests.halt(h, BAIT_BOX);
        });
    }

    private static void scares(GameTestHelper h) {
        baitBox(h, new ItemStack(Items.GRAVEL));
        /* Without goals of its own, which would keep turning it back to wander by the box */
        Wolf wolf = h.spawnWithNoFreeWill(EntityTypes.WOLF, new BlockPos(3, 1, 2));
        h.succeedWhen(() -> {
            h.assertTrue(fromBox(h, wolf) > 5, "wolf stayed");
            LogisticsTests.halt(h, BAIT_BOX);
        });
    }

    private static void disarms(GameTestHelper h) {
        baitBox(h, PotionContents.createItemStack(Items.POTION, Potions.HEALING));
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(4, 1, 2));
        husk.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        h.succeedWhen(() -> {
            h.assertTrue(husk.getMainHandItem().isEmpty(), "husk still armed");
            h.assertItemEntityPresent(Items.IRON_SWORD);
            LogisticsTests.halt(h, BAIT_BOX);
        });
    }

    private static void hatches(GameTestHelper h) {
        baitBox(h, new ItemStack(Items.EGG, 4));
        h.setBlock(BAIT_BOX.south().below(), Blocks.NETHERRACK);
        h.setBlock(BAIT_BOX.south(), Blocks.FIRE);
        h.succeedWhen(() -> {
            h.assertEntityPresent(EntityTypes.CHICKEN);
            h.assertValueEqual(h.getBlockEntity(BAIT_BOX, BaitBoxBlockEntity.class).getItem(0).getCount(), 3,
                    "eggs left");
            LogisticsTests.halt(h, BAIT_BOX);
        });
    }

    /* A pig spawner at (3, 1, 2) driven from the west, its controller on top */
    private static final BlockPos SPAWNER = new BlockPos(3, 1, 2);

    private static SpawnerControllerBlockEntity controller(GameTestHelper h, int gearboxes) {
        ProcessingTests.engine(h, SPAWNER.west(gearboxes + 1));
        for (int i = 1; i <= gearboxes; i++) {
            overdrive(h, SPAWNER.west(i), ShaftMaterial.STEEL);
        }
        h.setBlock(SPAWNER, Blocks.SPAWNER);
        h.getBlockEntity(SPAWNER, SpawnerBlockEntity.class).setEntityId(EntityTypes.PIG, h.getLevel().getRandom());
        h.setBlock(SPAWNER.above(), TorsionBlocks.SPAWNER_CONTROLLER.get());
        return h.getBlockEntity(SPAWNER.above(), SpawnerControllerBlockEntity.class);
    }

    private static BaseSpawner spawner(GameTestHelper h) {
        return h.getBlockEntity(SPAWNER, SpawnerBlockEntity.class).getSpawner();
    }

    /* At 1024 rad/s the delay can be no shorter than 400 ticks, so the 20 asked for is not kept */
    private static void countdown(GameTestHelper h) {
        controller(h, 0).setDelay(20);
        h.succeedWhen(() -> {
            int left = spawner(h).spawnDelay;
            h.assertTrue(left > 20 && left <= 401, "countdown " + left);
        });
    }

    private static void silences(GameTestHelper h) {
        SpawnerControllerBlockEntity be = controller(h, 0);
        be.toggle();
        h.succeedWhen(() -> {
            h.assertTrue(be.input().power() >= 131072, "not driven");
            h.assertValueEqual(spawner(h).spawnDelay, 5, "countdown held at");
        });
    }

    /* An overdrive brings the delay down to 240 ticks; bees have no rules on where they may spawn */
    private static void spawns(GameTestHelper h) {
        controller(h, 1).setDelay(1);
        h.getBlockEntity(SPAWNER, SpawnerBlockEntity.class).setEntityId(EntityTypes.BEE, h.getLevel().getRandom());
        /* Many of a cycle's random spots are in blocks; a dozen tries make one bee sure in the one cycle */
        spawner(h).spawnCount = 12;
        h.succeedWhen(() -> {
            List<Bee> bees = h.getEntities(EntityTypes.BEE);
            h.assertFalse(bees.isEmpty(), "no bee");
            h.assertTrue(bees.stream().allMatch(Bee::isPersistenceRequired), "bee would despawn");
            h.setBlock(SPAWNER.above(), Blocks.AIR);
        });
    }

    /* At (2, 1, 2), its engine to the west; each test ends as soon as anything might catch fire */
    private static final BlockPos IGNITER = new BlockPos(2, 1, 2);

    private static AreaIgniterBlockEntity igniter(GameTestHelper h, ItemStack fuel) {
        ProcessingTests.engine(h, IGNITER.west());
        h.setBlock(IGNITER, TorsionBlocks.AREA_IGNITER.get());
        AreaIgniterBlockEntity be = h.getBlockEntity(IGNITER, AreaIgniterBlockEntity.class);
        be.setItem(0, fuel);
        return be;
    }

    private static void ignites(GameTestHelper h) {
        AreaIgniterBlockEntity be = igniter(h, new ItemStack(Items.COAL, 16));
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, new BlockPos(5, 1, 3));
        h.succeedWhen(() -> {
            h.assertTrue(pig.isOnFire(), "pig not burning at " + be.temperature() + " C");
            LogisticsTests.halt(h, IGNITER);
            h.assertTrue(be.temperature() >= 280, "too cold to scorch");
            h.assertTrue(be.getItem(0).getCount() < 16, "no coal burnt");
        });
    }

    private static void lava(GameTestHelper h) {
        AreaIgniterBlockEntity be = igniter(h, new ItemStack(Items.LAVA_BUCKET));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).is(Items.BUCKET), "bucket not kept");
            LogisticsTests.halt(h, IGNITER);
            h.assertTrue(be.temperature() >= 290, "only " + be.temperature() + " C");
        });
    }

    private static void cold(GameTestHelper h) {
        AreaIgniterBlockEntity be = igniter(h, ItemStack.EMPTY);
        h.runAfterDelay(100, () -> {
            h.assertTrue(be.temperature() < 50, "heated to " + be.temperature() + " C");
            h.assertValueEqual(be.signal(), 15, "comparator without fuel");
            LogisticsTests.halt(h, IGNITER);
            h.succeed();
        });
    }

    /*
     * At (1, 1, 2) facing east along the bench, its engine to the west, a wall six out keeping its light in
     * the bench; taking the floodlight away at the end puts out what it lit
     */
    private static final BlockPos FLOODLIGHT = new BlockPos(1, 1, 2);

    private static FloodlightBlockEntity floodlight(GameTestHelper h, boolean beam) {
        h.setBlock(FLOODLIGHT, TorsionBlocks.FLOODLIGHT.get().defaultBlockState()
                .setValue(FloodlightBlock.FACING, Direction.EAST));
        ProcessingTests.engine(h, FLOODLIGHT.west());
        h.setBlock(FLOODLIGHT.east(6), Blocks.STONE);
        FloodlightBlockEntity be = h.getBlockEntity(FLOODLIGHT, FloodlightBlockEntity.class);
        if (beam) {
            be.toggleBeam();
        }
        return be;
    }

    private static boolean lit(GameTestHelper h, BlockPos p) {
        BlockState s = h.getBlockState(p);
        return s.is(Blocks.LIGHT) || s.is(TorsionBlocks.LIGHT_BEAM.get());
    }

    /* A wall four blocks out stops it: three lit, the wall and past it dark */
    private static void floodlight(GameTestHelper h) {
        floodlight(h, false);
        h.setBlock(FLOODLIGHT.east(4), Blocks.STONE);
        h.succeedWhen(() -> {
            for (int i = 1; i <= 3; i++) {
                h.assertTrue(lit(h, FLOODLIGHT.east(i)), "dark at " + i);
            }
            h.assertBlockPresent(Blocks.STONE, FLOODLIGHT.east(4));
            h.assertFalse(lit(h, FLOODLIGHT.east(5)), "lit past the wall");
            h.assertFalse(lit(h, FLOODLIGHT.east(2).north()), "lit beside the line");
            h.assertFalse(lit(h, FLOODLIGHT.west().north()), "lit behind");
            LogisticsTests.halt(h, FLOODLIGHT);
        });
    }

    /* Four out, the cone is two blocks wide each way */
    private static void cone(GameTestHelper h) {
        FloodlightBlockEntity be = floodlight(h, true);
        be.fitLens();
        h.succeedWhen(() -> {
            h.assertTrue(lit(h, FLOODLIGHT.east(4).north(2).above()), "cone edge dark");
            h.assertBlockPresent(TorsionBlocks.LIGHT_BEAM.get(), FLOODLIGHT.east(1));
            h.assertFalse(lit(h, FLOODLIGHT.east(1).north()), "first block should be a single beam");
            LogisticsTests.halt(h, FLOODLIGHT);
        });
    }

    private static void lightsOut(GameTestHelper h) {
        floodlight(h, false);
        h.runAfterDelay(20, () -> {
            h.assertTrue(lit(h, FLOODLIGHT.east(3)), "never lit");
            LogisticsTests.halt(h, FLOODLIGHT.west());
            h.runAfterDelay(20, () -> {
                h.assertFalse(lit(h, FLOODLIGHT.east(3)), "still lit with no power");
                LogisticsTests.halt(h, FLOODLIGHT);
                h.succeed();
            });
        });
    }

    /*
     * At (2, 1, 2) facing east, a wall five out; driven from the west, by a gas turbine for the full span with
     * its intake open inside the bench
     */
    private static final BlockPos BRIDGE = new BlockPos(2, 1, 2);

    /* The test world keeps its clock from run to run, so a test that needs daylight sets it */
    /* Midday under a clear sky, whatever weather an earlier test left */
    private static void noon(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(),
                "time set noon");
        clearSky(h);
    }

    /* Rain only eases off a little each tick, so whatever was left over would still count as rain */
    private static void clearSky(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        level.getServer().setWeatherParameters(6000, 0, false, false);
        level.setRainLevel(0);
        level.setThunderLevel(0);
    }

    private static LightBridgeBlockEntity bridge(GameTestHelper h, boolean turbine) {
        noon(h);
        h.setBlock(BRIDGE, TorsionBlocks.LIGHT_BRIDGE.get().defaultBlockState()
                .setValue(LightBridgeBlock.FACING, Direction.EAST));
        h.setBlock(BRIDGE.east(5), Blocks.STONE);
        if (turbine) {
            h.setBlock(BRIDGE.west(), TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
            h.getBlockEntity(BRIDGE.west(), EngineBlockEntity.class).use(
                    new ItemStack(TorsionFluids.JET_FUEL.bucket().get()), h.makeMockPlayer(GameType.SURVIVAL),
                    InteractionHand.MAIN_HAND);
        } else {
            ProcessingTests.engine(h, BRIDGE.west());
        }
        return h.getBlockEntity(BRIDGE, LightBridgeBlockEntity.class);
    }

    private static void bridge(GameTestHelper h) {
        LightBridgeBlockEntity be = bridge(h, true);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.extent(), 4, "deck length");
            for (int i = 1; i <= 4; i++) {
                h.assertBlockPresent(TorsionBlocks.LIGHT_DECK.get(), BRIDGE.east(i));
            }
            LogisticsTests.halt(h, BRIDGE);
            h.assertBlockNotPresent(TorsionBlocks.LIGHT_DECK.get(), BRIDGE.east(3));
            LogisticsTests.halt(h, BRIDGE.west());
        });
    }

    /* 256 kW, a 128th of the full span's power, lays a single block, over a hole a pig does not fall into */
    private static void shortBridge(GameTestHelper h) {
        LightBridgeBlockEntity be = bridge(h, false);
        h.setBlock(BRIDGE.east().below(), Blocks.AIR);
        h.startSequence()
                .thenWaitUntil(() -> h.assertBlockPresent(TorsionBlocks.LIGHT_DECK.get(), BRIDGE.east()))
                .thenExecute(() -> h.spawnWithNoFreeWill(EntityTypes.PIG, BRIDGE.east().above()))
                .thenExecuteAfter(40, () -> {
                    h.assertValueEqual(be.extent(), 1, "deck length");
                    h.assertBlockNotPresent(TorsionBlocks.LIGHT_DECK.get(), BRIDGE.east(2));
                    Pig pig = h.findOneEntity(EntityTypes.PIG);
                    h.assertTrue(pig.onGround() && pig.getY() > h.absolutePos(BRIDGE).getY(),
                            "pig not on the deck at " + pig.position());
                    LogisticsTests.halt(h, BRIDGE);
                    LogisticsTests.halt(h, BRIDGE.west());
                })
                .thenSucceed();
    }

    private static void darkBridge(GameTestHelper h) {
        LightBridgeBlockEntity be = bridge(h, false);
        h.setBlock(BRIDGE.above(), Blocks.STONE);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.extent(), 0, "deck laid in the dark");
            h.assertBlockNotPresent(TorsionBlocks.LIGHT_DECK.get(), BRIDGE.east());
            LogisticsTests.halt(h, BRIDGE.west());
            h.succeed();
        });
    }

    /* At (1, 1, 2) facing east under the open sky of a test's noon, a wall five out */
    private static final BlockPos MIRROR = new BlockPos(1, 1, 2);

    private static BeamMirrorBlockEntity beamMirror(GameTestHelper h, boolean shaded) {
        noon(h);
        h.setBlock(MIRROR, TorsionBlocks.BEAM_MIRROR.get().defaultBlockState()
                .setValue(BeamMirrorBlock.FACING, Direction.EAST));
        h.setBlock(MIRROR.east(5), Blocks.STONE);
        if (shaded) {
            h.setBlock(MIRROR.above(), Blocks.STONE);
        }
        return h.getBlockEntity(MIRROR, BeamMirrorBlockEntity.class);
    }

    private static void beamMirror(GameTestHelper h) {
        BeamMirrorBlockEntity be = beamMirror(h, false);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.range(), 5, "range to the wall");
            for (int i = 1; i <= 4; i++) {
                h.assertBlockPresent(Blocks.LIGHT, MIRROR.east(i));
            }
            h.assertBlockNotPresent(Blocks.LIGHT, MIRROR.east(6));
            LogisticsTests.halt(h, MIRROR);
            h.assertBlockNotPresent(Blocks.LIGHT, MIRROR.east(2));
        });
    }

    /* A helmet keeps the sun off a zombie but not the mirror's beam; husks do not burn in daylight */
    private static void sunburn(GameTestHelper h) {
        beamMirror(h, false);
        Zombie zombie = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MIRROR.east(2));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.LEATHER_HELMET));
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, MIRROR.east(4));
        h.succeedWhen(() -> {
            h.assertTrue(zombie.isOnFire(), "zombie not burning");
            h.assertFalse(husk.isOnFire(), "husk burning");
            LogisticsTests.halt(h, MIRROR);
        });
    }

    /* The sky is read from its light, which under load can lag the stone put over the mirror */
    private static void shadedMirror(GameTestHelper h) {
        BeamMirrorBlockEntity be = beamMirror(h, true);
        h.succeedWhen(() -> {
            h.assertTrue(h.getTick() >= 20, "too soon");
            h.assertTrue(h.getLevel().getBrightness(LightLayer.SKY, h.absolutePos(MIRROR.above())) < 15,
                    "sky light not yet shut out");
            h.assertValueEqual(be.range(), 0, "range in shade");
            h.assertBlockNotPresent(Blocks.LIGHT, MIRROR.east());
        });
    }

    /* At (2, 1, 2) over bevel gears turned from the west by an engine sunk in the floor */
    private static final BlockPos WEATHER = new BlockPos(2, 1, 2);

    /* A fresh controller each step, so no step waits out the last one's rest */
    private static WeatherControllerBlockEntity controller(GameTestHelper h) {
        return h.getBlockEntity(WEATHER, WeatherControllerBlockEntity.class);
    }

    private static WeatherControllerBlockEntity weatherController(GameTestHelper h, ItemStack... charges) {
        h.setBlock(WEATHER, Blocks.AIR);
        h.setBlock(WEATHER, TorsionBlocks.WEATHER_CONTROLLER.get());
        WeatherControllerBlockEntity be = h.getBlockEntity(WEATHER, WeatherControllerBlockEntity.class);
        for (int i = 0; i < charges.length; i++) {
            be.setItem(i, charges[i]);
        }
        return be;
    }

    /*
     * Weather is the whole world's, so the steps share one test: none under a roof, rain from iodide, thunder
     * with redstone, then sawdust clears it all and leaves the sky as other tests expect it
     */
    private static void weather(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        clearSky(h);
        ProcessingTests.engine(h, WEATHER.below().west());
        h.setBlock(WEATHER.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        h.setBlock(WEATHER.above(), Blocks.STONE);
        h.startSequence()
                /* Sky light catches up with the roof a little later; until then the controller would see the sky */
                .thenWaitUntil(() -> h.assertFalse(level.canSeeSky(h.absolutePos(WEATHER.above())), "roof still lit"))
                .thenExecute(() -> weatherController(h, new ItemStack(TorsionItems.SILVER_IODIDE.get())))
                .thenExecuteAfter(40, () -> {
                    h.assertFalse(level.isRaining(), "rain under a roof");
                    h.assertValueEqual(controller(h).getItem(0).getCount(), 1, "iodide fired under a roof");
                    h.setBlock(WEATHER.above(), Blocks.AIR);
                })
                .thenWaitUntil(() -> h.assertTrue(level.isRaining(), "no rain"))
                .thenExecute(() -> {
                    h.assertFalse(level.isThundering(), "thunder from iodide alone");
                    h.assertTrue(controller(h).getItem(0).isEmpty(), "iodide not fired");
                    weatherController(h, new ItemStack(TorsionItems.SILVER_IODIDE.get()),
                            new ItemStack(Items.REDSTONE));
                })
                .thenWaitUntil(() -> h.assertTrue(level.isThundering(), "no thunder"))
                .thenExecute(() -> weatherController(h, new ItemStack(TorsionItems.SAWDUST.get())))
                .thenWaitUntil(() -> h.assertFalse(level.isRaining(), "still raining"))
                .thenExecute(() -> {
                    h.assertFalse(level.isThundering(), "still thundering");
                    LogisticsTests.halt(h, WEATHER.below().west());
                })
                .thenSucceed();
    }

    private static boolean forced(GameTestHelper h, BlockPos pos) {
        long chunk = ChunkPos.containing(h.absolutePos(pos)).pack();
        TicketStorage tickets = h.getLevel().getDataStorage().get(TicketStorage.TYPE);
        return tickets != null && tickets.getTickets(chunk).stream()
                .anyMatch(t -> t.getType() == NeoForgeMod.BLOCK_TICKET.value());
    }

    /*
     * A microturbine at (1, 1, 2) through a diamond gearbox at 16:1 gives 2^21 rad/s at 1 Nm, just the
     * loader's minimum, which buys it no chunks round its own
     */
    private static void chunkLoader(GameTestHelper h) {
        BlockPos pos = new BlockPos(3, 2, 2);
        EngineBlockEntity engine = EngineTests.engine(h, new BlockPos(1, 1, 2), TorsionBlocks.MICROTURBINE.get());
        EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        EngineTests.spunUp(h, engine);
        BlockPos box = new BlockPos(2, 1, 2);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.DIAMOND).get();
        h.setBlock(box, block.defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.DIAMOND).get());
        stack.set(TorsionComponents.RATIO, 16);
        stack.set(TorsionComponents.LUBRICANT, 1000);
        h.getBlockEntity(box, GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
        block.switchMode(h.getLevel(), h.absolutePos(box), h.getBlockState(box));
        TransmissionTests.bevel(h, pos.below(), Direction.WEST, Direction.UP);
        h.setBlock(pos, TorsionBlocks.CHUNK_LOADER.get());
        ChunkLoaderBlockEntity be = h.getBlockEntity(pos, ChunkLoaderBlockEntity.class);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(be.radius(), 0, "radius"))
                .thenExecute(() -> {
                    h.assertTrue(forced(h, pos), "chunk not forced");
                    h.setBlock(pos, Blocks.AIR);
                    h.assertFalse(forced(h, pos), "chunk still forced");
                    h.setBlock(new BlockPos(1, 1, 2), Blocks.AIR);
                })
                .thenSucceed();
    }

    private static final BlockPos LAMP = new BlockPos(3, 1, 2);

    /* A lamp holding a plain coil wound one turn, good for 120 ticks */
    private static LampBlockEntity lamp(GameTestHelper h, int charge) {
        h.setBlock(LAMP, TorsionBlocks.LAMP.get());
        LampBlockEntity be = h.getBlockEntity(LAMP, LampBlockEntity.class);
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, charge);
        be.setItem(0, coil);
        return be;
    }

    private static void lamp(GameTestHelper h) {
        LampBlockEntity be = lamp(h, 1);
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
        h.startSequence()
                .thenWaitUntil(() -> {
                    h.assertTrue(be.lit(), "lamp unlit");
                    h.assertBlockState(LAMP.above(), light);
                    h.assertBlockState(LAMP.east(4), light);
                    h.assertBlockState(LAMP.offset(-2, 0, -2), light);
                    h.assertBlockPresent(Blocks.AIR, LAMP.offset(1, 0, 1));
                })
                .thenWaitUntil(() -> {
                    h.assertFalse(be.lit(), "lamp still lit");
                    h.assertValueEqual(TensionCoilItem.charge(be.getItem(0)), 0, "turns left");
                    h.assertBlockPresent(Blocks.AIR, LAMP.above());
                    h.assertBlockPresent(Blocks.AIR, LAMP.east(4));
                })
                .thenExecute(() -> h.setBlock(LAMP, Blocks.AIR))
                .thenSucceed();
    }

    private static void lampOff(GameTestHelper h) {
        LampBlockEntity be = lamp(h, 5);
        h.setBlock(LAMP.west(), Blocks.REDSTONE_BLOCK);
        h.runAfterDelay(40, () -> {
            h.assertFalse(be.lit(), "lamp lit");
            h.assertBlockPresent(Blocks.AIR, LAMP.above());
            h.assertValueEqual(TensionCoilItem.charge(be.getItem(0)), 5, "turns left");
            h.setBlock(LAMP, Blocks.AIR);
            h.succeed();
        });
    }

    private static final BlockPos TERRAFORMER = new BlockPos(2, 1, 2);

    /* Makes the land round the terraformer plains again, at its height and a little above and below */
    private static void plains(GameTestHelper h) {
        BlockPos c = h.absolutePos(TERRAFORMER);
        Holder<Biome> plains = h.getLevel().registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
        FillBiomeCommand.fill(h.getLevel(), c.offset(-20, -8, -20), c.offset(20, 8, 20), plains);
    }

    /*
     * A terraformer on plains set to make forest, off a gas turbine to its west, with saplings and
     * water; a redstone block beside it if signal
     */
    private static TerraformerBlockEntity terraformer(GameTestHelper h, boolean signal) {
        plains(h);
        EngineBlockEntity engine = EngineTests.engine(h, TERRAFORMER.west(), TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        EngineTests.spunUp(h, engine);
        h.setBlock(TERRAFORMER, TorsionBlocks.TERRAFORMER.get());
        TerraformerBlockEntity be = h.getBlockEntity(TERRAFORMER, TerraformerBlockEntity.class);
        be.setItem(0, new ItemStack(Items.OAK_SAPLING, 8));
        be.setItem(1, new ItemStack(Items.BIRCH_SAPLING, 8));
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.NORTH).insert(FluidResource.of(Fluids.WATER), 1000, tx);
            tx.commit();
        }
        be.aim(Biomes.FOREST);
        if (signal) {
            h.setBlock(TERRAFORMER.south(), Blocks.REDSTONE_BLOCK);
        }
        return be;
    }

    private static void terraforms(GameTestHelper h) {
        TerraformerBlockEntity be = terraformer(h, true);
        h.assertValueEqual(be.target(), Biomes.FOREST, "target");
        BlockPos c = h.absolutePos(TERRAFORMER);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.water(), 990, "water left");
            boolean forest = false;
            for (int x = -16; x <= 16; x += 4) {
                for (int z = -16; z <= 16; z += 4) {
                    BlockPos q = c.offset(x, 0, z);
                    forest |= h.getLevel().getNoiseBiome(QuartPos.fromBlock(q.getX()), QuartPos.fromBlock(q.getY()),
                            QuartPos.fromBlock(q.getZ())).is(Biomes.FOREST);
                }
            }
            h.assertTrue(forest, "no forest round the terraformer");
            h.setBlock(TERRAFORMER.west(), Blocks.AIR);
            plains(h);
        });
    }

    private static void terraformerIdle(GameTestHelper h) {
        TerraformerBlockEntity be = terraformer(h, false);
        h.runAfterDelay(200, () -> {
            h.assertValueEqual(be.water(), 1000, "water left");
            h.setBlock(TERRAFORMER.west(), Blocks.AIR);
            h.succeed();
        });
    }

    private static void select(GameTestHelper h, Player p, BlockPos pos) {
        BlockPos abs = h.absolutePos(pos);
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false)));
    }

    /*
     * Linked, the selector chooses a column, clears it from the terraformer and chooses the one at 8, 8;
     * once the terraformer has a signal it takes no more, and turns that column alone into forest
     */
    private static void selects(GameTestHelper h) {
        TerraformerBlockEntity be = terraformer(h, false);
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_selector"));
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.TILE_SELECTOR.get()));
        BlockPos chosen = TERRAFORMER.offset(8, 0, 8);
        BlockPos other = TERRAFORMER.offset(-8, 0, -8);
        select(h, p, TERRAFORMER);
        select(h, p, other);
        h.assertValueEqual(be.chosen(), 1, "columns chosen");
        p.setShiftKeyDown(true);
        select(h, p, TERRAFORMER);
        p.setShiftKeyDown(false);
        h.assertValueEqual(be.chosen(), 0, "columns chosen after clearing");
        select(h, p, chosen);
        h.setBlock(TERRAFORMER.south(), Blocks.REDSTONE_BLOCK);
        select(h, p, other);
        h.assertValueEqual(be.chosen(), 1, "columns chosen with a signal");
        h.succeedWhen(() -> {
            h.assertValueEqual(be.water(), 990, "water left");
            h.assertTrue(noiseBiome(h, chosen).is(Biomes.FOREST), "chosen column not forest");
            h.assertTrue(noiseBiome(h, other).is(Biomes.PLAINS), "column not chosen changed");
            h.setBlock(TERRAFORMER.west(), Blocks.AIR);
            plains(h);
        });
    }

    private static Holder<Biome> noiseBiome(GameTestHelper h, BlockPos pos) {
        BlockPos q = h.absolutePos(pos);
        return h.getLevel().getNoiseBiome(QuartPos.fromBlock(q.getX()), QuartPos.fromBlock(q.getY()),
                QuartPos.fromBlock(q.getZ()));
    }

    /* Vanilla writes these beside a block entity's own data and reads them back as its own */
    private static void savedKeys(GameTestHelper h) {
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        for (var block : TorsionBlocks.BLOCKS.getEntries()) {
            if (!(block.get() instanceof EntityBlock e)) {
                continue;
            }
            BlockEntity be = e.newBlockEntity(pos, block.get().defaultBlockState());
            if (be == null) {
                continue;
            }
            be.setLevel(h.getLevel());
            CompoundTag tag = be.saveCustomOnly(h.getLevel().registryAccess());
            for (String key : List.of("id", "x", "y", "z", "components")) {
                h.assertFalse(tag.contains(key), block.getId() + " saves " + key);
            }
        }
        h.succeed();
    }

}
