/*
 * In-world tests of the machines that watch, show and guard
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;

import dev.execant.torsion.decor.DisplayBlock;
import dev.execant.torsion.decor.DisplayBlockEntity;
import dev.execant.torsion.decor.FireworkMachineBlockEntity;
import dev.execant.torsion.decor.MusicBoxBlockEntity;
import dev.execant.torsion.decor.MusicNote.Length;
import dev.execant.torsion.decor.MusicNote.Voice;
import dev.execant.torsion.decor.MusicNote;
import dev.execant.torsion.decor.ParticleEmitterBlockEntity;
import dev.execant.torsion.decor.ProjectorBlock;
import dev.execant.torsion.decor.ProjectorBlockEntity;
import dev.execant.torsion.decor.SlideDyeingRecipe;
import dev.execant.torsion.defence.AirGunBlock;
import dev.execant.torsion.defence.AntiAircraftGunBlockEntity;
import dev.execant.torsion.defence.ArrowGunBlock;
import dev.execant.torsion.defence.ArrowGunBlockEntity;
import dev.execant.torsion.defence.DomeBlockEntity;
import dev.execant.torsion.defence.EmpBlockEntity;
import dev.execant.torsion.defence.FlakShot;
import dev.execant.torsion.defence.FlameTurretBlockEntity;
import dev.execant.torsion.defence.FreezeGunBlockEntity;
import dev.execant.torsion.defence.FreezeShot;
import dev.execant.torsion.defence.FrozenEffect;
import dev.execant.torsion.defence.GatlingGunBlockEntity;
import dev.execant.torsion.defence.GatlingRound;
import dev.execant.torsion.defence.HeatRayBlock;
import dev.execant.torsion.defence.HeatRayBlockEntity;
import dev.execant.torsion.defence.LandmineBlockEntity;
import dev.execant.torsion.defence.LaserGunBlockEntity;
import dev.execant.torsion.defence.LaunchCannonBlockEntity;
import dev.execant.torsion.defence.RailgunBlockEntity;
import dev.execant.torsion.defence.RailgunShot;
import dev.execant.torsion.defence.SelfDestructBlockEntity;
import dev.execant.torsion.defence.SonicWeaponBlockEntity;
import dev.execant.torsion.defence.SparedPlayersMenu;
import dev.execant.torsion.defence.VanDeGraaffBlockEntity;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionEffects;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.surveying.CameraBlockEntity;
import dev.execant.torsion.surveying.CaveScannerBlockEntity;
import dev.execant.torsion.surveying.CctvBlock;
import dev.execant.torsion.surveying.CctvBlockEntity;
import dev.execant.torsion.surveying.GprBlock;
import dev.execant.torsion.surveying.GprBlockEntity;
import dev.execant.torsion.surveying.GprMenu;
import dev.execant.torsion.surveying.MobRadarBlockEntity;
import dev.execant.torsion.surveying.PlayerDetectorBlockEntity;
import dev.execant.torsion.surveying.ScreenBlockEntity;
import dev.execant.torsion.surveying.SmokeDetectorBlockEntity;
import dev.execant.torsion.surveying.SpyCamBlockEntity;
import dev.execant.torsion.transmission.BevelGearBlock;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

final class DefenceTests {
    static final int MAX_TICKS = 300;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("smoke_detector_signals_a_fire_nearby", DefenceTests::smokeAlarm),
            Map.entry("smoke_detector_needs_a_wound_coil", DefenceTests::smokeIdle),
            Map.entry("particle_emitter_puffs_off_its_coil", DefenceTests::emits),
            Map.entry("particle_emitter_waits_for_a_signal_when_set_to", DefenceTests::emitsOnSignal),
            Map.entry("mob_radar_reaches_out_with_power", DefenceTests::radar),
            Map.entry("gpr_reaches_out_with_power", DefenceTests::gprReach),
            Map.entry("gpr_slice_moves_across_its_face", DefenceTests::gprMoves),
            Map.entry("cave_scanner_marks_blocks_that_touch_air", DefenceTests::caveMarks),
            Map.entry("cave_scanner_needs_131072_w", DefenceTests::caveNeedsPower),
            Map.entry("cave_scanner_moves_its_scan_the_way_it_is_looked_at", DefenceTests::caveMoves),
            Map.entry("screen_finds_the_camera_whose_dyes_match", DefenceTests::screenFinds),
            Map.entry("screen_calls_its_camera_only_while_it_runs", DefenceTests::screenCallsLive),
            Map.entry("cctv_turns_and_tilts_five_degrees_at_a_time", DefenceTests::cctvAims),
            Map.entry("slide_takes_a_picture_moved_on_by_its_dye", DefenceTests::slideDyed),
            Map.entry("heat_ray_sets_a_pig_alight", DefenceTests::rayBurns),
            Map.entry("heat_ray_melts_stone", DefenceTests::rayMelts),
            Map.entry("heat_ray_bakes_sand_to_glass", DefenceTests::rayBakes),
            Map.entry("heat_ray_lights_tnt", DefenceTests::rayLights),
            Map.entry("heat_ray_stops_at_an_opaque_block", DefenceTests::rayStopped),
            Map.entry("heat_ray_needs_2_mw", DefenceTests::rayWeak),
            Map.entry("laser_gun_burns_a_husk", DefenceTests::laserBurns),
            Map.entry("laser_gun_bakes_sand_to_glass", DefenceTests::laserBakes),
            Map.entry("laser_gun_swings_onto_a_husk", DefenceTests::laserSwings),
            Map.entry("turret_picks_monsters_and_unspared_players", DefenceTests::turretTargets),
            Map.entry("cannon_key_spares_its_owners_friends", DefenceTests::cannonKey),
            Map.entry("cannon_key_shows_its_owner_the_spared", DefenceTests::sparedList),
            Map.entry("gatling_gun_shoots_down_a_husk", DefenceTests::gatlingShoots),
            Map.entry("gatling_gun_feeds_its_belt_into_the_clip", DefenceTests::gatlingFeeds),
            Map.entry("gatling_gun_lodges_rounds_in_a_slime", DefenceTests::gatlingSlime),
            Map.entry("slime_gives_back_a_tenth_of_its_rounds", DefenceTests::slimeRounds),
            Map.entry("freeze_gun_freezes_a_husk_and_what_stands_by_it", DefenceTests::freezes),
            Map.entry("freeze_gun_breaks_ice_into_snowballs", DefenceTests::freezeIce),
            Map.entry("freeze_gun_leaves_the_frozen_be", DefenceTests::freezeSpares),
            Map.entry("freeze_gun_needs_256_nm", DefenceTests::freezeWeak),
            Map.entry("frozen_outlasts_milk_but_not_the_laser", DefenceTests::frozenThaws),
            Map.entry("anti_aircraft_gun_leaves_what_is_on_the_ground", DefenceTests::flakGrounded),
            Map.entry("anti_aircraft_gun_needs_1024_nm", DefenceTests::flakWeak),
            Map.entry("music_box_plays_over_and_over_on_1024_w", DefenceTests::musicLoops),
            Map.entry("music_box_plays_through_once_on_a_redstone_signal", DefenceTests::musicOnce),
            Map.entry("music_box_music_goes_onto_a_disc_and_into_another_box", DefenceTests::musicDisc));

    /* Blasts that would reach the benches beside them, and players put in the level, run alone */
    /* Room for the projector's wall of 7 by 5 */
    static final Map<String, Consumer<GameTestHelper>> QUARRY = Map.of(
            "projector_throws_its_slide_on_a_wall", DefenceTests::projectorThrows,
            "projector_moves_its_slides_on_a_redstone_pulse", DefenceTests::projectorCycles,
            "projector_needs_512_w", DefenceTests::projectorNeedsPower);

    static final Map<String, Consumer<GameTestHelper>> ALONE = Map.ofEntries(
            Map.entry("self_destruct_holds_while_powered", DefenceTests::selfDestructHolds),
            Map.entry("self_destruct_blows_when_its_power_stops", DefenceTests::selfDestructs),
            Map.entry("railgun_fires_a_shell_when_no_round_fits", DefenceTests::railgunShell),
            Map.entry("player_detector_signals_a_player_in_range", DefenceTests::playerSeen),
            Map.entry("player_detector_ignores_a_player_past_its_range", DefenceTests::playerPastRange),
            Map.entry("landmine_goes_off_under_a_pig", DefenceTests::mineTrodOn),
            Map.entry("landmine_goes_off_at_an_arrow", DefenceTests::mineShot),
            Map.entry("landmine_lies_dead_on_a_run_down_coil", DefenceTests::mineDead),
            Map.entry("air_gun_throws_a_pig_down_its_lane", DefenceTests::airGun),
            Map.entry("air_gun_needs_512_nm", DefenceTests::airGunWeak),
            Map.entry("laser_gun_needs_8_mw", DefenceTests::laserWeak),
            Map.entry("gatling_gun_needs_1024_rad_s", DefenceTests::gatlingSlow),
            Map.entry("force_field_stops_arrows_inside_it", DefenceTests::fieldArrow),
            Map.entry("force_field_bursts_snowballs_at_its_rim", DefenceTests::fieldSnowball),
            Map.entry("force_field_sets_off_railgun_rounds_at_its_rim", DefenceTests::fieldRailgun),
            Map.entry("force_field_turns_monsters_away", DefenceTests::fieldZombie),
            Map.entry("force_field_puts_a_stranger_out", DefenceTests::fieldStranger),
            Map.entry("force_field_lets_its_placer_through", DefenceTests::fieldPlacer),
            Map.entry("force_field_is_kept_down_by_a_roof", DefenceTests::fieldRoofed),
            Map.entry("force_field_needs_512_kw", DefenceTests::fieldWeak),
            Map.entry("force_field_takes_protection_from_a_book_and_keeps_it", DefenceTests::fieldEnchanted),
            Map.entry("containment_draws_a_monster_back_in", DefenceTests::containsZombie),
            Map.entry("containment_lets_a_pig_wander", DefenceTests::containsPig),
            Map.entry("arrow_gun_shoots_at_a_creature_in_its_lane", DefenceTests::arrowGunShoots),
            Map.entry("arrow_gun_holds_fire_with_its_lane_empty", DefenceTests::arrowGunIdle),
            Map.entry("arrow_gun_does_not_see_past_a_wall", DefenceTests::arrowGunWalled),
            Map.entry("arrow_gun_keeps_its_arrows_with_infinity", DefenceTests::arrowGunInfinite),
            Map.entry("tnt_cannon_fires_at_its_set_aim", DefenceTests::tntSetAim),
            Map.entry("tnt_cannon_holds_its_aim_to_what_its_drive_allows", DefenceTests::tntCapped),
            Map.entry("tnt_cannon_aims_itself_at_a_point", DefenceTests::tntAimed),
            Map.entry("screwdriver_switches_only_the_tnt_cannon_to_a_point", DefenceTests::cannonSwitched),
            Map.entry("target_designator_sets_cannons_aimed_at_a_point", DefenceTests::designated),
            Map.entry("block_cannon_throws_a_block", DefenceTests::blockThrown),
            Map.entry("block_cannon_holds_a_block_too_heavy_for_its_torque", DefenceTests::blockTooHeavy),
            Map.entry("block_cannon_hands_back_the_bucket", DefenceTests::bucketBack),
            Map.entry("anti_aircraft_gun_bursts_flak_on_a_vex", DefenceTests::flakVex),
            Map.entry("railgun_fires_the_heaviest_round_its_torque_allows", DefenceTests::railgunPicks),
            Map.entry("railgun_needs_4_mw", DefenceTests::railgunWeak),
            Map.entry("railgun_round_strips_a_husk", DefenceTests::railgunStrips),
            Map.entry("railgun_rounds_wear_stone_to_cobblestone", DefenceTests::railgunWearsStone),
            Map.entry("railgun_rounds_break_glass_from_class_2", DefenceTests::railgunGlass),
            Map.entry("flame_turret_lobs_burning_fuel_at_a_husk", DefenceTests::flameLobs),
            Map.entry("flame_turret_leaves_what_is_nearer_than_6_blocks", DefenceTests::flameNear),
            Map.entry("flame_turret_needs_512_rad_s", DefenceTests::flameSlow),
            Map.entry("sonic_weapon_blinds_and_concusses_what_stands_by_it", DefenceTests::sonicBlinds),
            Map.entry("sonic_weapon_is_only_as_loud_as_it_is_set", DefenceTests::sonicQuiet),
            Map.entry("sonic_weapon_shakes_apart_what_stands_by_it_at_262144_nm", DefenceTests::sonicKills),
            Map.entry("sonic_weapon_shakes_silverfish_out_of_stone", DefenceTests::sonicSilverfish),
            Map.entry("van_de_graaff_shocks_the_nearest_mob", DefenceTests::vdgShocks),
            Map.entry("van_de_graaff_spares_a_husk_in_chainmail", DefenceTests::vdgChainmail),
            Map.entry("van_de_graaff_grounds_into_iron_beside_it", DefenceTests::vdgGrounded),
            Map.entry("van_de_graaff_sets_off_tnt_beside_it", DefenceTests::vdgTnt),
            Map.entry("van_de_graaff_blows_up_with_nowhere_to_discharge", DefenceTests::vdgBursts),
            Map.entry("emp_strikes_engines_dead_but_not_wind_engines", DefenceTests::empStrikes),
            Map.entry("emp_takes_its_marks_before_it_goes_off", DefenceTests::empLoads),
            Map.entry("emp_stores_nothing_under_268435456_w", DefenceTests::empWeak),
            Map.entry("firework_machine_makes_up_a_star_from_its_dye", DefenceTests::fireworkMadeUp),
            Map.entry("firework_machine_sends_up_a_star_it_holds", DefenceTests::fireworkHeld),
            Map.entry("firework_machine_needs_4096_rad_s", DefenceTests::fireworkSlow),
            Map.entry("firework_machine_uses_nothing_up_with_infinity", DefenceTests::fireworkInfinite),
            /* Lit, and its screen opens the roof: daylight would reach the tests beside it */
            Map.entry("display_shows_while_its_coil_runs", DefenceTests::displayRuns),
            Map.entry("display_takes_a_book_a_dye_and_glowstone", DefenceTests::displayTakes),
            Map.entry("display_needs_its_screen_space_clear", DefenceTests::displaySpace)
);

    private static final BlockPos SELF_DESTRUCT = new BlockPos(3, 1, 2);

    private DefenceTests() {
    }

    /* A self-destruct off a performance engine to its west */
    private static SelfDestructBlockEntity selfDestruct(GameTestHelper h) {
        ProcessingTests.engine(h, SELF_DESTRUCT.west());
        h.setBlock(SELF_DESTRUCT, TorsionBlocks.SELF_DESTRUCT.get());
        return h.getBlockEntity(SELF_DESTRUCT, SelfDestructBlockEntity.class);
    }

    private static void selfDestructHolds(GameTestHelper h) {
        SelfDestructBlockEntity be = selfDestruct(h);
        h.runAfterDelay(100, () -> {
            h.assertTrue(be.input().power() > 0, "self-destruct never powered");
            h.assertValueEqual(be.blasts(), 0, "blasts");
            h.setBlock(SELF_DESTRUCT, Blocks.AIR);
            h.setBlock(SELF_DESTRUCT.west(), Blocks.AIR);
            h.succeed();
        });
    }

    private static void selfDestructs(GameTestHelper h) {
        SelfDestructBlockEntity be = selfDestruct(h);
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.input().power() > 0, "self-destruct never powered");
            h.setBlock(SELF_DESTRUCT.west(), Blocks.AIR);
        });
        h.runAfterDelay(50, () -> h.assertTrue(be.blasts() > 0, "no blasts after the power stopped"));
        h.succeedWhen(() -> {
            h.assertTrue(be.blasts() > 32, "blasts");
            h.assertBlockNotPresent(TorsionBlocks.SELF_DESTRUCT.get(), SELF_DESTRUCT);
        });
    }

    private static ItemStack coil(int charge) {
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, charge);
        return coil;
    }

    private static final BlockPos SMOKE_DETECTOR = new BlockPos(2, 2, 2);

    /* A smoke detector hung over the floor, fire on netherrack three blocks east of it */
    private static SmokeDetectorBlockEntity smokeDetector(GameTestHelper h, int charge) {
        h.setBlock(SMOKE_DETECTOR.east(3).below(), Blocks.NETHERRACK);
        h.setBlock(SMOKE_DETECTOR.east(3), Blocks.FIRE);
        h.setBlock(SMOKE_DETECTOR, TorsionBlocks.SMOKE_DETECTOR.get());
        SmokeDetectorBlockEntity be = h.getBlockEntity(SMOKE_DETECTOR, SmokeDetectorBlockEntity.class);
        if (charge > 0) {
            be.setItem(0, coil(charge));
        }
        return be;
    }

    private static void smokeAlarm(GameTestHelper h) {
        SmokeDetectorBlockEntity be = smokeDetector(h, 4);
        h.succeedWhen(() -> {
            h.assertTrue(be.alarm(), "no alarm");
            h.assertTrue(h.getLevel().hasNeighborSignal(h.absolutePos(SMOKE_DETECTOR.below())), "no signal");
            h.setBlock(SMOKE_DETECTOR.east(3), Blocks.AIR);
        });
    }

    private static void smokeIdle(GameTestHelper h) {
        SmokeDetectorBlockEntity be = smokeDetector(h, 0);
        be.setItem(0, coil(0));
        h.runAfterDelay(40, () -> {
            h.assertFalse(be.alarm(), "alarm off a run-down coil");
            h.setBlock(SMOKE_DETECTOR.east(3), Blocks.AIR);
            h.succeed();
        });
    }

    private static final BlockPos EMITTER = new BlockPos(2, 1, 2);

    private static ParticleEmitterBlockEntity emitter(GameTestHelper h) {
        h.setBlock(EMITTER, TorsionBlocks.PARTICLE_EMITTER.get());
        ParticleEmitterBlockEntity be = h.getBlockEntity(EMITTER, ParticleEmitterBlockEntity.class);
        be.setItem(0, coil(2));
        return be;
    }

    private static void emits(GameTestHelper h) {
        ParticleEmitterBlockEntity be = emitter(h);
        h.succeedWhen(() -> h.assertTrue(be.emitting(), "not emitting"));
    }

    private static void emitsOnSignal(GameTestHelper h) {
        ParticleEmitterBlockEntity be = emitter(h);
        be.press(ParticleEmitterBlockEntity.REDSTONE);
        h.runAfterDelay(20, () -> {
            h.assertFalse(be.emitting(), "emitting without a signal");
            h.setBlock(EMITTER.east(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.emitting(), "not emitting with a signal");
            h.succeed();
        });
    }

    private static final BlockPos PLAYER_DETECTOR = new BlockPos(3, 2, 2);
    private static final BlockPos VISITOR = new BlockPos(8, 1, 2);

    /* Turned fast from below, so it reacts within a tick */
    private static PlayerDetectorBlockEntity playerDetector(GameTestHelper h) {
        AggregatorTests.turnedUp(h, true, TorsionBlocks.PLAYER_DETECTOR.get());
        return h.getBlockEntity(PLAYER_DETECTOR, PlayerDetectorBlockEntity.class);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer visitor(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 v = h.absoluteVec(Vec3.atBottomCenterOf(VISITOR));
        p.snapTo(v.x, v.y, v.z);
        return p;
    }

    private static void leave(GameTestHelper h, ServerPlayer p) {
        h.getLevel().getServer().getPlayerList().remove(p);
    }

    private static void playerSeen(GameTestHelper h) {
        PlayerDetectorBlockEntity be = playerDetector(h);
        ServerPlayer p = visitor(h);
        h.succeedWhen(() -> {
            h.assertTrue(be.active(), "no player seen");
            h.assertTrue(h.getLevel().hasNeighborSignal(h.absolutePos(PLAYER_DETECTOR.above())), "no signal");
            leave(h, p);
        });
    }

    private static void playerPastRange(GameTestHelper h) {
        PlayerDetectorBlockEntity be = playerDetector(h);
        be.setRange(2);
        ServerPlayer p = visitor(h);
        h.runAfterDelay(100, () -> {
            h.assertTrue(be.range() == 2, "range " + be.range() + ", not 2");
            h.assertFalse(be.active(), "saw a player 5 blocks off with a range of 2");
            leave(h, p);
            h.succeed();
        });
    }

    private static final BlockPos RADAR = new BlockPos(3, 2, 2);

    /* At 262 kW from below it reaches its full 256 blocks, and sees a pig three blocks off */
    private static void radar(GameTestHelper h) {
        AggregatorTests.turnedUp(h, false, TorsionBlocks.MOB_RADAR.get());
        MobRadarBlockEntity be = h.getBlockEntity(RADAR, MobRadarBlockEntity.class);
        Pig pig = h.spawn(EntityTypes.PIG, new BlockPos(3, 1, 5));
        h.assertTrue(be.range() == 0, "reaching out unpowered");
        h.succeedWhen(() -> {
            h.assertTrue(be.range() == MobRadarBlockEntity.MAX_RANGE, "range " + be.range());
            h.assertTrue(MobRadarBlockEntity.seen(h.getLevel(), h.absolutePos(RADAR), be.range())
                    .contains(pig), "pig not seen");
            pig.discard();
        });
    }

    private static final BlockPos LANDMINE = new BlockPos(2, 1, 2);

    /* Buried in the floor with two gunpowder, its coil wound full so it never fails of age */
    private static LandmineBlockEntity landmine(GameTestHelper h, int charge) {
        h.setBlock(LANDMINE, TorsionBlocks.LANDMINE.get());
        LandmineBlockEntity be = h.getBlockEntity(LANDMINE, LandmineBlockEntity.class);
        be.setItem(0, coil(charge));
        be.setItem(LandmineBlockEntity.POWDER, new ItemStack(Items.GUNPOWDER));
        be.setItem(LandmineBlockEntity.POWDER + 1, new ItemStack(Items.GUNPOWDER));
        return be;
    }

    private static void mineTrodOn(GameTestHelper h) {
        landmine(h, TensionCoilItem.MAX_CHARGE);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, LANDMINE.above());
        h.succeedWhen(() -> {
            h.assertBlockNotPresent(TorsionBlocks.LANDMINE.get(), LANDMINE);
            h.assertTrue(pig.isDeadOrDying() || pig.getHealth() < pig.getMaxHealth(), "pig unhurt");
            h.assertTrue(pig.hasEffect(MobEffects.BLINDNESS) || pig.isDeadOrDying(), "pig not blinded");
        });
    }

    private static void mineShot(GameTestHelper h) {
        landmine(h, TensionCoilItem.MAX_CHARGE);
        h.runAfterDelay(10, () -> {
            h.assertBlockPresent(TorsionBlocks.LANDMINE.get(), LANDMINE);
            h.spawn(EntityTypes.ARROW, LANDMINE.east().above());
        });
        h.runAfterDelay(20, () -> {
            h.assertBlockNotPresent(TorsionBlocks.LANDMINE.get(), LANDMINE);
            h.succeed();
        });
    }

    private static void mineDead(GameTestHelper h) {
        landmine(h, 0);
        h.spawnWithNoFreeWill(EntityTypes.PIG, LANDMINE.above());
        h.runAfterDelay(40, () -> {
            h.assertBlockPresent(TorsionBlocks.LANDMINE.get(), LANDMINE);
            h.succeed();
        });
    }

    private static final BlockPos AIR_GUN = new BlockPos(2, 1, 2);

    /*
     * Firing east down the bench, driven from an engine to the west, through a 4:1 gearbox when geared; the
     * bench's east wall stops what it throws
     */
    private static void airGun(GameTestHelper h, boolean geared) {
        ProcessingTests.engine(h, AIR_GUN.west(2));
        if (geared) {
            TransmissionTests.gearbox(h, AIR_GUN.west(), 4, Direction.EAST);
        } else {
            TransmissionTests.shaft(h, AIR_GUN.west(), Direction.EAST);
        }
        h.setBlock(AIR_GUN, TorsionBlocks.AIR_GUN.get().defaultBlockState().setValue(AirGunBlock.FACING,
                Direction.EAST));
    }

    private static void airGun(GameTestHelper h) {
        airGun(h, true);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, AIR_GUN.east());
        double start = pig.getX();
        h.succeedWhen(() -> {
            h.assertTrue(pig.getX() > start + 3, "pig not thrown east");
            pig.discard();
        });
    }

    private static void airGunWeak(GameTestHelper h) {
        airGun(h, false);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, AIR_GUN.east());
        double start = pig.getX();
        h.runAfterDelay(120, () -> {
            h.assertTrue(Math.abs(pig.getX() - start) < 1, "pig thrown on 256 Nm");
            pig.discard();
            h.succeed();
        });
    }

    private static final BlockPos FIELD = new BlockPos(2, 2, 2);
    private static final int FIELD_RADIUS = 6;
    /* Where the rim begins, in blocks from the field's centre */
    private static final double RIM = 4.5;

    /* Over a bevel turned by a gas turbine already up to speed, 64 MW, to its west */
    private static DomeBlockEntity forceField(GameTestHelper h) {
        BlockPos turbine = FIELD.below().west();
        EngineBlockEntity engine = EngineTests.engine(h, turbine, TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(turbine), tag -> tag.putIntArray("output",
                new int[] {EngineType.GAS_TURBINE.torque(), EngineType.GAS_TURBINE.omega()}));
        TransmissionTests.bevel(h, FIELD.below(), Direction.WEST, Direction.UP);
        h.setBlock(FIELD, TorsionBlocks.FORCE_FIELD.get());
        DomeBlockEntity be = h.getBlockEntity(FIELD, DomeBlockEntity.class);
        be.setRange(FIELD_RADIUS);
        return be;
    }

    /* A point d blocks east of the field's centre, relative to the test */
    private static Vec3 east(GameTestHelper h, double d) {
        return h.absoluteVec(Vec3.atCenterOf(FIELD).add(d, 0, 0));
    }

    /* A book of {@code key} at {@code level} used on the machine at {@code at} */
    static void enchant(GameTestHelper h, BlockPos at, ResourceKey<Enchantment> key, int level) {
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_enchanter"));
        MachineEnchantments.useBook(h.getLevel(), h.absolutePos(at), p, book(h, key, level));
    }

    static ItemStack book(GameTestHelper h, ResourceKey<Enchantment> key, int level) {
        Holder<Enchantment> e = h.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        return EnchantmentHelper.createBook(new EnchantmentInstance(e, level));
    }

    /*
     * At 1 MW its field reaches 18 blocks, 34 with Protection II from a book, which is spent; a book of
     * nothing it takes is kept. Broken, it drops itself with the book's enchantment, which placing it
     * again brings back.
     */
    private static void fieldEnchanted(GameTestHelper h) {
        h.setBlock(FIELD, TorsionBlocks.FORCE_FIELD.get());
        DomeBlockEntity be = h.getBlockEntity(FIELD, DomeBlockEntity.class);
        h.assertValueEqual(be.reach(1 << 20), 18, "reach at 1 MW");
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_enchanter"));
        BlockPos at = h.absolutePos(FIELD);
        ItemStack sharp = book(h, Enchantments.SHARPNESS, 3);
        h.assertTrue(MachineEnchantments.useBook(h.getLevel(), at, p, sharp), "sharpness book taken up");
        h.assertFalse(sharp.isEmpty(), "sharpness book spent");
        ItemStack protection = book(h, Enchantments.PROTECTION, 2);
        h.assertTrue(MachineEnchantments.useBook(h.getLevel(), at, p, protection), "protection book taken up");
        h.assertTrue(protection.isEmpty(), "protection book kept");
        h.assertValueEqual(be.reach(1 << 20), 34, "reach with Protection II");
        h.getLevel().destroyBlock(at, true);
        ItemEntity drop = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(2)).getFirst();
        ItemStack field = drop.getItem();
        drop.discard();
        h.assertValueEqual(field.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).size(), 1,
                "enchantments on the dropped field");
        h.setBlock(FIELD, TorsionBlocks.FORCE_FIELD.get());
        DomeBlockEntity again = h.getBlockEntity(FIELD, DomeBlockEntity.class);
        again.applyComponentsFromItemStack(field);
        h.assertValueEqual(again.reach(1 << 20), 34, "reach placed again");
        h.succeed();
    }

    private static void fieldArrow(GameTestHelper h) {
        forceField(h);
        h.runAfterDelay(5, () -> {
            Vec3 v = east(h, 1);
            Arrow arrow = new Arrow(EntityTypes.ARROW, h.getLevel());
            arrow.snapTo(v.x, v.y + 1, v.z);
            arrow.setDeltaMovement(1, 0, 0);
            h.getLevel().addFreshEntity(arrow);
            h.runAfterDelay(5, () -> {
                h.assertTrue(arrow.getX() < v.x + 2, "arrow flew on to " + (arrow.getX() - v.x));
                arrow.discard();
                h.succeed();
            });
        });
    }

    private static void fieldSnowball(GameTestHelper h) {
        forceField(h);
        h.runAfterDelay(5, () -> {
            Vec3 v = east(h, RIM + 0.5);
            Snowball ball = new Snowball(EntityTypes.SNOWBALL, h.getLevel());
            ball.snapTo(v.x, v.y, v.z);
            ball.setNoGravity(true);
            h.getLevel().addFreshEntity(ball);
            h.succeedWhen(() -> h.assertTrue(ball.isRemoved(), "snowball still flying"));
        });
    }

    /* A round held still at the rim strikes there, well before its time runs out, and strips the husk inside */
    private static void fieldRailgun(GameTestHelper h) {
        forceField(h);
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, FIELD.east());
        husk.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
        RailgunShot[] shot = new RailgunShot[1];
        h.startSequence()
                .thenExecuteAfter(5, () -> {
                    shot[0] = new RailgunShot(h.getLevel(), h.absolutePos(LASER), east(h, RIM + 0.5), Vec3.ZERO,
                            null, 0);
                    h.getLevel().addFreshEntity(shot[0]);
                })
                .thenExecuteAfter(10, () -> {
                    h.assertTrue(shot[0].isRemoved(), "round still in flight");
                    h.assertFalse(husk.hasEffect(MobEffects.SPEED), "husk kept its effects");
                })
                .thenSucceed();
    }

    private static void fieldZombie(GameTestHelper h) {
        DomeBlockEntity be = forceField(h);
        Zombie zombie = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, FIELD.east(4).below());
        double start = zombie.getX();
        h.succeedWhen(() -> {
            h.assertValueEqual(be.radius(), FIELD_RADIUS, "field radius");
            h.assertTrue(zombie.getX() > start + 0.5, "zombie not turned away");
            zombie.discard();
        });
    }

    @SuppressWarnings("removal")
    private static ServerPlayer stranger(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        Vec3 v = east(h, FIELD_RADIUS - 1);
        p.snapTo(v.x, v.y - 0.5, v.z);
        return p;
    }

    private static void fieldStranger(GameTestHelper h) {
        forceField(h);
        ServerPlayer p = stranger(h);
        h.succeedWhen(() -> {
            h.assertTrue(p.getDeltaMovement().x > 0.5, "stranger not put out");
            leave(h, p);
        });
    }

    private static void fieldPlacer(GameTestHelper h) {
        DomeBlockEntity be = forceField(h);
        ServerPlayer p = stranger(h);
        TorsionBlocks.FORCE_FIELD.get().setPlacedBy(h.getLevel(), h.absolutePos(FIELD), h.getBlockState(FIELD), p,
                ItemStack.EMPTY);
        h.runAfterDelay(20, () -> {
            h.assertValueEqual(be.radius(), FIELD_RADIUS, "field radius");
            h.assertTrue(p.getDeltaMovement().x < 0.5, "placer put out");
            leave(h, p);
            h.succeed();
        });
    }

    private static void fieldRoofed(GameTestHelper h) {
        DomeBlockEntity be = forceField(h);
        h.setBlock(FIELD.above(FIELD_RADIUS), Blocks.STONE);
        h.runAfterDelay(20, () -> {
            h.assertValueEqual(be.radius(), 0, "roofed field radius");
            h.setBlock(FIELD.above(FIELD_RADIUS), Blocks.GLASS);
        });
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(be.radius(), FIELD_RADIUS, "field radius under glass");
            h.succeed();
        });
    }

    /* The aggregator's rig gives 256 kW, enough to contain but not to fend */
    private static final BlockPos RIG = new BlockPos(3, 2, 2);

    private static void fieldWeak(GameTestHelper h) {
        AggregatorTests.turnedUp(h, false, TorsionBlocks.FORCE_FIELD.get());
        h.runAfterDelay(40, () -> {
            DomeBlockEntity be = h.getBlockEntity(RIG, DomeBlockEntity.class);
            h.assertTrue(be.input().power() > 0, "field unpowered");
            h.assertValueEqual(be.radius(), 0, "field radius on 256 kW");
            h.succeed();
        });
    }

    private static DomeBlockEntity containment(GameTestHelper h) {
        AggregatorTests.turnedUp(h, false, TorsionBlocks.CONTAINMENT.get());
        DomeBlockEntity be = h.getBlockEntity(RIG, DomeBlockEntity.class);
        be.setRange(4);
        return be;
    }

    private static void containsZombie(GameTestHelper h) {
        DomeBlockEntity be = containment(h);
        Zombie zombie = h.spawnWithNoFreeWill(EntityTypes.ZOMBIE, RIG.east(4).below());
        double start = zombie.getX();
        h.succeedWhen(() -> {
            h.assertValueEqual(be.radius(), 4, "containment radius");
            h.assertTrue(zombie.getX() < start - 1, "zombie not drawn in");
            zombie.discard();
        });
    }

    private static void containsPig(GameTestHelper h) {
        DomeBlockEntity be = containment(h);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, RIG.east(4).below());
        double start = pig.getX();
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.radius(), 4, "containment radius");
            h.assertTrue(Math.abs(pig.getX() - start) < 0.5, "pig drawn in");
            pig.discard();
            h.succeed();
        });
    }

    private static final BlockPos ARROW_GUN = new BlockPos(2, 1, 2);
    private static final int ARROWS = 4;

    /* Facing east off a performance engine to its west, with four arrows */
    private static ArrowGunBlockEntity arrowGun(GameTestHelper h) {
        ProcessingTests.engine(h, ARROW_GUN.west());
        h.setBlock(ARROW_GUN, TorsionBlocks.ARROW_GUN.get().defaultBlockState().setValue(ArrowGunBlock.FACING,
                Direction.EAST));
        ArrowGunBlockEntity be = h.getBlockEntity(ARROW_GUN, ArrowGunBlockEntity.class);
        be.setItem(0, new ItemStack(Items.ARROW, ARROWS));
        return be;
    }

    private static void arrowGunShoots(GameTestHelper h) {
        ArrowGunBlockEntity be = arrowGun(h);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, ARROW_GUN.east(3));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).getCount() < ARROWS, "no arrow shot");
            h.assertTrue(pig.isDeadOrDying() || pig.getHealth() < pig.getMaxHealth(), "pig unhurt");
            pig.discard();
        });
    }

    private static void arrowGunInfinite(GameTestHelper h) {
        ArrowGunBlockEntity be = arrowGun(h);
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_enchanter"));
        MachineEnchantments.useBook(h.getLevel(), h.absolutePos(ARROW_GUN), p, book(h, Enchantments.INFINITY, 1));
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, ARROW_GUN.east(3));
        h.succeedWhen(() -> {
            h.assertTrue(pig.isDeadOrDying() || pig.getHealth() < pig.getMaxHealth(), "pig unhurt");
            h.assertValueEqual(be.getItem(0).getCount(), ARROWS, "arrows left");
            pig.discard();
        });
    }

    private static void arrowGunIdle(GameTestHelper h) {
        ArrowGunBlockEntity be = arrowGun(h);
        h.runAfterDelay(60, () -> {
            h.assertTrue(be.input().power() > 0, "arrow gun unpowered");
            h.assertValueEqual(be.getItem(0).getCount(), ARROWS, "arrows left");
            h.succeed();
        });
    }

    private static void arrowGunWalled(GameTestHelper h) {
        ArrowGunBlockEntity be = arrowGun(h);
        h.setBlock(ARROW_GUN.east(2), Blocks.STONE);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, ARROW_GUN.east(3));
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.getItem(0).getCount(), ARROWS, "arrows left");
            pig.discard();
            h.succeed();
        });
    }

    /* On the bench's floor, room above it under the ceiling, a performance engine to its west */
    private static final BlockPos CANNON = new BlockPos(3, 1, 2);
    /* Long enough for the engine to come up to its full 256 Nm at 1024 rad/s */
    private static final int SPOOL = 40;

    private static LaunchCannonBlockEntity cannon(GameTestHelper h, Block block) {
        ProcessingTests.engine(h, CANNON.west());
        h.setBlock(CANNON, block);
        return h.getBlockEntity(CANNON, LaunchCannonBlockEntity.class);
    }

    /* Loaded only once aimed, so nothing leaves at the aim it starts with */
    private static void aim(LaunchCannonBlockEntity be, int azimuth, int elevation, int speed, ItemStack ammo) {
        be.set(LaunchCannonBlockEntity.AZIMUTH, azimuth);
        be.set(LaunchCannonBlockEntity.ELEVATION, elevation);
        be.set(LaunchCannonBlockEntity.SPEED, speed);
        be.setItem(0, ammo);
    }

    private static void tntSetAim(GameTestHelper h) {
        LaunchCannonBlockEntity be = cannon(h, TorsionBlocks.TNT_CANNON.get());
        h.runAfterDelay(SPOOL, () -> {
            be.set(LaunchCannonBlockEntity.FUSE, 200);
            aim(be, 0, 2, 20, new ItemStack(Items.TNT, 2));
        });
        h.succeedWhen(() -> {
            PrimedTnt tnt = h.findOneEntity(EntityTypes.TNT);
            h.assertTrue(tnt.getDeltaMovement().x > 0.5, "TNT not fired east: " + tnt.getDeltaMovement());
            h.assertTrue(Math.abs(tnt.getDeltaMovement().z) < 0.1, "TNT fired askew");
            h.assertTrue(tnt.getFuse() > 150, "fuse not set");
            h.assertValueEqual(be.getItem(0).getCount(), 1, "TNT left");
            tnt.discard();
        });
    }

    private static void tntCapped(GameTestHelper h) {
        LaunchCannonBlockEntity be = cannon(h, TorsionBlocks.TNT_CANNON.get());
        h.runAfterDelay(SPOOL, () -> {
            aim(be, 0, 45, 1000, ItemStack.EMPTY);
            /* sqrt(262144 / 67.5), and twice the angle whose sine is 256 / 32768 rounded up */
            h.assertValueEqual(be.speed(), 62, "speed");
            h.assertValueEqual(be.elevation(), 2, "elevation");
            h.assertValueEqual(be.signal(), 15, "signal when empty");
            h.succeed();
        });
    }

    private static void tntAimed(GameTestHelper h) {
        LaunchCannonBlockEntity be = cannon(h, TorsionBlocks.TNT_CANNON.get());
        be.setItem(0, new ItemStack(Items.TNT));
        BlockPos at = h.absolutePos(CANNON);
        be.set(LaunchCannonBlockEntity.TARGET_X, at.getX());
        be.set(LaunchCannonBlockEntity.TARGET_Y, at.getY());
        be.set(LaunchCannonBlockEntity.TARGET_Z, at.getZ() - 20);
        be.set(LaunchCannonBlockEntity.AIMED, 1);
        h.succeedWhen(() -> {
            PrimedTnt tnt = h.findOneEntity(EntityTypes.TNT);
            Vec3 v = tnt.getDeltaMovement();
            h.assertTrue(v.z < -0.1 && Math.abs(v.x) < Math.abs(v.z) / 10, "TNT not fired north: " + v);
            h.assertTrue(be.elevation() > 0, "no elevation worked out");
            tnt.discard();
        });
    }

    private static void cannonSwitched(GameTestHelper h) {
        BlockPos blocks = CANNON.east(2);
        h.setBlock(CANNON, TorsionBlocks.TNT_CANNON.get());
        h.setBlock(blocks, TorsionBlocks.BLOCK_CANNON.get());
        for (BlockPos at : List.of(CANNON, blocks)) {
            BlockState state = h.getBlockState(at);
            ((Adjustable) state.getBlock()).switchMode(h.getLevel(), h.absolutePos(at), state);
        }
        h.assertTrue(h.getBlockEntity(CANNON, LaunchCannonBlockEntity.class).aimed(), "TNT cannon not at a point");
        h.assertFalse(h.getBlockEntity(blocks, LaunchCannonBlockEntity.class).aimed(), "block cannon at a point");
        h.succeed();
    }

    /* Looking straight down beside two TNT cannons, it sets the point of the one aimed at a point */
    private static void designated(GameTestHelper h) {
        BlockPos other = CANNON.east(2);
        h.setBlock(CANNON, TorsionBlocks.TNT_CANNON.get());
        h.setBlock(other, TorsionBlocks.TNT_CANNON.get());
        LaunchCannonBlockEntity aimed = h.getBlockEntity(CANNON, LaunchCannonBlockEntity.class);
        aimed.set(LaunchCannonBlockEntity.AIMED, 1);
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_spotter"));
        BlockPos stand = CANNON.north(2);
        p.snapTo(h.absoluteVec(Vec3.atBottomCenterOf(stand)), 0, 90);
        ItemStack designator = new ItemStack(TorsionItems.TARGET_DESIGNATOR.get());
        p.setItemInHand(InteractionHand.MAIN_HAND, designator);
        h.assertTrue(designator.use(h.getLevel(), p, InteractionHand.MAIN_HAND).consumesAction(), "designator used");
        h.assertValueEqual(aimed.target(), h.absolutePos(stand.below()), "point of the cannon aimed at one");
        h.assertValueEqual(h.getBlockEntity(other, LaunchCannonBlockEntity.class).target(), BlockPos.ZERO,
                "point of the cannon aimed by angle");
        h.succeed();
    }

    private static void blockThrown(GameTestHelper h) {
        LaunchCannonBlockEntity be = cannon(h, TorsionBlocks.BLOCK_CANNON.get());
        h.runAfterDelay(SPOOL, () -> aim(be, 180, 30, 10, new ItemStack(Items.COBBLESTONE)));
        h.succeedWhen(() -> {
            FallingBlockEntity block = h.findOneEntity(EntityTypes.FALLING_BLOCK);
            h.assertTrue(block.getBlockState().is(Blocks.COBBLESTONE), "wrong block thrown");
            h.assertTrue(be.getItem(0).isEmpty(), "block still held");
            block.discard();
        });
    }

    private static void blockTooHeavy(GameTestHelper h) {
        LaunchCannonBlockEntity be = cannon(h, TorsionBlocks.BLOCK_CANNON.get());
        h.runAfterDelay(SPOOL, () -> aim(be, 180, 30, 1000, new ItemStack(Items.IRON_BLOCK)));
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.getItem(0).getCount(), 1, "iron blocks held");
            h.assertEntityNotPresent(EntityTypes.FALLING_BLOCK);
            h.succeed();
        });
    }

    private static void bucketBack(GameTestHelper h) {
        LaunchCannonBlockEntity be = cannon(h, TorsionBlocks.BLOCK_CANNON.get());
        h.setBlock(CANNON.south(), Blocks.CHEST);
        h.runAfterDelay(SPOOL, () -> aim(be, 270, 80, 5, new ItemStack(Items.WATER_BUCKET)));
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).isEmpty(), "water still held");
            h.assertContainerContains(CANNON.south(), Items.BUCKET);
            h.assertBlockNotPresent(Blocks.WATER, CANNON.above());
            h.getLevel().getEntities(EntityTypes.FALLING_BLOCK, e -> true).forEach(Entity::discard);
        });
    }

    /* Fired east off a gas turbine behind it, an obsidian block 4 blocks out stopping the beam */
    private static final BlockPos RAY = new BlockPos(2, 1, 2);
    private static final BlockPos RAY_STOP = RAY.east(4);
    private static final BlockPos RAY_TARGET = RAY.east(2);

    private static HeatRayBlockEntity heatRay(GameTestHelper h) {
        EngineBlockEntity engine = EngineTests.engine(h, RAY.west(), TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(RAY.west()), tag -> tag.putIntArray("output",
                new int[] {EngineType.GAS_TURBINE.torque(), EngineType.GAS_TURBINE.omega()}));
        return rayAhead(h);
    }

    private static HeatRayBlockEntity rayAhead(GameTestHelper h) {
        h.setBlock(RAY_STOP, Blocks.OBSIDIAN);
        h.setBlock(RAY, TorsionBlocks.HEAT_RAY.get().defaultBlockState().setValue(HeatRayBlock.FACING, Direction.EAST));
        return h.getBlockEntity(RAY, HeatRayBlockEntity.class);
    }

    private static void rayBurns(GameTestHelper h) {
        heatRay(h);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, RAY_TARGET);
        h.succeedWhen(() -> h.assertTrue(pig.isOnFire(), "pig not alight"));
    }

    private static void rayMelts(GameTestHelper h) {
        heatRay(h);
        h.setBlock(RAY_TARGET, Blocks.STONE);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.LAVA, RAY_TARGET));
    }

    private static void rayBakes(GameTestHelper h) {
        heatRay(h);
        h.setBlock(RAY_TARGET, Blocks.SAND);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.GLASS, RAY_TARGET));
    }

    private static void rayLights(GameTestHelper h) {
        heatRay(h);
        h.setBlock(RAY_TARGET, Blocks.TNT);
        h.succeedWhen(() -> {
            h.assertBlockNotPresent(Blocks.TNT, RAY_TARGET);
            h.findOneEntity(EntityTypes.TNT).discard();
        });
    }

    private static void rayStopped(GameTestHelper h) {
        HeatRayBlockEntity be = heatRay(h);
        h.succeedWhen(() -> h.assertValueEqual(be.beam(), 4, "beam length"));
    }

    private static void rayWeak(GameTestHelper h) {
        ProcessingTests.engine(h, RAY.west());
        HeatRayBlockEntity be = rayAhead(h);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, RAY_TARGET);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.beam(), 0, "beam length");
            h.assertFalse(pig.isOnFire(), "pig alight");
            h.succeed();
        });
    }

    /*
     * On the floor, turned through a bevel set into the floor by a gas turbine whose intake is opened through
     * the wall; obsidian along the east wall takes the beam, the gun starting turned east at it
     */
    private static final BlockPos LASER = new BlockPos(2, 1, 2);
    private static final BlockPos LASER_TARGET = LASER.east(3);

    private static LaserGunBlockEntity laser(GameTestHelper h, float yaw, boolean strong) {
        if (strong) {
            BlockPos turbine = LASER.below().west();
            EngineBlockEntity engine = EngineTests.engine(h, turbine, TorsionBlocks.GAS_TURBINE.get());
            EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
            WorldScenes.retag(h.getLevel(), h.absolutePos(turbine), tag -> tag.putIntArray("output",
                    new int[] {EngineType.GAS_TURBINE.torque(), EngineType.GAS_TURBINE.omega()}));
            h.setBlock(turbine.west(), Blocks.AIR);
        } else {
            ProcessingTests.engine(h, LASER.below().west());
        }
        TransmissionTests.bevel(h, LASER.below(), Direction.WEST, Direction.UP);
        backstop(h);
        h.setBlock(LASER, TorsionBlocks.LASER_GUN.get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(LASER), tag -> tag.putFloat("yaw", yaw));
        return h.getBlockEntity(LASER, LaserGunBlockEntity.class);
    }

    /* Obsidian across the far end, which neither beams nor rounds get past */
    private static void backstop(GameTestHelper h) {
        for (int z = 1; z <= 3; z++) {
            for (int y = 1; y <= 2; y++) {
                h.setBlock(new BlockPos(7, y, z), Blocks.OBSIDIAN);
            }
        }
    }

    /* A husk, which daylight does not set alight */
    private static Husk husk(GameTestHelper h) {
        return h.spawnWithNoFreeWill(EntityTypes.HUSK, LASER_TARGET);
    }

    private static void laserBurns(GameTestHelper h) {
        laser(h, 90, true);
        Husk husk = husk(h);
        h.succeedWhen(() -> {
            h.assertTrue(husk.isOnFire(), "husk not alight");
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "husk unhurt");
        });
    }

    private static void laserBakes(GameTestHelper h) {
        laser(h, 90, true);
        h.setBlock(LASER_TARGET, Blocks.SAND);
        h.succeedWhen(() -> h.assertBlockPresent(Blocks.GLASS, LASER_TARGET));
    }

    private static void laserSwings(GameTestHelper h) {
        LaserGunBlockEntity be = laser(h, 80, true);
        husk(h);
        h.succeedWhen(() -> h.assertTrue(Math.abs(be.yaw() - 90) < 2 && be.pitch() < 0,
                "aimed at yaw " + be.yaw() + ", pitch " + be.pitch()));
    }

    private static void laserWeak(GameTestHelper h) {
        LaserGunBlockEntity be = laser(h, 90, false);
        Husk husk = husk(h);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.beam(), 0, "beam length");
            h.assertFalse(husk.isOnFire(), "husk alight");
            h.succeed();
        });
    }

    private static void turretTargets(GameTestHelper h) {
        h.setBlock(LASER, TorsionBlocks.LASER_GUN.get());
        LaserGunBlockEntity be = h.getBlockEntity(LASER, LaserGunBlockEntity.class);
        Player stranger = h.makeMockPlayer(GameType.SURVIVAL);
        Player friend = h.makeMockPlayer(GameType.SURVIVAL);
        be.spare(new NameAndId(friend.getGameProfile()));
        h.assertTrue(be.targets(husk(h)), "husk spared");
        h.assertFalse(be.targets(h.spawnWithNoFreeWill(EntityTypes.PIG, LASER_TARGET)), "pig targeted");
        h.assertTrue(be.targets(stranger), "stranger spared");
        h.assertFalse(be.targets(friend), "spared player targeted");
        be.switchPlayers();
        h.assertFalse(be.targets(stranger), "stranger targeted with players off");
        h.succeed();
    }

    /* A laser gun placed by {@code owner}, and a key that {@code owner} has carried */
    private static ItemStack keyed(GameTestHelper h, ServerPlayer owner) {
        h.setBlock(LASER, TorsionBlocks.LASER_GUN.get());
        BlockPos at = h.absolutePos(LASER);
        BlockState state = h.getLevel().getBlockState(at);
        state.getBlock().setPlacedBy(h.getLevel(), at, state, owner, ItemStack.EMPTY);
        ItemStack key = new ItemStack(TorsionItems.CANNON_KEY.get());
        key.inventoryTick(h.getLevel(), owner, null);
        return key;
    }

    private static InteractionResult turn(GameTestHelper h, Player p, ItemStack key) {
        p.setItemInHand(InteractionHand.MAIN_HAND, key);
        BlockHitResult hit = new BlockHitResult(h.absoluteVec(Vec3.atCenterOf(LASER)), Direction.UP,
                h.absolutePos(LASER), false);
        return key.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, hit));
    }

    /* Bound to whoever first carries it, it lets one friend off and is given up; a stranger's key does nothing */
    @SuppressWarnings("removal")
    private static void cannonKey(GameTestHelper h) {
        ServerPlayer owner = h.makeMockServerPlayerInLevel();
        ItemStack key = keyed(h, owner);
        h.assertValueEqual(key.get(TorsionComponents.KEY_OWNER.get()).id(), owner.getUUID(), "key's owner");
        LaserGunBlockEntity be = h.getBlockEntity(LASER, LaserGunBlockEntity.class);
        Player friend = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_friend"));
        h.assertFalse(be.spares(friend), "friend spared before the key");
        ItemStack copy = key.copy();
        h.assertValueEqual(turn(h, friend, key), InteractionResult.SUCCESS, "friend's turn");
        h.assertTrue(be.spares(friend), "friend spared");
        h.assertTrue(key.isEmpty(), "key given up");
        h.assertValueEqual(turn(h, friend, copy), InteractionResult.FAIL, "second turn");
        ItemStack stranger = new ItemStack(TorsionItems.CANNON_KEY.get());
        stranger.inventoryTick(h.getLevel(), friend, null);
        Player third = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_third"));
        h.assertValueEqual(turn(h, third, stranger), InteractionResult.FAIL, "a stranger's key");
        h.assertFalse(be.spares(third), "third spared");
        h.succeed();
    }

    /*
     * Its owner's key is taken, as the list it opens is, though a fake player sees no screens; there a
     * button lets the friend off again
     */
    private static void sparedList(GameTestHelper h) {
        ServerPlayer owner = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_owner"));
        ItemStack key = keyed(h, owner);
        LaserGunBlockEntity be = h.getBlockEntity(LASER, LaserGunBlockEntity.class);
        Player friend = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_friend"));
        be.spare(new NameAndId(friend.getGameProfile()));
        h.assertValueEqual(turn(h, owner, key), InteractionResult.SUCCESS, "owner's turn");
        h.assertFalse(key.isEmpty(), "owner's key given up");
        SparedPlayersMenu list = new SparedPlayersMenu(0, be);
        h.assertValueEqual(list.names(), List.of("torsion_friend"), "names listed");
        h.assertTrue(list.clickMenuButton(owner, 0), "friend let off");
        h.assertFalse(be.spares(friend), "friend still spared");
        h.assertTrue(list.names().isEmpty(), "names left");
        h.succeed();
    }

    /*
     * Where the laser gun stands, turned east, over a bevel and the performance engine set into the floor;
     * geared, the engine drives it through a 2:1 gearbox at half its 1024 rad/s
     */
    private static GatlingGunBlockEntity gatling(GameTestHelper h, boolean geared) {
        if (geared) {
            ProcessingTests.engine(h, LASER.below().west(2));
            TransmissionTests.gearbox(h, LASER.below().west(), 2, Direction.EAST);
        } else {
            ProcessingTests.engine(h, LASER.below().west());
        }
        TransmissionTests.bevel(h, LASER.below(), Direction.WEST, Direction.UP);
        backstop(h);
        h.setBlock(LASER, TorsionBlocks.GATLING_GUN.get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(LASER), tag -> tag.putFloat("yaw", 90));
        return h.getBlockEntity(LASER, GatlingGunBlockEntity.class);
    }

    private static ItemStack bearings(int n) {
        return new ItemStack(TorsionItems.named("ball_bearing"), n);
    }

    private static void gatlingShoots(GameTestHelper h) {
        GatlingGunBlockEntity be = gatling(h, false);
        be.setItem(GatlingGunBlockEntity.CLIP, bearings(64));
        Husk husk = husk(h);
        h.succeedWhen(() -> h.assertFalse(husk.isAlive(), "husk still alive"));
    }

    private static void gatlingFeeds(GameTestHelper h) {
        GatlingGunBlockEntity be = gatling(h, false);
        h.assertTrue(be.canPlaceItem(0, bearings(1)), "bearings refused at the start of the belt");
        h.assertFalse(be.canPlaceItem(1, bearings(1)), "bearings taken halfway along the belt");
        h.assertFalse(be.canPlaceItem(0, new ItemStack(Items.IRON_NUGGET)), "nuggets taken");
        be.setItem(30, bearings(64));
        h.succeedWhen(() -> {
            h.assertValueEqual(be.getItem(GatlingGunBlockEntity.CLIP).getCount(), 64, "bearings in the clip");
            h.assertFalse(be.reloading(), "still reloading");
        });
    }

    private static void gatlingSlow(GameTestHelper h) {
        GatlingGunBlockEntity be = gatling(h, true);
        be.setItem(GatlingGunBlockEntity.CLIP, bearings(64));
        Husk husk = husk(h);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(be.input().omega(), 512, "speed"))
                .thenExecuteAfter(40, () -> {
                    h.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "husk health");
                    h.assertValueEqual(be.spin(), 0F, "barrel spin");
                })
                .thenSucceed();
    }

    /* A slime takes an eighth of each round, and keeps it */
    private static void gatlingSlime(GameTestHelper h) {
        GatlingGunBlockEntity be = gatling(h, false);
        be.setItem(GatlingGunBlockEntity.CLIP, bearings(64));
        Slime slime = h.spawnWithNoFreeWill(EntityTypes.SLIME, LASER_TARGET);
        slime.setSize(4, true);
        h.succeedWhen(() -> {
            int taken = slime.getPersistentData().getIntOr(GatlingRound.TAKEN, 0);
            h.assertTrue(taken >= 8, "rounds taken " + taken);
            h.assertTrue(Math.abs(slime.getMaxHealth() - taken / 8F - slime.getHealth()) < 0.01,
                    "health " + slime.getHealth() + " after " + taken + " rounds");
        });
    }

    private static void slimeRounds(GameTestHelper h) {
        Slime slime = h.spawnWithNoFreeWill(EntityTypes.SLIME, LASER_TARGET);
        slime.setSize(1, true);
        slime.getPersistentData().putInt(GatlingRound.TAKEN, 25);
        slime.kill(h.getLevel());
        AABB around = new AABB(h.absolutePos(LASER_TARGET)).inflate(3);
        h.succeedWhen(() -> h.assertValueEqual(h.getLevel().getEntitiesOfClass(ItemEntity.class, around,
                e -> e.getItem().is(TorsionItems.named("ball_bearing"))).stream()
                .mapToInt(e -> e.getItem().getCount()).sum(), 2, "bearings dropped"));
    }

    /*
     * Where the laser gun stands, turned east, over a bevel and the performance engine's 256 N·m at 1024
     * rad/s; geared up 2:1 that is 128 N·m at twice the speed
     */
    private static FreezeGunBlockEntity freezeGun(GameTestHelper h, boolean geared, ItemStack ammo) {
        if (geared) {
            ProcessingTests.engine(h, LASER.below().west(2));
            TransmissionTests.gearbox(h, LASER.below().west(), 2, Direction.EAST);
            WorldScenes.retag(h.getLevel(), h.absolutePos(LASER.below().west()),
                    tag -> tag.putBoolean("torque_mode", false));
        } else {
            ProcessingTests.engine(h, LASER.below().west());
        }
        TransmissionTests.bevel(h, LASER.below(), Direction.WEST, Direction.UP);
        backstop(h);
        h.setBlock(LASER, TorsionBlocks.FREEZE_GUN.get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(LASER), tag -> tag.putFloat("yaw", 90));
        FreezeGunBlockEntity be = h.getBlockEntity(LASER, FreezeGunBlockEntity.class);
        be.setItem(0, ammo);
        return be;
    }

    private static boolean frozen(LivingEntity e) {
        return e.hasEffect(TorsionEffects.FROZEN);
    }

    private static void freezes(GameTestHelper h) {
        freezeGun(h, false, new ItemStack(Items.SNOWBALL, 16));
        Husk husk = husk(h);
        Pig pig = h.spawnWithNoFreeWill(EntityTypes.PIG, LASER_TARGET.south());
        h.succeedWhen(() -> {
            h.assertTrue(frozen(husk), "husk not frozen");
            h.assertTrue(frozen(pig), "pig beside it not frozen");
            h.assertValueEqual(husk.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.0, "frozen husk's speed");
        });
    }

    private static void freezeIce(GameTestHelper h) {
        FreezeGunBlockEntity be = freezeGun(h, false, new ItemStack(Items.ICE));
        husk(h);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).is(Items.SNOWBALL), "no snowballs in the first slot");
            h.assertValueEqual(be.getItem(0).getCount(), 15, "snowballs left after a shot");
        });
    }

    private static void freezeSpares(GameTestHelper h) {
        FreezeGunBlockEntity be = freezeGun(h, false, ItemStack.EMPTY);
        h.assertValueEqual(be.signal(), 15, "comparator signal with nothing to fire");
        be.setItem(0, new ItemStack(Items.SNOWBALL, 16));
        h.assertValueEqual(be.signal(), 0, "comparator signal with snowballs");
        Husk husk = husk(h);
        husk.addEffect(new MobEffectInstance(TorsionEffects.FROZEN, FreezeShot.FROZEN_TICKS));
        h.assertFalse(be.targets(husk), "frozen husk marked");
        h.startSequence()
                .thenExecuteAfter(100, () -> h.assertValueEqual(be.getItem(0).getCount(), 16, "snowballs"))
                .thenSucceed();
    }

    private static void freezeWeak(GameTestHelper h) {
        FreezeGunBlockEntity be = freezeGun(h, true, new ItemStack(Items.SNOWBALL, 16));
        Husk husk = husk(h);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(be.input().omega(), 2048, "speed"))
                .thenExecuteAfter(40, () -> {
                    h.assertFalse(frozen(husk), "husk frozen at 128 N·m");
                    h.assertValueEqual(be.getItem(0).getCount(), 16, "snowballs");
                })
                .thenSucceed();
    }

    private static void frozenThaws(GameTestHelper h) {
        Husk husk = husk(h);
        husk.addEffect(new MobEffectInstance(TorsionEffects.FROZEN, FreezeShot.FROZEN_TICKS));
        husk.removeAllEffects();
        h.assertTrue(frozen(husk), "milk thawed the husk");
        h.assertFalse(husk.removeEffect(TorsionEffects.FROZEN), "removed outright");
        FrozenEffect.thaw(husk);
        h.assertFalse(frozen(husk), "laser left the husk frozen");
        h.succeed();
    }

    /* The same, an anti-aircraft gun loaded with scrap, the engine geared down to 1024 N·m, or to 512 */
    private static AntiAircraftGunBlockEntity flakGun(GameTestHelper h, int ratio) {
        ProcessingTests.engine(h, LASER.below().west(2));
        TransmissionTests.gearbox(h, LASER.below().west(), ratio, Direction.EAST);
        TransmissionTests.bevel(h, LASER.below(), Direction.WEST, Direction.UP);
        h.setBlock(LASER, TorsionBlocks.ANTI_AIRCRAFT_GUN.get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(LASER), tag -> tag.putFloat("yaw", 90));
        AntiAircraftGunBlockEntity be = h.getBlockEntity(LASER, AntiAircraftGunBlockEntity.class);
        be.setItem(0, new ItemStack(TorsionItems.SCRAP.get(), 16));
        return be;
    }

    private static Vex vex(GameTestHelper h) {
        return h.spawnWithNoFreeWill(EntityTypes.VEX, LASER_TARGET.above(3));
    }

    /* The gun spends scrap on one shot in two, so the vex is made to last long enough for it to */
    private static void flakVex(GameTestHelper h) {
        AntiAircraftGunBlockEntity be = flakGun(h, 4);
        Vex vex = vex(h);
        vex.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        vex.setHealth(200);
        h.assertTrue(be.targets(vex), "vex in the air not marked");
        h.succeedWhen(() -> {
            h.assertTrue(vex.getHealth() <= vex.getMaxHealth() - 2 * FlakShot.DAMAGE, "vex hit fewer than twice");
            h.assertTrue(be.getItem(0).getCount() < 16, "no scrap used");
        });
    }

    private static void flakGrounded(GameTestHelper h) {
        AntiAircraftGunBlockEntity be = flakGun(h, 4);
        Husk husk = husk(h);
        Vex vex = h.spawnWithNoFreeWill(EntityTypes.VEX, LASER_TARGET.south());
        vex.setOnGround(true);
        h.assertFalse(be.targets(husk), "husk marked");
        h.assertFalse(be.targets(vex), "landed vex marked");
        h.startSequence()
                .thenExecuteAfter(80, () -> h.assertValueEqual(be.getItem(0).getCount(), 16, "scrap"))
                .thenSucceed();
    }

    private static void flakWeak(GameTestHelper h) {
        AntiAircraftGunBlockEntity be = flakGun(h, 2);
        Vex vex = vex(h);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(be.input().omega(), 512, "speed"))
                .thenExecuteAfter(40, () -> {
                    h.assertValueEqual(vex.getHealth(), vex.getMaxHealth(), "vex health at 128 N·m");
                    h.assertValueEqual(be.getItem(0).getCount(), 16, "scrap");
                })
                .thenSucceed();
    }

    /* The same, a railgun on a gas turbine's 1024 N·m, or on the 256 kW engine */
    private static RailgunBlockEntity railgun(GameTestHelper h, boolean strong) {
        if (strong) {
            BlockPos turbine = LASER.below().west();
            EngineBlockEntity engine = EngineTests.engine(h, turbine, TorsionBlocks.GAS_TURBINE.get());
            EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
            WorldScenes.retag(h.getLevel(), h.absolutePos(turbine), tag -> tag.putIntArray("output",
                    new int[] {EngineType.GAS_TURBINE.torque(), EngineType.GAS_TURBINE.omega()}));
            h.setBlock(turbine.west(), Blocks.AIR);
        } else {
            ProcessingTests.engine(h, LASER.below().west());
        }
        TransmissionTests.bevel(h, LASER.below(), Direction.WEST, Direction.UP);
        h.setBlock(LASER, TorsionBlocks.RAILGUN.get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(LASER), tag -> tag.putFloat("yaw", 90));
        return h.getBlockEntity(LASER, RailgunBlockEntity.class);
    }

    private static ItemStack rounds(int weight, int n) {
        return new ItemStack(TorsionItems.RAILGUN_ROUNDS.get(weight).get(), n);
    }

    /* A round of {@code weight} fired east from {@code at} */
    private static void shoot(GameTestHelper h, BlockPos at, int weight) {
        ServerLevel level = h.getLevel();
        level.addFreshEntity(new RailgunShot(level, h.absolutePos(LASER), h.absoluteVec(Vec3.atCenterOf(at)),
                new Vec3(RailgunShot.SPEED, 0, 0), null, weight));
    }

    private static void railgunPicks(GameTestHelper h) {
        RailgunBlockEntity be = railgun(h, true);
        be.setItem(0, rounds(5, 4));
        be.setItem(1, rounds(12, 4));
        be.setItem(2, rounds(3, 4));
        husk(h);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.getItem(0).getCount(), 3, "class 5 rounds");
            h.assertValueEqual(be.getItem(1).getCount(), 4, "class 12 rounds, past 1024 N·m");
            h.assertValueEqual(be.getItem(2).getCount(), 4, "class 3 rounds");
        });
    }

    /* With only class 14 rounds, past its 1024 N·m, it fires a shell, which bursts on the husk */
    private static void railgunShell(GameTestHelper h) {
        RailgunBlockEntity be = railgun(h, true);
        be.setItem(0, rounds(14, 4));
        be.setItem(1, new ItemStack(TorsionItems.EXPLOSIVE_SHELL.get(), 4));
        Husk husk = husk(h);
        boolean[] fired = {false};
        h.onEachTick(() -> {
            if (!fired[0] && be.getItem(1).getCount() == 3) {
                h.assertValueEqual(be.getItem(0).getCount(), 4, "class 14 rounds");
                fired[0] = true;
            }
        });
        h.succeedWhen(() -> {
            h.assertTrue(fired[0], "no shell fired");
            h.assertTrue(husk.isDeadOrDying(), "husk alive");
        });
    }

    private static void railgunWeak(GameTestHelper h) {
        RailgunBlockEntity be = railgun(h, false);
        be.setItem(0, rounds(0, 4));
        Husk husk = husk(h);
        h.startSequence()
                .thenExecuteAfter(80, () -> {
                    h.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "husk health on 256 kW");
                    h.assertValueEqual(be.getItem(0).getCount(), 4, "rounds");
                })
                .thenSucceed();
    }

    private static void railgunStrips(GameTestHelper h) {
        Husk husk = husk(h);
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        husk.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        husk.addEffect(new MobEffectInstance(MobEffects.SPEED, 600));
        husk.addEffect(new MobEffectInstance(TorsionEffects.FROZEN, FreezeShot.FROZEN_TICKS));
        shoot(h, LASER, 0);
        h.succeedWhen(() -> {
            h.assertTrue(husk.getItemBySlot(EquipmentSlot.HEAD).isEmpty(), "husk still wears its helmet");
            h.assertTrue(husk.getMainHandItem().isEmpty(), "husk still holds its sword");
            h.assertTrue(husk.getActiveEffects().isEmpty(), "husk kept its effects");
            h.assertItemEntityPresent(Items.IRON_HELMET, LASER_TARGET, 3);
            h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "husk unhurt");
        });
    }

    private static void railgunWearsStone(GameTestHelper h) {
        BlockPos stone = LASER.east(4);
        h.setBlock(stone, Blocks.STONE);
        h.startSequence()
                .thenExecute(() -> shoot(h, LASER, 5))
                .thenExecuteAfter(5, () -> {
                    h.assertBlockPresent(Blocks.STONE, stone);
                    shoot(h, LASER, 5);
                })
                .thenExecuteAfter(5, () -> {
                    h.assertBlockPresent(Blocks.STONE, stone);
                    shoot(h, LASER, 5);
                })
                .thenExecuteAfter(5, () -> h.assertBlockPresent(Blocks.COBBLESTONE, stone))
                .thenSucceed();
    }

    private static void railgunGlass(GameTestHelper h) {
        BlockPos glass = LASER.east(4);
        h.setBlock(glass, Blocks.GLASS);
        h.startSequence()
                .thenExecute(() -> shoot(h, LASER, 1))
                .thenExecuteAfter(5, () -> {
                    h.assertBlockPresent(Blocks.GLASS, glass);
                    shoot(h, LASER, 2);
                })
                .thenExecuteAfter(5, () -> h.assertBlockNotPresent(Blocks.GLASS, glass))
                .thenSucceed();
    }

    /*
     * A flame turret full of ethanol in the north-west of the bench, turned toward its far corner, over a bevel
     * and the engine run straight in or geared down 4:1 to 256 rad/s
     */
    private static final BlockPos FLAME = new BlockPos(2, 1, 0);
    private static final BlockPos FLAME_FAR = new BlockPos(7, 1, 4);

    private static FlameTurretBlockEntity flameTurret(GameTestHelper h, boolean slow) {
        if (slow) {
            ProcessingTests.engine(h, FLAME.below().west(2));
            TransmissionTests.gearbox(h, FLAME.below().west(), 4, Direction.EAST);
        } else {
            ProcessingTests.engine(h, FLAME.below().west());
        }
        TransmissionTests.bevel(h, FLAME.below(), Direction.WEST, Direction.UP);
        h.setBlock(FLAME, TorsionBlocks.FLAME_TURRET.get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(FLAME), tag -> {
            tag.putFloat("yaw", 50);
            tag.putString("fluid", "torsion:ethanol");
            tag.putInt("amount", FlameTurretBlockEntity.CAPACITY);
        });
        return h.getBlockEntity(FLAME, FlameTurretBlockEntity.class);
    }

    private static void flameLobs(GameTestHelper h) {
        FlameTurretBlockEntity be = flameTurret(h, false);
        h.spawnWithNoFreeWill(EntityTypes.HUSK, FLAME_FAR);
        h.succeedWhen(() -> {
            h.assertTrue(be.amount() < FlameTurretBlockEntity.CAPACITY, "no ethanol used");
            h.assertTrue(BlockPos.betweenClosedStream(new BlockPos(0, 1, 0), new BlockPos(7, 2, 4))
                    .anyMatch(p -> h.getBlockState(p).is(Blocks.FIRE)), "no fire lit");
        });
    }

    private static void flameNear(GameTestHelper h) {
        FlameTurretBlockEntity be = flameTurret(h, false);
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, FLAME.east(3).south(2));
        h.assertFalse(be.targets(husk), "husk 4 blocks off marked");
        h.startSequence()
                .thenExecuteAfter(80, () -> h.assertValueEqual(be.amount(), FlameTurretBlockEntity.CAPACITY,
                        "ethanol"))
                .thenSucceed();
    }

    private static void flameSlow(GameTestHelper h) {
        FlameTurretBlockEntity be = flameTurret(h, true);
        h.spawnWithNoFreeWill(EntityTypes.HUSK, FLAME_FAR);
        h.startSequence()
                .thenWaitUntil(() -> h.assertValueEqual(be.input().omega(), 256, "speed"))
                .thenExecuteAfter(60, () -> h.assertValueEqual(be.amount(), FlameTurretBlockEntity.CAPACITY,
                        "ethanol at 256 rad/s"))
                .thenSucceed();
    }

    /*
     * A sonic weapon in the east of the bench, a gas turbine geared up 16:1 to it once (16384 N·m) or twice
     * (262144 N·m) through bedrock gearboxes
     */
    private static final BlockPos SONIC = new BlockPos(5, 1, 2);

    private static SonicWeaponBlockEntity sonicWeapon(GameTestHelper h, int gears, int decibels) {
        BlockPos turbine = SONIC.west(gears + 1);
        EngineBlockEntity engine = EngineTests.engine(h, turbine, TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        WorldScenes.retag(h.getLevel(), h.absolutePos(turbine), tag -> tag.putIntArray("output",
                new int[] {EngineType.GAS_TURBINE.torque(), EngineType.GAS_TURBINE.omega()}));
        for (int i = 1; i <= gears; i++) {
            TransmissionTests.gearbox(h, SONIC.west(i), 16, Direction.EAST, ShaftMaterial.BEDROCK);
        }
        h.setBlock(SONIC, TorsionBlocks.SONIC_WEAPON.get());
        SonicWeaponBlockEntity be = h.getBlockEntity(SONIC, SonicWeaponBlockEntity.class);
        be.setDecibels(decibels);
        return be;
    }

    /* A block and a bit off it is blinded and concussed; two and a bit off is out of earshot */
    private static void sonicBlinds(GameTestHelper h) {
        sonicWeapon(h, 1, SonicWeaponBlockEntity.MAX_DECIBELS);
        Husk near = h.spawnWithNoFreeWill(EntityTypes.HUSK, SONIC.east());
        Husk far = h.spawnWithNoFreeWill(EntityTypes.HUSK, SONIC.south(2));
        h.succeedWhen(() -> {
            h.assertTrue(near.hasEffect(MobEffects.BLINDNESS), "near husk not blinded");
            h.assertTrue(near.hasEffect(MobEffects.NAUSEA), "near husk not concussed");
            h.assertFalse(far.hasEffect(MobEffects.BLINDNESS), "far husk blinded");
            h.assertTrue(near.isAlive(), "near husk killed");
        });
    }

    private static void sonicQuiet(GameTestHelper h) {
        SonicWeaponBlockEntity be = sonicWeapon(h, 1, 120);
        Husk near = h.spawnWithNoFreeWill(EntityTypes.HUSK, SONIC.east());
        h.startSequence()
                .thenExecuteAfter(40, () -> {
                    h.assertFalse(near.hasEffect(MobEffects.BLINDNESS), "husk blinded at 120 dB");
                    h.assertValueEqual(be.volume(16384), 1000000L, "volume at 120 dB");
                    be.setDecibels(SonicWeaponBlockEntity.MAX_DECIBELS);
                    h.assertValueEqual(be.volume(16384), 6249999L, "loudest volume at 16384 N·m");
                })
                .thenSucceed();
    }

    private static void sonicKills(GameTestHelper h) {
        sonicWeapon(h, 2, SonicWeaponBlockEntity.MAX_DECIBELS);
        Husk near = h.spawnWithNoFreeWill(EntityTypes.HUSK, new Vec3(6.4, 1.5, 2.5));
        Husk far = h.spawnWithNoFreeWill(EntityTypes.HUSK, SONIC.east(2));
        h.startSequence()
                .thenWaitUntil(() -> h.assertFalse(near.isAlive(), "near husk alive"))
                .thenExecuteAfter(20, () -> {
                    h.assertTrue(far.isAlive(), "far husk killed");
                    h.assertTrue(far.hasEffect(MobEffects.BLINDNESS), "far husk not blinded");
                })
                .thenSucceed();
    }

    /* 117 dB is loud enough to reach 7 blocks for silverfish */
    private static void sonicSilverfish(GameTestHelper h) {
        sonicWeapon(h, 1, 117);
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(7, 0, 4))) {
            h.setBlock(p, Blocks.INFESTED_STONE);
        }
        h.succeedWhen(() -> {
            h.assertTrue(BlockPos.betweenClosedStream(new BlockPos(0, 0, 0), new BlockPos(7, 0, 4))
                    .anyMatch(p -> h.getBlockState(p).is(Blocks.STONE)), "no silverfish shaken out");
            h.assertFalse(h.getEntities(EntityTypes.EXPERIENCE_ORB).isEmpty(), "no experience");
        });
    }

    /* A Van de Graaff generator in the east of the bench, raised on a bevel off an engine: 2048 charge a tick */
    private static final BlockPos VDG = new BlockPos(7, 2, 2);

    private static VanDeGraaffBlockEntity vanDeGraaff(GameTestHelper h) {
        ProcessingTests.engine(h, VDG.below().west());
        TransmissionTests.bevel(h, VDG.below(), Direction.WEST, Direction.UP);
        h.setBlock(VDG, TorsionBlocks.VAN_DE_GRAAFF.get());
        return h.getBlockEntity(VDG, VanDeGraaffBlockEntity.class);
    }

    private static void vdgShocks(GameTestHelper h) {
        vanDeGraaff(h);
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(4, 1, 2));
        h.succeedWhen(() -> h.assertTrue(husk.getHealth() < husk.getMaxHealth(), "husk not shocked"));
    }

    private static void vdgChainmail(GameTestHelper h) {
        VanDeGraaffBlockEntity be = vanDeGraaff(h);
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(4, 1, 2));
        husk.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CHAINMAIL_HELMET));
        husk.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        husk.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
        husk.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.CHAINMAIL_BOOTS));
        h.startSequence()
                .thenExecuteAfter(60, () -> {
                    h.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "husk health");
                    h.assertTrue(be.charge() <= 2 * 2048, "charge built up past the husk: " + be.charge());
                })
                .thenSucceed();
    }

    /* Iron beside it draws fifty discharges to one; the husk 6 blocks off would need three ticks' charge */
    private static void vdgGrounded(GameTestHelper h) {
        vanDeGraaff(h);
        h.setBlock(VDG.north(), Blocks.IRON_BLOCK);
        Husk husk = h.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(1, 1, 2));
        h.startSequence()
                .thenExecuteAfter(100, () -> h.assertValueEqual(husk.getHealth(), husk.getMaxHealth(), "husk health"))
                .thenSucceed();
    }

    private static void vdgTnt(GameTestHelper h) {
        vanDeGraaff(h);
        h.setBlock(VDG.north(), Blocks.TNT);
        h.startSequence()
                .thenWaitUntil(() -> {
                    h.assertBlockNotPresent(Blocks.TNT, VDG.north());
                    h.assertFalse(h.getEntities(EntityTypes.TNT).isEmpty(), "no primed tnt");
                })
                .thenExecute(() -> h.getEntities(EntityTypes.TNT).forEach(Entity::discard))
                .thenSucceed();
    }

    private static void vdgBursts(GameTestHelper h) {
        vanDeGraaff(h);
        WorldScenes.retag(h.getLevel(), h.absolutePos(VDG), tag -> tag.putInt("charge",
                VanDeGraaffBlockEntity.BURSTS - 1000));
        h.succeedWhen(() -> h.assertBlockNotPresent(TorsionBlocks.VAN_DE_GRAAFF.get(), VDG));
    }

    private static final BlockPos EMP = new BlockPos(4, 2, 2);

    private static EmpBlockEntity emp(GameTestHelper h, int loading) {
        h.setBlock(EMP, TorsionBlocks.EMP.get());
        EmpBlockEntity be = h.getBlockEntity(EMP, EmpBlockEntity.class);
        h.assertTrue(be.loading(), "not looking for marks when set down");
        WorldScenes.retag(h.getLevel(), h.absolutePos(EMP), tag -> {
            tag.putLong("energy", EmpBlockEntity.FIRES_AT);
            tag.putInt("loading", loading);
        });
        return be;
    }

    private static void empStrikes(GameTestHelper h) {
        ProcessingTests.engine(h, new BlockPos(1, 1, 0));
        EngineBlockEntity engine = h.getBlockEntity(new BlockPos(1, 1, 0), EngineBlockEntity.class);
        EngineBlockEntity wind = EngineTests.engine(h, new BlockPos(1, 1, 4), TorsionBlocks.WIND_ENGINE.get());
        EmpBlockEntity be = emp(h, 0);
        h.succeedWhen(() -> {
            h.assertTrue(be.spent(), "not gone off");
            h.assertTrue(engine.struck(), "performance engine not struck");
            h.assertTrue(engine.output().isZero(), "struck engine still turning");
            h.assertFalse(wind.struck(), "wind engine struck");
            be.relist();
            h.assertFalse(be.loading(), "spent EMP looking for marks again");
        });
    }

    private static void empLoads(GameTestHelper h) {
        ProcessingTests.engine(h, new BlockPos(1, 1, 0));
        EngineBlockEntity engine = h.getBlockEntity(new BlockPos(1, 1, 0), EngineBlockEntity.class);
        EmpBlockEntity be = emp(h, 40);
        h.startSequence()
                .thenExecuteAfter(30, () -> {
                    h.assertFalse(be.spent(), "went off while looking for marks");
                    h.assertFalse(engine.struck(), "engine struck early");
                })
                .thenWaitUntil(() -> h.assertTrue(engine.struck(), "engine not struck"))
                .thenSucceed();
    }

    /* A gas turbine, 67108864 W, a quarter of what the EMP needs */
    private static void empWeak(GameTestHelper h) {
        EngineBlockEntity turbine = EngineTests.engine(h, EMP.below().west(), TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, turbine, TorsionFluids.JET_FUEL.bucket().get());
        EngineTests.spunUp(h, turbine);
        TransmissionTests.bevel(h, EMP.below(), Direction.WEST, Direction.UP);
        h.setBlock(EMP, TorsionBlocks.EMP.get());
        EmpBlockEntity be = h.getBlockEntity(EMP, EmpBlockEntity.class);
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(be.input().power(), 67108864L, "power");
            h.assertValueEqual(be.energy(), 0L, "energy");
            h.succeed();
        });
    }

    private static final BlockPos FIREWORK = new BlockPos(4, 1, 2);

    /* A firework machine off a gas turbine to its west, 1024 Nm at 65536 rad/s, holding {@code items} */
    private static FireworkMachineBlockEntity fireworkMachine(GameTestHelper h, ItemStack... items) {
        EngineBlockEntity turbine = EngineTests.engine(h, FIREWORK.west(), TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, turbine, TorsionFluids.JET_FUEL.bucket().get());
        EngineTests.spunUp(h, turbine);
        h.setBlock(FIREWORK, TorsionBlocks.FIREWORK_MACHINE.get());
        FireworkMachineBlockEntity be = h.getBlockEntity(FIREWORK, FireworkMachineBlockEntity.class);
        for (int i = 0; i < items.length; i++) {
            be.setItem(i, items[i]);
        }
        return be;
    }

    /* Rockets are caught on the tick they are sent up, before the test's ceiling sets them off */
    private static List<ItemStack> rockets(GameTestHelper h) {
        List<ItemStack> seen = new ArrayList<>();
        Set<FireworkRocketEntity> counted = new HashSet<>();
        h.onEachTick(() -> {
            for (FireworkRocketEntity e : h.getLevel().getEntitiesOfClass(FireworkRocketEntity.class,
                    h.getBounds().inflate(4))) {
                if (counted.add(e)) {
                    seen.add(e.getItem());
                }
            }
        });
        return seen;
    }

    private static void fireworkMadeUp(GameTestHelper h) {
        FireworkMachineBlockEntity be = fireworkMachine(h, new ItemStack(Items.DYE.red(), 8),
                new ItemStack(Items.GUNPOWDER, 16), new ItemStack(Items.PAPER, 8), new ItemStack(Items.FIRE_CHARGE, 8));
        h.assertValueEqual(be.signal(), 0, "signal with all a rocket takes");
        List<ItemStack> seen = rockets(h);
        h.succeedWhen(() -> {
            h.assertFalse(seen.isEmpty(), "no rocket sent up");
            Fireworks f = seen.getFirst().get(DataComponents.FIREWORKS);
            h.assertTrue(f.flightDuration() >= 1 && f.flightDuration() <= 3, "flight " + f.flightDuration());
            FireworkExplosion star = f.explosions().getFirst();
            h.assertValueEqual(star.shape(), FireworkExplosion.Shape.LARGE_BALL, "shape");
            h.assertValueEqual(star.colors(), IntList.of(DyeColor.RED.getFireworkColor()), "colours");
        });
    }

    private static void fireworkInfinite(GameTestHelper h) {
        FireworkMachineBlockEntity be = fireworkMachine(h, new ItemStack(Items.DYE.red(), 8),
                new ItemStack(Items.GUNPOWDER, 16), new ItemStack(Items.PAPER, 8));
        Player p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_enchanter"));
        MachineEnchantments.useBook(h.getLevel(), h.absolutePos(FIREWORK), p, book(h, Enchantments.INFINITY, 1));
        List<ItemStack> seen = rockets(h);
        h.succeedWhen(() -> {
            h.assertFalse(seen.isEmpty(), "no rocket sent up");
            h.assertValueEqual(be.getItem(0).getCount() + be.getItem(1).getCount() + be.getItem(2).getCount(), 32,
                    "items left");
        });
    }

    private static void fireworkHeld(GameTestHelper h) {
        FireworkExplosion creeper = new FireworkExplosion(FireworkExplosion.Shape.CREEPER,
                IntList.of(DyeColor.BLUE.getFireworkColor()), IntList.of(), true, false);
        ItemStack star = new ItemStack(Items.FIREWORK_STAR, 4);
        star.set(DataComponents.FIREWORK_EXPLOSION, creeper);
        fireworkMachine(h, star, new ItemStack(Items.GUNPOWDER, 16), new ItemStack(Items.PAPER, 8),
                new ItemStack(Items.DYE.red(), 8));
        List<ItemStack> seen = rockets(h);
        h.succeedWhen(() -> {
            h.assertFalse(seen.isEmpty(), "no rocket sent up");
            h.assertValueEqual(seen.getFirst().get(DataComponents.FIREWORKS).explosions(), List.of(creeper), "stars");
        });
    }

    /* A performance engine turns at 1024 rad/s */
    private static void fireworkSlow(GameTestHelper h) {
        ProcessingTests.engine(h, FIREWORK.west());
        h.setBlock(FIREWORK, TorsionBlocks.FIREWORK_MACHINE.get());
        FireworkMachineBlockEntity be = h.getBlockEntity(FIREWORK, FireworkMachineBlockEntity.class);
        be.setItem(0, new ItemStack(Items.PAPER, 8));
        h.assertValueEqual(be.signal(), 15, "signal with paper alone");
        be.setItem(1, new ItemStack(Items.DYE.red(), 8));
        be.setItem(2, new ItemStack(Items.GUNPOWDER, 16));
        List<ItemStack> seen = rockets(h);
        h.runAfterDelay(120, () -> {
            h.assertTrue(be.input().omega() > 0, "machine not driven");
            h.assertTrue(seen.isEmpty(), "rocket sent up at 1024 rad/s");
            h.succeed();
        });
    }

    private static final BlockPos MUSIC_BOX = new BlockPos(2, 1, 2);

    /* A music box with two quarter notes on its first channel */
    private static MusicBoxBlockEntity musicBox(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos, TorsionBlocks.MUSIC_BOX.get());
        MusicBoxBlockEntity be = h.getBlockEntity(pos, MusicBoxBlockEntity.class);
        be.add(0, new MusicNote(Length.QUARTER, 24, Voice.HARP));
        be.add(0, new MusicNote(Length.QUARTER, 28, Voice.BASS));
        return be;
    }

    /* How far the first channel has got, tick by tick */
    private static List<Integer> positions(GameTestHelper h, MusicBoxBlockEntity be) {
        List<Integer> positions = new ArrayList<>();
        h.onEachTick(() -> positions.add(be.position(0)));
        return positions;
    }

    private static int startsOver(List<Integer> positions) {
        int n = 0;
        for (int i = 1; i < positions.size(); i++) {
            n += positions.get(i) < positions.get(i - 1) ? 1 : 0;
        }
        return n;
    }

    /* A DC engine gives 256 rad/s at 4 N·m: 1024 W */
    private static void musicLoops(GameTestHelper h) {
        h.setBlock(MUSIC_BOX.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(MUSIC_BOX.west(2), Blocks.REDSTONE_BLOCK);
        MusicBoxBlockEntity be = musicBox(h, MUSIC_BOX);
        List<Integer> positions = positions(h, be);
        h.runAfterDelay(140, () -> {
            h.assertValueEqual(be.input().power(), 1024L, "power");
            h.assertTrue(startsOver(positions) >= 3, "started over " + startsOver(positions) + " times");
            h.succeed();
        });
    }

    private static void musicOnce(GameTestHelper h) {
        MusicBoxBlockEntity be = musicBox(h, MUSIC_BOX);
        List<Integer> positions = positions(h, be);
        h.runAfterDelay(20, () -> {
            h.assertTrue(positions.stream().allMatch(p -> p == 0), "played with no power or signal");
            h.setBlock(MUSIC_BOX.east(), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(positions.stream().mapToInt(Integer::intValue).max().orElse(0), 2, "notes played");
            h.assertValueEqual(startsOver(positions), 1, "times through");
            h.assertValueEqual(be.position(0), 0, "position");
            h.succeed();
        });
    }

    private static void musicDisc(GameTestHelper h) {
        MusicBoxBlockEntity written = musicBox(h, MUSIC_BOX);
        BlockPos blank = MUSIC_BOX.east(2);
        h.setBlock(blank, TorsionBlocks.MUSIC_BOX.get());
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.MUSIC_DISC.get()));
        h.useBlock(MUSIC_BOX, player);
        h.assertValueEqual(player.getMainHandItem().get(TorsionComponents.MUSIC), written.score(), "disc");
        h.useBlock(blank, player);
        h.assertValueEqual(h.getBlockEntity(blank, MusicBoxBlockEntity.class).channel(0), written.channel(0),
                "music put in");
        h.succeed();
    }

    private static final BlockPos GPR = new BlockPos(3, 2, 2);

    /* A performance engine gives 262144 W: 229376 past the least, which is 2^17 and more */
    private static void gprReach(GameTestHelper h) {
        h.assertValueEqual(GprBlockEntity.range(32767), GprBlockEntity.UNPOWERED, "range at 32767 W");
        h.assertValueEqual(GprBlockEntity.range(32768), 0, "range at 32768 W");
        h.assertValueEqual(GprBlockEntity.range(65536), 30, "range at 65536 W");
        h.assertValueEqual(GprBlockEntity.range(1 << 21), GprBlockEntity.MAX_RANGE, "range at 2 MW");
        ProcessingTests.engine(h, GPR.west());
        h.setBlock(GPR, TorsionBlocks.GPR.get());
        GprBlockEntity be = h.getBlockEntity(GPR, GprBlockEntity.class);
        h.succeedWhen(() -> h.assertValueEqual(be.range(), 34, "range"));
    }

    private static void gprMoves(GameTestHelper h) {
        h.setBlock(GPR, TorsionBlocks.GPR.get().defaultBlockState().setValue(GprBlock.AXIS, Axis.X));
        GprBlockEntity be = h.getBlockEntity(GPR, GprBlockEntity.class);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        AbstractContainerMenu menu = be.createMenu(0, player.getInventory(), player);
        menu.clickMenuButton(player, GprMenu.FORWARD);
        menu.clickMenuButton(player, GprMenu.FORWARD);
        BlockPos at = h.absolutePos(GPR);
        h.assertValueEqual(be.cell(-3, 1), at.offset(-3, -1, 2), "cell across x");
        h.setBlock(GPR, TorsionBlocks.GPR.get().turned(h.getBlockState(GPR)));
        menu.clickMenuButton(player, GprMenu.BACK);
        h.assertValueEqual(be.cell(5, 96), at.offset(-1, -96, 7), "cell across z");
        menu.clickMenuButton(player, GprMenu.CENTRE);
        h.assertValueEqual(be.cell(0, 1), at.below(), "cell under the GPR");
        h.succeed();
    }

    private static final BlockPos CAVE_SCANNER = new BlockPos(3, 1, 2);

    /* A pocket of air in stone: the stone round it is marked only while the pocket is there */
    private static void caveMarks(GameTestHelper h) {
        for (BlockPos p : BlockPos.betweenClosed(1, 0, 0, 5, 2, 4)) {
            h.setBlock(p, Blocks.STONE);
        }
        BlockPos pocket = new BlockPos(3, 1, 2);
        h.setBlock(pocket, Blocks.AIR);
        List<BlockPos> points = CaveScannerBlockEntity.scan(h.getLevel(), h.absolutePos(pocket));
        h.assertTrue(points.contains(h.absolutePos(pocket.west())), "stone by the pocket not marked");
        h.assertFalse(points.contains(h.absolutePos(pocket)), "air marked");
        h.setBlock(pocket, Blocks.STONE);
        points = CaveScannerBlockEntity.scan(h.getLevel(), h.absolutePos(pocket));
        h.assertFalse(points.contains(h.absolutePos(pocket.west())), "stone with no air by it marked");
        h.succeed();
    }

    /* 1024 W from a DC engine leaves it off; a performance engine's 262144 W turns it on */
    private static void caveNeedsPower(GameTestHelper h) {
        h.setBlock(CAVE_SCANNER.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(CAVE_SCANNER.west(2), Blocks.REDSTONE_BLOCK);
        h.setBlock(CAVE_SCANNER, TorsionBlocks.CAVE_SCANNER.get());
        CaveScannerBlockEntity be = h.getBlockEntity(CAVE_SCANNER, CaveScannerBlockEntity.class);
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.input().power(), 1024L, "power");
            h.assertFalse(be.on(), "on at 1024 W");
            h.setBlock(CAVE_SCANNER.west(2), Blocks.AIR);
            ProcessingTests.engine(h, CAVE_SCANNER.west());
        });
        h.runAfterDelay(120, () -> {
            h.assertTrue(be.on(), "off on a performance engine");
            h.succeed();
        });
    }

    /* A mock player looks south; sneaking sends the scan back north */
    private static void caveMoves(GameTestHelper h) {
        h.setBlock(CAVE_SCANNER, TorsionBlocks.CAVE_SCANNER.get());
        CaveScannerBlockEntity be = h.getBlockEntity(CAVE_SCANNER, CaveScannerBlockEntity.class);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        h.useBlock(CAVE_SCANNER, player);
        h.useBlock(CAVE_SCANNER, player);
        h.assertValueEqual(be.source(), h.absolutePos(CAVE_SCANNER).south(8), "source");
        player.setShiftKeyDown(true);
        h.useBlock(CAVE_SCANNER, player);
        h.assertValueEqual(be.source(), h.absolutePos(CAVE_SCANNER).south(4), "source after sneaking");
        h.succeed();
    }

    private static final BlockPos SCREEN = new BlockPos(2, 2, 2);

    /* A screen on bevel gears turned up from a DC engine: 4 Nm at 256 rad/s */
    private static ScreenBlockEntity screen(GameTestHelper h, DyeColor... code) {
        h.setBlock(SCREEN.below().west(2), Blocks.REDSTONE_BLOCK);
        h.setBlock(SCREEN.below().west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        h.setBlock(SCREEN.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        h.setBlock(SCREEN, TorsionBlocks.SCREEN.get());
        ScreenBlockEntity be = h.getBlockEntity(SCREEN, ScreenBlockEntity.class);
        dye(be, 0, code);
        return be;
    }

    private static void dye(Container c, int from, DyeColor... code) {
        for (int i = 0; i < code.length; i++) {
            c.setItem(from + i, new ItemStack(Items.DYE.pick(code[i])));
        }
    }

    private static <T extends CameraBlockEntity> T camera(GameTestHelper h, Block block, BlockPos pos,
            Class<T> type, int charge, DyeColor... code) {
        h.setBlock(pos, block);
        T be = h.getBlockEntity(pos, type);
        if (charge > 0) {
            be.setItem(0, coil(charge));
        }
        dye(be, 1, code);
        return be;
    }

    private static void screenFinds(GameTestHelper h) {
        ScreenBlockEntity be = screen(h, DyeColor.RED, DyeColor.GREEN, DyeColor.BLUE);
        SpyCamBlockEntity near = camera(h, TorsionBlocks.SPY_CAM.get(), SCREEN.east(4), SpyCamBlockEntity.class, 4,
                DyeColor.RED, DyeColor.GREEN, DyeColor.BLUE);
        CctvBlockEntity other = camera(h, TorsionBlocks.CCTV.get(), SCREEN.south(4), CctvBlockEntity.class, 4,
                DyeColor.RED, DyeColor.GREEN, DyeColor.YELLOW);
        camera(h, TorsionBlocks.SPY_CAM.get(), SCREEN.east(4).south(), SpyCamBlockEntity.class, 4,
                DyeColor.BLUE, DyeColor.GREEN, DyeColor.RED);
        h.runAfterDelay(30, () -> {
            h.assertTrue(be.powered(), "screen unpowered at " + be.input().power() + " W");
            h.assertValueEqual(be.camera().orElse(null), near, "camera");
            h.assertValueEqual(be.signal(), 0, "signal with a camera");
            dye(be, 2, DyeColor.YELLOW);
            h.assertValueEqual(be.camera().orElse(null), other, "camera on yellow");
            dye(be, 2, DyeColor.WHITE);
            h.assertTrue(be.camera().isEmpty(), "found a camera on white");
            be.removeItem(0, 1);
            h.assertTrue(be.camera().isEmpty(), "found a camera with two dyes");
        });
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.signal(), 15, "signal with no camera");
            h.assertValueEqual(h.getLevel().getBlockState(h.absolutePos(SCREEN))
                    .getAnalogOutputSignal(h.getLevel(), h.absolutePos(SCREEN), Direction.NORTH), 15, "comparator");
            h.succeed();
        });
    }

    /* One turn of charge runs a camera 120 ticks */
    private static void screenCallsLive(GameTestHelper h) {
        ScreenBlockEntity be = screen(h, DyeColor.CYAN, DyeColor.CYAN, DyeColor.CYAN);
        SpyCamBlockEntity cam = camera(h, TorsionBlocks.SPY_CAM.get(), SCREEN.east(4), SpyCamBlockEntity.class, 1,
                DyeColor.CYAN, DyeColor.CYAN, DyeColor.CYAN);
        h.runAfterDelay(20, () -> {
            h.assertTrue(cam.on(), "camera off with a charged coil");
            h.assertValueEqual(be.live().orElse(null), cam, "camera called");
            h.setBlock(SCREEN.below().west(2), Blocks.AIR);
        });
        h.runAfterDelay(40, () -> {
            h.assertTrue(be.live().isEmpty(), "called a camera with the engine off");
            h.setBlock(SCREEN.below().west(2), Blocks.REDSTONE_BLOCK);
        });
        h.runAfterDelay(140, () -> {
            h.assertFalse(cam.on(), "camera still on after its coil ran down");
            h.assertTrue(be.powered(), "screen unpowered");
            h.assertTrue(be.live().isEmpty(), "called a camera that has run down");
            h.succeed();
        });
    }

    private static void cctvAims(GameTestHelper h) {
        CctvBlockEntity be = camera(h, TorsionBlocks.CCTV.get(), SCREEN, CctvBlockEntity.class, 0);
        BlockPos at = h.absolutePos(SCREEN);
        BlockState state = h.getLevel().getBlockState(at);
        CctvBlock block = (CctvBlock) state.getBlock();
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setYRot(93);
        block.setPlacedBy(h.getLevel(), at, state, p, ItemStack.EMPTY);
        h.assertValueEqual(be.yaw(), 95F, "yaw placed");
        for (int i = 0; i < 74; i++) {
            block.turn(h.getLevel(), at, state);
        }
        h.assertValueEqual(be.yaw(), 85F, "yaw after a full turn and two more steps");
        for (int i = 0; i < 12; i++) {
            block.switchMode(h.getLevel(), at, state);
        }
        h.assertValueEqual(be.pitch(), -60F, "pitch at the top");
        block.switchMode(h.getLevel(), at, state);
        h.assertValueEqual(be.pitch(), 60F, "pitch swung round");
        h.succeed();
    }

    private static final BlockPos DISPLAY = new BlockPos(3, 1, 2);

    private static DisplayBlockEntity display(GameTestHelper h, int charge) {
        h.setBlock(DISPLAY, TorsionBlocks.DISPLAY.get().defaultBlockState()
                .setValue(DisplayBlock.FACING, Direction.SOUTH));
        DisplayBlockEntity be = h.getBlockEntity(DISPLAY, DisplayBlockEntity.class);
        if (charge > 0) {
            be.setItem(0, coil(charge));
        }
        return be;
    }

    private static void displayRuns(GameTestHelper h) {
        DisplayBlockEntity be = display(h, 1);
        h.runAfterDelay(20, () -> h.assertTrue(be.on(), "display off with a charged coil"));
        h.runAfterDelay(140, () -> {
            h.assertFalse(be.on(), "display still on after its coil ran down");
            h.succeed();
        });
    }

    private static ItemStack book(String... pages) {
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough("t"), "a", 0,
                Arrays.stream(pages).map(s -> Filterable.<Component>passThrough(Component.literal(s))).toList(),
                true));
        return book;
    }

    private static void displayTakes(GameTestHelper h) {
        DisplayBlockEntity be = display(h, 0);
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemInHand(InteractionHand.MAIN_HAND, book("Gears turn ", "slowly", "here"));
        h.useBlock(DISPLAY, p);
        h.assertValueEqual(be.message(), "Gears turn slowly here", "message");
        h.assertTrue(be.colour() == null, "colour before any dye");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DYE.pick(DyeColor.LIME)));
        h.useBlock(DISPLAY, p);
        h.assertValueEqual(be.colour(), DyeColor.LIME, "colour after lime dye");
        h.assertValueEqual(p.getMainHandItem().getCount(), 1, "dye used up");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLOWSTONE_DUST));
        h.useBlock(DISPLAY, p);
        h.assertTrue(be.colour() == null, "colour after glowstone");
        h.succeed();
    }

    /* The screen stands five blocks across its face and three high over the display, up through the roof */
    private static void displaySpace(GameTestHelper h) {
        DisplayBlockEntity be = display(h, 0);
        for (int i = -3; i <= 3; i++) {
            h.setBlock(DISPLAY.offset(i, 2, 0), Blocks.AIR);
        }
        h.assertTrue(be.hasSpace(), "no space in the open");
        h.setBlock(DISPLAY.offset(3, 2, 0), Blocks.STONE);
        h.setBlock(DISPLAY.offset(0, 4, 0), Blocks.STONE);
        h.setBlock(DISPLAY.offset(0, 2, 1), Blocks.STONE);
        h.assertTrue(be.hasSpace(), "blocked by stone outside the screen");
        h.setBlock(DISPLAY.offset(-2, 3, 0), Blocks.STONE);
        h.assertFalse(be.hasSpace(), "space with stone in the screen's corner");
        h.succeed();
    }

    /* In the quarry, driven from the west by a DC engine; its wall stands 7 blocks east */
    private static final BlockPos PROJECTOR = new BlockPos(2, 1, 4);
    private static final int WALL = 7;

    private static ProjectorBlockEntity projector(GameTestHelper h, boolean driven) {
        if (driven) {
            h.setBlock(PROJECTOR.west(2), Blocks.REDSTONE_BLOCK);
            h.setBlock(PROJECTOR.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
        }
        h.setBlock(PROJECTOR, TorsionBlocks.PROJECTOR.get().defaultBlockState()
                .setValue(ProjectorBlock.FACING, Direction.EAST));
        for (int k = 0; k < ProjectorBlockEntity.TALL; k++) {
            for (int i = -3; i <= 3; i++) {
                h.setBlock(PROJECTOR.offset(WALL, k, i), Blocks.SMOOTH_STONE);
                for (int d = 1; d < WALL; d++) {
                    h.setBlock(PROJECTOR.offset(d, k, i), Blocks.AIR);
                }
            }
        }
        return h.getBlockEntity(PROJECTOR, ProjectorBlockEntity.class);
    }

    private static ItemStack slide(int picture) {
        ItemStack slide = new ItemStack(TorsionItems.SLIDE.get());
        slide.set(TorsionComponents.SLIDE, picture);
        return slide;
    }

    private static int comparator(GameTestHelper h, BlockPos pos) {
        BlockPos at = h.absolutePos(pos);
        return h.getLevel().getBlockState(at).getAnalogOutputSignal(h.getLevel(), at, Direction.WEST);
    }

    private static void projectorThrows(GameTestHelper h) {
        ProjectorBlockEntity be = projector(h, true);
        be.setItem(0, slide(5));
        h.runAfterDelay(25, () -> {
            h.assertTrue(be.on(), "projector off at " + be.input().power() + " W");
            h.assertValueEqual(be.wall(), WALL, "wall");
            h.assertValueEqual(be.shown(), 5, "picture");
            h.assertValueEqual(comparator(h, PROJECTOR), 0, "comparator with a wall");
            be.setItem(0, new ItemStack(Items.CLOCK));
            h.setBlock(PROJECTOR.offset(WALL, 4, 3), Blocks.GLASS);
        });
        h.runAfterDelay(50, () -> {
            h.assertValueEqual(be.shown(), ProjectorBlockEntity.CLOCK, "picture with a clock");
            h.assertValueEqual(be.wall(), 0, "wall with glass in its corner");
            h.assertValueEqual(comparator(h, PROJECTOR), 15, "comparator with no wall");
            h.setBlock(PROJECTOR.offset(WALL, 4, 3), Blocks.SMOOTH_STONE);
            h.setBlock(PROJECTOR.offset(WALL - 1, 2, -3), Blocks.TORCH);
        });
        h.runAfterDelay(75, () -> {
            h.assertValueEqual(be.wall(), 0, "wall with a torch before it");
            h.setBlock(PROJECTOR.offset(WALL - 1, 2, -3), Blocks.AIR);
            h.setBlock(PROJECTOR.offset(3, 0, 0), Blocks.SMOOTH_STONE);
        });
        h.runAfterDelay(100, () -> {
            h.assertValueEqual(be.wall(), 0, "wall with a block 3 ahead and no room round it");
            h.succeed();
        });
    }

    private static void projectorCycles(GameTestHelper h) {
        ProjectorBlockEntity be = projector(h, false);
        for (int i = 0; i < 3; i++) {
            be.setItem(i, slide(i));
        }
        h.runAfterDelay(5, () -> h.setBlock(PROJECTOR.north(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(10, () -> {
            h.assertValueEqual(ProjectorBlockEntity.picture(be.getItem(0)), 1, "first slide after a pulse");
            h.assertValueEqual(ProjectorBlockEntity.picture(be.getItem(ProjectorBlockEntity.SIZE - 1)), 0,
                    "last slide after a pulse");
            h.setBlock(PROJECTOR.north(), Blocks.AIR);
        });
        h.runAfterDelay(15, () -> h.setBlock(PROJECTOR.north(), Blocks.REDSTONE_BLOCK));
        h.runAfterDelay(30, () -> {
            h.assertValueEqual(ProjectorBlockEntity.picture(be.getItem(0)), 2, "first slide after two pulses");
            h.succeed();
        });
    }

    private static void projectorNeedsPower(GameTestHelper h) {
        ProjectorBlockEntity be = projector(h, false);
        be.setItem(0, slide(0));
        h.runAfterDelay(25, () -> {
            h.assertFalse(be.on(), "projector on with no drive");
            h.assertValueEqual(be.wall(), WALL, "wall");
            h.succeed();
        });
    }

    private static void slideDyed(GameTestHelper h) {
        Set<Integer> steps = new HashSet<>();
        for (DyeColor dye : DyeColor.values()) {
            CraftingInput in = CraftingInput.of(2, 1, List.of(slide(20), new ItemStack(Items.DYE.pick(dye))));
            h.assertTrue(SlideDyeingRecipe.INSTANCE.matches(in, h.getLevel()), "no match for " + dye);
            int picture = ProjectorBlockEntity.picture(SlideDyeingRecipe.INSTANCE.assemble(in));
            h.assertValueEqual(picture, SlideDyeingRecipe.dyed(20, dye), "picture for " + dye);
            steps.add(picture);
        }
        h.assertValueEqual(steps.size(), DyeColor.values().length, "dyes giving different pictures");
        CraftingInput dyes = CraftingInput.of(2, 1,
                List.of(new ItemStack(Items.DYE.pick(DyeColor.RED)), new ItemStack(Items.DYE.pick(DyeColor.RED))));
        h.assertFalse(SlideDyeingRecipe.INSTANCE.matches(dyes, h.getLevel()), "matched two dyes");
        h.succeed();
    }
}
