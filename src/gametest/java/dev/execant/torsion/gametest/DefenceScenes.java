/*
 * Client scenes of the machines that guard, warn and fight
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;

import dev.execant.torsion.decor.DisplayBlock;
import dev.execant.torsion.decor.DisplayBlockEntity;
import dev.execant.torsion.decor.FireworkMachineBlockEntity;
import dev.execant.torsion.decor.MusicBoxBlockEntity;
import dev.execant.torsion.decor.ParticleEmitterBlockEntity;
import dev.execant.torsion.decor.ProjectorBlock;
import dev.execant.torsion.decor.ProjectorBlockEntity;
import dev.execant.torsion.defence.AirGunBlock;
import dev.execant.torsion.defence.AntiAircraftGunBlockEntity;
import dev.execant.torsion.defence.ArrowGunBlock;
import dev.execant.torsion.defence.ArrowGunBlockEntity;
import dev.execant.torsion.defence.DomeBlockEntity;
import dev.execant.torsion.defence.EmpBlockEntity;
import dev.execant.torsion.defence.FlameTurretBlockEntity;
import dev.execant.torsion.defence.FreezeGunBlockEntity;
import dev.execant.torsion.defence.GatlingGunBlockEntity;
import dev.execant.torsion.defence.HeatRayBlock;
import dev.execant.torsion.defence.HeatRayBlockEntity;
import dev.execant.torsion.defence.LandmineBlockEntity;
import dev.execant.torsion.defence.LaserGunBlockEntity;
import dev.execant.torsion.defence.LaunchCannonBlockEntity;
import dev.execant.torsion.defence.RailgunBlockEntity;
import dev.execant.torsion.defence.RailgunRound;
import dev.execant.torsion.defence.SelfDestructBlockEntity;
import dev.execant.torsion.defence.SonicWeaponBlockEntity;
import dev.execant.torsion.defence.TurretBlock;
import dev.execant.torsion.defence.VanDeGraaffBlockEntity;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionEffects;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.surveying.CameraBlockEntity;
import dev.execant.torsion.surveying.CaveScannerBlockEntity;
import dev.execant.torsion.surveying.GprBlock;
import dev.execant.torsion.surveying.GprBlockEntity;
import dev.execant.torsion.surveying.MobRadarBlockEntity;
import dev.execant.torsion.surveying.PlayerDetectorBlockEntity;
import dev.execant.torsion.surveying.ScreenBlockEntity;
import dev.execant.torsion.surveying.SmokeDetectorBlockEntity;
import dev.execant.torsion.transmission.BevelGearBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class DefenceScenes {
    private static final int Y = -60;
    /* A row of its own, out of the area igniter's reach */
    private static final int Z = 290;
    /* Hung two blocks up under a stone block, a redstone lamp beside it, fire on netherrack below and east */
    private static final BlockPos SMOKE_DETECTOR = new BlockPos(4, Y + 2, Z);
    private static final BlockPos PARTICLE_EMITTER = new BlockPos(14, Y, Z);
    /* Turned up from an engine to its west, a redstone lamp on its east */
    private static final BlockPos PLAYER_DETECTOR = new BlockPos(26, Y + 1, Z);
    /* Turned up the same way, with a few beasts and a monster held still round it */
    private static final BlockPos MOB_RADAR = new BlockPos(40, Y + 1, Z);
    /* Buried in the grass: one left lying, one a pig is dropped on, loaded with glass and blaze powder */
    private static final BlockPos LANDMINE = new BlockPos(54, Y - 1, Z);
    private static final BlockPos TROD_MINE = new BlockPos(64, Y - 1, Z);
    /* Firing east off an engine and a 4:1 gearbox to its west, pigs let loose in its lane */
    private static final BlockPos AIR_GUN = new BlockPos(76, Y, Z);
    /* Each over a bevel turned by a gas turbine already up to speed to its west, a row out of the air gun's lane */
    private static final BlockPos FORCE_FIELD = new BlockPos(96, Y + 1, Z - 24);
    private static final BlockPos CONTAINMENT = new BlockPos(120, Y + 1, Z - 24);
    /* Facing east off an engine to its west, a zombie standing in its lane */
    private static final BlockPos ARROW_GUN = new BlockPos(140, Y, Z - 24);
    /* Each off an engine to its west, a row further out, firing north where nothing stands */
    private static final BlockPos TNT_CANNON = new BlockPos(20, Y, Z - 48);
    private static final BlockPos BLOCK_CANNON = new BlockPos(44, Y, Z - 48);
    private static final int CANNON_RANGE = 24;
    /* Firing east off a gas turbine at sand, stone and a pig, up to an obsidian block */
    private static final BlockPos HEAT_RAY = new BlockPos(70, Y, Z - 48);
    /*
     * Standing over a bevel and a gas turbine set into the ground, turned east toward a husk with sand beyond
     * it; a second one hung unpowered under a stone block beside it
     */
    private static final BlockPos LASER_GUN = new BlockPos(90, Y, Z - 48);
    private static final BlockPos HUNG_LASER = LASER_GUN.offset(-3, 2, -3);
    /* Over a bevel and a gas turbine, a row clear of the laser, turned east toward a husk; belt part loaded */
    private static final BlockPos GATLING_GUN = new BlockPos(60, Y, Z - 72);
    /* The same, a freeze gun with snowballs and ice, a husk and a pig side by side to its east */
    private static final BlockPos FREEZE_GUN = new BlockPos(84, Y, Z - 72);
    /* The same, an anti-aircraft gun with scrap, a vex hanging in the air to its east */
    private static final BlockPos FLAK_GUN = new BlockPos(108, Y, Z - 72);
    /*
     * The same, a railgun with class 3 rounds, a helmeted husk to its east and glass and logs past it for
     * the rounds to break
     */
    private static final BlockPos RAILGUN = new BlockPos(132, Y, Z - 72);
    /* The same, a flame turret full of jet fuel, a husk 9 blocks to its east */
    private static final BlockPos FLAME_TURRET = new BlockPos(156, Y, Z - 72);
    /* The same, a sonic weapon at its loudest geared 16:1 off a gas turbine, a husk a block east of it */
    private static final BlockPos SONIC = new BlockPos(180, Y, Z - 72);
    /* The same, a Van de Graaff generator raised on a bevel, a husk 5 blocks east of it */
    private static final BlockPos VAN_DE_GRAAFF = new BlockPos(204, Y + 1, Z - 72);
    /* The same, a firework machine off a gas turbine to its west, filled to make up stars */
    private static final BlockPos FIREWORK = new BlockPos(228, Y, Z - 72);
    /* An EMP between a performance engine and a wind engine, far enough out to strike no other scene */
    /* Holds the demo tune but stays quiet: someone may be at the machine */
    private static final BlockPos MUSIC_BOX = new BlockPos(252, Y, Z - 72);
    /* Raised over a wall of made-up ground for its slice to show */
    private static final BlockPos GPR = new BlockPos(284, Y + 30, Z - 72);
    /* Its scan sent up into a block of stone with caves hollowed out of it */
    private static final BlockPos CAVE_SCANNER = new BlockPos(330, Y, Z - 72);
    private static final BlockPos CAVES = CAVE_SCANNER.above(40);
    /*
     * Two screens on bevels off DC engines, one called up red to a spy camera hung over a yard of wool
     * and creatures, the other blue to a CCTV camera on a post looking north at a husk by a gold store
     */
    private static final BlockPos SPY_SCREEN = new BlockPos(380, Y + 1, Z - 72);
    private static final BlockPos CCTV_SCREEN = SPY_SCREEN.east(3);
    private static final BlockPos SPY_CAM = SPY_SCREEN.offset(0, 14, -14);
    private static final BlockPos CCTV = SPY_SCREEN.offset(12, 3, -2);
    /* Two displays side by side facing south, one argon blue, one magenta with text enough to scroll */
    private static final BlockPos DISPLAY = new BlockPos(410, Y, Z - 72);
    private static final BlockPos LONG_DISPLAY = DISPLAY.east(6);
    /* Thrown north onto a wall of smooth stone 8 blocks off, a DC engine behind it */
    private static final BlockPos PROJECTOR = new BlockPos(440, Y, Z - 72);
    private static final BlockPos EMP = new BlockPos(520, Y, Z - 72);
    /* Far out at the end of the row: its last blast takes a crater out of the ground */
    private static final BlockPos SELF_DESTRUCT = new BlockPos(120, Y, Z);

    private DefenceScenes() {
    }

    static void add(Script s) {
        s.command("fill -2 " + Y + " " + (Z - 8) + " 100 " + (Y + 8) + " " + (Z + 8) + " air")
                .server(DefenceScenes::build)
                .after(60)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.look(SMOKE_DETECTOR.getX() + 1.5, Y, SMOKE_DETECTOR.getZ() + 3.5, 165, -25).after(30);
        s.serverNote(level -> "smoke detector alarm " + ((SmokeDetectorBlockEntity) level
                .getBlockEntity(SMOKE_DETECTOR)).alarm());
        s.shot("m8_smoke_detector");
        s.look(PARTICLE_EMITTER.getX() + 0.5, Y + 3, PARTICLE_EMITTER.getZ() + 9.5, 180, 15).after(20)
                .shot("m8_particle_emitter");
        s.look(PARTICLE_EMITTER.getX() + 0.5, Y + 2, PARTICLE_EMITTER.getZ() + 2.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((ParticleEmitterBlockEntity) level
                .getBlockEntity(PARTICLE_EMITTER))).after(30).shot("m8_particle_emitter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        /* Spectators go unseen: be a player for this one */
        s.command("gamemode creative @p");
        s.look(PLAYER_DETECTOR.getX() + 1, Y + 2, PLAYER_DETECTOR.getZ() + 6.5, 180, 15).after(40);
        s.serverNote(level -> "player detector active " + ((PlayerDetectorBlockEntity) level
                .getBlockEntity(PLAYER_DETECTOR)).active());
        s.shot("m8_player_detector");
        s.server(level -> MaterialScenes.player(level).openMenu((PlayerDetectorBlockEntity) level
                .getBlockEntity(PLAYER_DETECTOR))).after(20).shot("m8_player_detector_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("gamemode spectator @p");
        String[] beasts = {"pig ~12 ~ ~4", "pig ~-9 ~ ~-14", "sheep ~20 ~ ~-6", "cow ~-24 ~ ~18",
            "zombie ~6 ~ ~-30 {NoAI:1b,PersistenceRequired:1b,Silent:1b}", "chicken ~-3 ~ ~9"};
        for (String b : beasts) {
            String[] w = b.split(" ", 2);
            s.command("execute positioned " + MOB_RADAR.getX() + " " + Y + " " + MOB_RADAR.getZ() + " run summon "
                    + w[0] + " " + w[1] + (w[1].contains("{") ? "" : " {NoAI:1b}"));
        }
        s.look(MOB_RADAR.getX() + 2.5, Y + 2.5, MOB_RADAR.getZ() + 2.5, 135, 25).after(40)
                .shot("m8_mob_radar");
        s.server(level -> MaterialScenes.player(level).openMenu((MobRadarBlockEntity) level
                .getBlockEntity(MOB_RADAR), buf -> buf.writeBlockPos(MOB_RADAR))).after(20)
                .shot("m8_mob_radar_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(LANDMINE.getX() + 0.5, Y + 2, LANDMINE.getZ() + 3.5, 180, 30).after(20).shot("m8_landmine");
        s.server(level -> MaterialScenes.player(level).openMenu((LandmineBlockEntity) level
                .getBlockEntity(LANDMINE))).after(20).shot("m8_landmine_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(TROD_MINE.getX() + 0.5, Y + 4, TROD_MINE.getZ() + 9.5, 180, 15);
        s.command("summon pig " + (TROD_MINE.getX() + 0.5) + " " + Y + " " + (TROD_MINE.getZ() + 0.5));
        s.after(30).shot("m8_landmine_blast");
        s.serverNote(level -> "landmine trod on, there after: " + level.getBlockState(TROD_MINE).getBlock());
        s.look(AIR_GUN.getX() + 5.5, Y + 3, AIR_GUN.getZ() + 12.5, 180, 10);
        for (int i = 3; i <= 5; i++) {
            s.command("summon pig " + (AIR_GUN.getX() + i + 0.5) + " " + Y + " " + (AIR_GUN.getZ() + 0.5));
        }
        s.after(12).shot("m8_air_gun");
        s.command("summon zombie " + (FORCE_FIELD.getX() + 5.5) + " " + Y + " " + (FORCE_FIELD.getZ() + 0.5)
                + " {NoAI:1b}");
        s.command("summon skeleton " + (CONTAINMENT.getX() + 4.5) + " " + Y + " " + (CONTAINMENT.getZ() + 0.5)
                + " {NoAI:1b}");
        s.look(FORCE_FIELD.getX() + 0.5, Y + 4, FORCE_FIELD.getZ() + 16.5, 180, 10).after(30).shot("m8_force_field");
        s.look(FORCE_FIELD.getX() + 0.5, Y + 2, FORCE_FIELD.getZ() + 3.5, 180, 20);
        s.server(level -> MaterialScenes.player(level).openMenu((DomeBlockEntity) level
                .getBlockEntity(FORCE_FIELD))).after(20).shot("m8_force_field_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(CONTAINMENT.getX() + 0.5, Y + 3, CONTAINMENT.getZ() + 12.5, 180, 10).after(20).shot("m8_containment");
        s.serverNote(level -> "force field radius " + ((DomeBlockEntity) level.getBlockEntity(FORCE_FIELD)).radius()
                + ", containment radius " + ((DomeBlockEntity) level.getBlockEntity(CONTAINMENT)).radius());
        s.command("summon zombie " + (ARROW_GUN.getX() + 6.5) + " " + Y + " " + (ARROW_GUN.getZ() + 0.5)
                + " {NoAI:1b,Health:200f,attributes:[{id:\"minecraft:max_health\",base:200}]}");
        s.look(ARROW_GUN.getX() + 3.5, Y + 2, ARROW_GUN.getZ() + 6.5, 180, 15).after(25).shot("m8_arrow_gun");
        s.look(ARROW_GUN.getX() + 0.5, Y + 2, ARROW_GUN.getZ() + 3.5, 180, 25);
        s.server(level -> MaterialScenes.player(level).openMenu((ArrowGunBlockEntity) level
                .getBlockEntity(ARROW_GUN))).after(20).shot("m8_arrow_gun_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "arrow gun arrows left " + ((ArrowGunBlockEntity) level.getBlockEntity(ARROW_GUN))
                .getItem(0).getCount());
        cannons(s);
        s.look(HEAT_RAY.getX() + 6.5, Y + 3, HEAT_RAY.getZ() + 9.5, 180, 15);
        s.command("summon pig " + (HEAT_RAY.getX() + 7.5) + " " + Y + " " + (HEAT_RAY.getZ() + 0.5) + " {NoAI:1b}");
        s.server(level -> turbine(level, HEAT_RAY.west())).after(20).shot("m8_heat_ray");
        s.command("summon husk " + (LASER_GUN.getX() + 8.5) + " " + Y + " " + (LASER_GUN.getZ() + 0.5)
                + " {NoAI:1b,Health:200f,attributes:[{id:\"minecraft:max_health\",base:200}]}");
        s.look(LASER_GUN.getX() + 4.5, Y + 2, LASER_GUN.getZ() + 7.5, 180, 10);
        s.server(level -> {
            turbine(level, LASER_GUN.below().west());
            level.setBlockAndUpdate(LASER_GUN.below().west(2), Blocks.AIR.defaultBlockState());
        }).after(20).shot("m8_laser_gun");
        s.serverNote(level -> "laser gun beam " + ((LaserGunBlockEntity) level.getBlockEntity(LASER_GUN)).beam()
                + ", yaw " + ((LaserGunBlockEntity) level.getBlockEntity(LASER_GUN)).yaw() + ", sand now "
                + level.getBlockState(LASER_GUN.east(12)).getBlock());
        s.command("summon husk " + (GATLING_GUN.getX() + 9.5) + " " + Y + " " + (GATLING_GUN.getZ() + 0.5)
                + " {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:max_health\",base:500}]}");
        s.look(GATLING_GUN.getX() + 4.5, Y + 1.5, GATLING_GUN.getZ() + 5.5, 180, 10);
        s.server(level -> {
            turbine(level, GATLING_GUN.below().west());
            level.setBlockAndUpdate(GATLING_GUN.below().west(2), Blocks.AIR.defaultBlockState());
        }).after(30).shot("m8_gatling_gun");
        s.serverNote(level -> "gatling gun spin " + gatling(level).spin() + ", clip "
                + gatling(level).getItem(GatlingGunBlockEntity.CLIP).getCount() + ", husk health "
                + level.getEntitiesOfClass(Husk.class, new AABB(GATLING_GUN).inflate(16)).stream()
                        .map(Husk::getHealth).toList());
        s.look(GATLING_GUN.getX() + 0.5, Y + 2, GATLING_GUN.getZ() + 3.5, 180, 25);
        s.server(level -> MaterialScenes.player(level).openMenu(gatling(level))).after(20)
                .shot("m8_gatling_gun_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("summon husk " + (FREEZE_GUN.getX() + 8.5) + " " + Y + " " + (FREEZE_GUN.getZ() + 0.5)
                + " {NoAI:1b}");
        s.command("summon pig " + (FREEZE_GUN.getX() + 8.5) + " " + Y + " " + (FREEZE_GUN.getZ() + 1.5)
                + " {NoAI:1b}");
        s.look(FREEZE_GUN.getX() + 4.5, Y + 1.5, FREEZE_GUN.getZ() + 6.5, 180, 10);
        s.server(level -> {
            turbine(level, FREEZE_GUN.below().west());
            level.setBlockAndUpdate(FREEZE_GUN.below().west(2), Blocks.AIR.defaultBlockState());
        }).after(28).shot("m8_freeze_gun");
        s.serverNote(level -> "freeze gun snowballs " + ((FreezeGunBlockEntity) level.getBlockEntity(FREEZE_GUN))
                .getItem(0).getCount() + ", frozen " + level.getEntitiesOfClass(LivingEntity.class,
                        new AABB(FREEZE_GUN).inflate(12), e -> e.hasEffect(TorsionEffects.FROZEN)).size());
        s.command("summon vex " + (FLAK_GUN.getX() + 8.5) + " " + (Y + 7) + " " + (FLAK_GUN.getZ() + 0.5)
                + " {NoAI:1b,Health:200f,attributes:[{id:\"minecraft:max_health\",base:200}]}");
        s.look(FLAK_GUN.getX() + 3.5, Y + 1.5, FLAK_GUN.getZ() + 9.5, 170, -15);
        s.server(level -> {
            turbine(level, FLAK_GUN.below().west());
            level.setBlockAndUpdate(FLAK_GUN.below().west(2), Blocks.AIR.defaultBlockState());
        }).after(44).shot("m8_anti_aircraft_gun");
        s.serverNote(level -> {
            AntiAircraftGunBlockEntity be = (AntiAircraftGunBlockEntity) level.getBlockEntity(FLAK_GUN);
            return "anti-aircraft gun pitch " + be.pitch() + ", scrap " + be.getItem(0).getCount() + ", vex health "
                    + level.getEntitiesOfClass(Vex.class, new AABB(FLAK_GUN).inflate(12)).stream()
                            .map(Vex::getHealth).toList();
        });
        s.command("summon husk " + (RAILGUN.getX() + 9.5) + " " + Y + " " + (RAILGUN.getZ() + 0.5)
                + " {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:max_health\",base:500}],"
                + "equipment:{head:{id:\"minecraft:iron_helmet\"}}}");
        s.look(RAILGUN.getX() + 5.5, Y + 2, RAILGUN.getZ() + 9.5, 160, 10);
        s.server(level -> {
            turbine(level, RAILGUN.below().west());
            level.setBlockAndUpdate(RAILGUN.below().west(2), Blocks.AIR.defaultBlockState());
        }).after(26).shot("m8_railgun");
        s.serverNote(level -> "railgun rounds " + railgun(level).getItem(0).getCount() + ", glass left "
                + BlockPos.betweenClosedStream(new AABB(RAILGUN).inflate(14)).filter(
                        p -> level.getBlockState(p).is(Blocks.GLASS)).count() + ", husk "
                + level.getEntitiesOfClass(Husk.class, new AABB(RAILGUN).inflate(16)).stream()
                        .map(h -> h.getHealth() + " " + h.getItemBySlot(EquipmentSlot.HEAD)).toList());
        s.look(RAILGUN.getX() + 0.5, Y + 2, RAILGUN.getZ() + 3.5, 180, 25);
        s.server(level -> {
            for (int i = 0; i < RailgunRound.CLASSES; i++) {
                railgun(level).setItem(i, new ItemStack(TorsionItems.RAILGUN_ROUNDS.get(i).get(), 1 + i));
            }
            railgun(level).setItem(RailgunRound.CLASSES, new ItemStack(TorsionItems.EXPLOSIVE_SHELL.get(), 16));
            MaterialScenes.player(level).openMenu(railgun(level));
        }).after(20).shot("m8_railgun_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("summon husk " + (FLAME_TURRET.getX() + 9.5) + " " + Y + " " + (FLAME_TURRET.getZ() + 0.5)
                + " {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:max_health\",base:500}]}");
        s.look(FLAME_TURRET.getX() + 4.5, Y + 2, FLAME_TURRET.getZ() + 8.5, 175, 15);
        s.server(level -> {
            turbine(level, FLAME_TURRET.below().west());
            level.setBlockAndUpdate(FLAME_TURRET.below().west(2), Blocks.AIR.defaultBlockState());
        }).after(90).shot("m8_flame_turret");
        s.serverNote(level -> "flame turret fuel "
                + ((FlameTurretBlockEntity) level.getBlockEntity(FLAME_TURRET)).amount() + ", pitch "
                + ((FlameTurretBlockEntity) level.getBlockEntity(FLAME_TURRET)).pitch() + ", fires "
                + BlockPos.betweenClosedStream(new AABB(FLAME_TURRET).inflate(12)).filter(
                        p -> level.getBlockState(p).is(Blocks.FIRE)).count());
        s.command("summon husk " + (SONIC.getX() + 1.5) + " " + Y + " " + (SONIC.getZ() + 0.5) + " {NoAI:1b}");
        s.look(SONIC.getX() + 0.5, Y + 2.5, SONIC.getZ() + 5.5, 180, 25);
        s.server(level -> turbine(level, SONIC.west(2))).after(40).shot("m8_sonic_weapon");
        s.server(level -> MaterialScenes.player(level).openMenu((SonicWeaponBlockEntity) level.getBlockEntity(SONIC)))
                .after(20).shot("m8_sonic_weapon_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> {
            SonicWeaponBlockEntity be = (SonicWeaponBlockEntity) level.getBlockEntity(SONIC);
            return "sonic weapon volume " + be.volume(be.input().torque()) + ", husk blind, reeling "
                    + level.getEntitiesOfClass(Husk.class, new AABB(SONIC).inflate(3)).stream()
                            .map(e -> e.hasEffect(MobEffects.BLINDNESS) + " " + e.hasEffect(MobEffects.NAUSEA))
                            .toList();
        });
        s.command("summon husk " + (VAN_DE_GRAAFF.getX() + 5.5) + " " + Y + " " + (VAN_DE_GRAAFF.getZ() + 0.5)
                + " {NoAI:1b,Health:500f,attributes:[{id:\"minecraft:max_health\",base:500}]}");
        s.look(VAN_DE_GRAAFF.getX() + 3, Y + 2, VAN_DE_GRAAFF.getZ() + 6, 180, 15);
        s.server(level -> ProcessingScenes.engine(level, VAN_DE_GRAAFF.below().west())).after(13)
                .shot("m8_van_de_graaff");
        s.serverNote(level -> "van de graaff charge "
                + ((VanDeGraaffBlockEntity) level.getBlockEntity(VAN_DE_GRAAFF)).charge() + ", husk "
                + level.getEntitiesOfClass(Husk.class, new AABB(VAN_DE_GRAAFF).inflate(8)).stream()
                        .map(Husk::getHealth).toList());
        s.look(FIREWORK.getX() + 0.5, Y + 2, FIREWORK.getZ() + 5, 180, 20).shot("m8_firework_machine");
        s.look(FIREWORK.getX() + 0.5, Y + 2, FIREWORK.getZ() + 16, 180, -40);
        s.server(DefenceScenes::fireworkMachine).after(90).shot("m8_firework_machine_rocket");
        s.look(MUSIC_BOX.getX() + 0.5, Y + 1.5, MUSIC_BOX.getZ() + 3, 180, 35).shot("m8_music_box");
        s.server(level -> MaterialScenes.player(level).openMenu((MusicBoxBlockEntity) level.getBlockEntity(MUSIC_BOX)))
                .after(20).shot("m8_music_box_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> {
            MusicBoxBlockEntity be = (MusicBoxBlockEntity) level.getBlockEntity(MUSIC_BOX);
            return "music box notes " + be.channel(0).size() + " " + be.channel(1).size() + ", at "
                    + be.position(0);
        });
        s.look(GPR.getX() + 0.5, Y + 16, GPR.getZ() + 40, 180, 8).after(10).shot("m8_gpr");
        s.look(GPR.getX() + 0.5, GPR.getY() + 1.5, GPR.getZ() + 3.5, 180, 30);
        s.server(level -> MaterialScenes.player(level).openMenu((GprBlockEntity) level.getBlockEntity(GPR),
                buf -> buf.writeBlockPos(GPR))).after(50).shot("m8_gpr_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.serverNote(level -> "gpr range " + ((GprBlockEntity) level.getBlockEntity(GPR)).range());
        s.look(CAVES.getX() + 0.5, CAVES.getY() + 0.5, CAVES.getZ() + 48, 180, 0).after(20).shot("m8_cave_scanner");
        s.serverNote(level -> "cave scanner on " + ((CaveScannerBlockEntity) level.getBlockEntity(CAVE_SCANNER)).on()
                + ", scanning round " + ((CaveScannerBlockEntity) level.getBlockEntity(CAVE_SCANNER)).source());
        for (String mob : List.of("pig -6 -3", "pig -5 -2", "cow 2 -6", "husk 6 -10", "sheep -9 5")) {
            String[] at = mob.split(" ");
            s.command("summon " + at[0] + " " + (SPY_CAM.getX() + 0.5 + Integer.parseInt(at[1])) + " " + Y + " "
                    + (SPY_CAM.getZ() + 0.5 + Integer.parseInt(at[2])) + " {NoAI:1b,PersistenceRequired:1b}");
        }
        s.command("summon husk " + (CCTV.getX() + 0.5) + " " + Y + " " + (CCTV.getZ() - 6.5)
                + " {NoAI:1b,PersistenceRequired:1b,Rotation:[0f,0f]}");
        s.look(SPY_SCREEN.getX() + 5, Y + 4, SPY_SCREEN.getZ() + 9, 200, 18).after(10).shot("m8_cameras");
        s.look(CCTV.getX() + 2.5, CCTV.getY() + 0.5, CCTV.getZ() + 2.5, 135, 10).shot("m8_cctv");
        s.look(SPY_CAM.getX() + 3.5, SPY_CAM.getY() - 1, SPY_CAM.getZ() + 3.5, 135, -15).shot("m8_spy_cam");
        s.look(SPY_SCREEN.getX() + 0.5, Y + 1, SPY_SCREEN.getZ() + 3.5, 180, 10);
        s.server(level -> screen(level, SPY_SCREEN).activate(MaterialScenes.player(level))).after(40)
                .shot("m8_spy_cam_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(CCTV_SCREEN.getX() + 0.5, Y + 1, CCTV_SCREEN.getZ() + 3.5, 180, 10);
        s.server(level -> screen(level, CCTV_SCREEN).activate(MaterialScenes.player(level))).after(20)
                .shot("m8_cctv_view");
        s.serverNote(level -> "spy screen calls " + screen(level, SPY_SCREEN).live().map(c -> c.getBlockPos())
                + ", cctv screen calls " + screen(level, CCTV_SCREEN).live().map(c -> c.getBlockPos()));
        s.look(DISPLAY.getX() + 3.5, Y + 2.5, DISPLAY.getZ() + 9, 180, 0).after(10).shot("m8_display");
        s.look(PROJECTOR.getX() + 0.5, Y + 3, PROJECTOR.getZ() + 4, 180, 8).after(30).shot("m8_projector");
        s.server(level -> ((ProjectorBlockEntity) level.getBlockEntity(PROJECTOR))
                .setItem(0, new ItemStack(Items.CLOCK))).after(30).shot("m8_projector_clock");
        s.serverNote(level -> {
            ProjectorBlockEntity be = (ProjectorBlockEntity) level.getBlockEntity(PROJECTOR);
            return "projector on " + be.on() + ", wall " + be.wall() + ", showing " + be.shown();
        });
        s.look(EMP.getX() + 0.5, Y + 2, EMP.getZ() + 5, 180, 20).shot("m8_emp_loading");
        s.look(EMP.getX() + 0.5, Y + 6, EMP.getZ() + 24, 180, 12);
        s.server(level -> WorldScenes.retag(level, EMP, tag -> {
            tag.putLong("energy", EmpBlockEntity.FIRES_AT);
            tag.putInt("loading", 0);
        })).after(5).shot("m8_emp");
        s.serverNote(level -> "emp spent " + ((EmpBlockEntity) level.getBlockEntity(EMP)).spent() + ", struck "
                + ((EngineBlockEntity) level.getBlockEntity(EMP.west(2))).struck() + " "
                + ((EngineBlockEntity) level.getBlockEntity(EMP.east(2))).struck());
        s.serverNote(level -> "heat ray beam " + ((HeatRayBlockEntity) level.getBlockEntity(HEAT_RAY)).beam()
                + ", sand now " + level.getBlockState(HEAT_RAY.east(3)).getBlock() + ", stone now "
                + level.getBlockState(HEAT_RAY.east(5)).getBlock());
        s.look(SELF_DESTRUCT.getX() - 2.5, Y + 2, SELF_DESTRUCT.getZ() + 3.5, 225, 25).shot("m8_self_destruct");
        s.look(SELF_DESTRUCT.getX() - 14.5, Y + 9, SELF_DESTRUCT.getZ() + 14.5, 225, 25).after(20);
        s.server(level -> level.setBlockAndUpdate(SELF_DESTRUCT.west(), Blocks.AIR.defaultBlockState())).after(8);
        s.serverNote(level -> "self-destruct blasts " + (level.getBlockEntity(SELF_DESTRUCT)
                instanceof SelfDestructBlockEntity be ? be.blasts() : -1));
        s.shot("m8_self_destruct_blasts").after(60);
        s.serverNote(level -> "self-destruct there after: " + level.getBlockState(SELF_DESTRUCT));
        s.shot("m8_self_destruct_crater");
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
    }

    private static LaunchCannonBlockEntity cannon(ServerLevel level, BlockPos pos) {
        return (LaunchCannonBlockEntity) level.getBlockEntity(pos);
    }

    /* Seen from the east of each lane; loaded only now, the block cannon aimed once its drive has come up */
    private static void cannons(Script s) {
        s.look(TNT_CANNON.getX() + 20.5, Y + 8, TNT_CANNON.getZ() - 11.5, 90, 15);
        s.server(level -> cannon(level, TNT_CANNON).setItem(0, new ItemStack(Items.TNT, 3))).after(22);
        s.shot("m8_tnt_cannon").after(40).shot("m8_tnt_cannon_blast");
        s.serverNote(level -> "tnt cannon aimed at elevation " + cannon(level, TNT_CANNON).elevation() + ", speed "
                + cannon(level, TNT_CANNON).speed() + ", TNT left " + cannon(level, TNT_CANNON).getItem(0).getCount());
        s.look(TNT_CANNON.getX() + 0.5, Y + 2, TNT_CANNON.getZ() + 3.5, 180, 25);
        s.server(level -> MaterialScenes.player(level).openMenu(cannon(level, TNT_CANNON)))
                .after(20).shot("m8_tnt_cannon_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.look(BLOCK_CANNON.getX() + 16.5, Y + 6, BLOCK_CANNON.getZ() - 7.5, 90, 15);
        s.server(level -> {
            LaunchCannonBlockEntity be = cannon(level, BLOCK_CANNON);
            be.set(LaunchCannonBlockEntity.AZIMUTH, 270);
            be.set(LaunchCannonBlockEntity.ELEVATION, 50);
            be.set(LaunchCannonBlockEntity.SPEED, 12);
            be.setItem(0, new ItemStack(Items.SAND, 4));
            be.setItem(1, new ItemStack(Items.COBBLESTONE, 4));
        }).after(15).shot("m8_block_cannon").after(80).shot("m8_block_cannon_landed");
        s.serverNote(level -> "block cannon sand left " + cannon(level, BLOCK_CANNON).getItem(0).getCount()
                + ", cobblestone left " + cannon(level, BLOCK_CANNON).getItem(1).getCount());
        s.look(BLOCK_CANNON.getX() + 0.5, Y + 2, BLOCK_CANNON.getZ() + 3.5, 180, 25);
        s.server(level -> MaterialScenes.player(level).openMenu(cannon(level, BLOCK_CANNON)))
                .after(20).shot("m8_block_cannon_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
    }

    private static ItemStack coil(int charge) {
        ItemStack coil = new ItemStack(TorsionItems.TENSION_COIL.get());
        TensionCoilItem.setCharge(coil, charge);
        return coil;
    }

    private static void projector(ServerLevel level) {
        level.setBlockAndUpdate(PROJECTOR.south(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(PROJECTOR.south(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.NORTH));
        level.setBlockAndUpdate(PROJECTOR, TorsionBlocks.PROJECTOR.get().defaultBlockState()
                .setValue(ProjectorBlock.FACING, Direction.NORTH));
        for (BlockPos p : BlockPos.betweenClosed(PROJECTOR.offset(-3, 0, -8), PROJECTOR.offset(3, 4, -8))) {
            level.setBlockAndUpdate(p, Blocks.SMOOTH_STONE.defaultBlockState());
        }
        ProjectorBlockEntity be = (ProjectorBlockEntity) level.getBlockEntity(PROJECTOR);
        for (int i = 0; i < 3; i++) {
            ItemStack slide = new ItemStack(TorsionItems.SLIDE.get());
            slide.set(TorsionComponents.SLIDE, 12 + i);
            be.setItem(i, slide);
        }
    }

    private static void displays(ServerLevel level) {
        String[] text = {
            "TORSION DISPLAY. Hand it a written book and it shows the pages here, one after another. A dye"
                + " tints the screen, and glowstone dust brings back the argon blue. It runs as long as its"
                + " tension coil holds charge.",
            "SHIFT LOG. 06:00 boiler lit, steam at 0.3 MPa. 06:40 turbine up to speed, 4096 rad/s on the"
                + " main line. 07:15 gearbox oil topped up. 08:00 grinder fed ore, 112 dust out. 09:30 fan"
                + " belt slipping, tightened. 10:05 friction heater at 640 C, foundry pouring steel. 11:20"
                + " bedrock breaker 12 blocks down. 12:00 lunch. 12:45 clutch re-engaged after the jam on"
                + " line two. 13:30 pump primed, lava into the reservoir. 14:10 flywheel spun up for the"
                + " night shift. 15:00 hand over.",
        };
        List<BlockPos> at = List.of(DISPLAY, LONG_DISPLAY);
        for (int i = 0; i < at.size(); i++) {
            BlockPos pos = at.get(i);
            level.setBlockAndUpdate(pos, TorsionBlocks.DISPLAY.get().defaultBlockState()
                    .setValue(DisplayBlock.FACING, Direction.SOUTH));
            ((DisplayBlockEntity) level.getBlockEntity(pos)).setItem(0, coil(4096));
            String message = text[i];
            boolean tinted = i == 1;
            WorldScenes.retag(level, pos, tag -> {
                tag.putString("message", message);
                if (tinted) {
                    tag.putString("colour", "magenta");
                }
            });
        }
    }

    private static ScreenBlockEntity screen(ServerLevel level, BlockPos pos) {
        return (ScreenBlockEntity) level.getBlockEntity(pos);
    }

    private static void code(Container c, int from, DyeColor colour) {
        for (int i = 0; i < CameraBlockEntity.CODE; i++) {
            c.setItem(from + i, new ItemStack(Items.DYE.pick(colour)));
        }
    }

    private static void cameras(ServerLevel level) {
        for (BlockPos pos : List.of(SPY_SCREEN, CCTV_SCREEN)) {
            level.setBlockAndUpdate(pos.below().west(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(pos.below().west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                    .setValue(EngineBlock.FACING, Direction.EAST));
            level.setBlockAndUpdate(pos.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                    .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
            level.setBlockAndUpdate(pos, TorsionBlocks.SCREEN.get().defaultBlockState());
        }
        code(screen(level, SPY_SCREEN), 0, DyeColor.RED);
        code(screen(level, CCTV_SCREEN), 0, DyeColor.BLUE);
        DyeColor[] wool = {DyeColor.WHITE, DyeColor.ORANGE, DyeColor.LIGHT_BLUE, DyeColor.YELLOW};
        for (int i = 0; i < 4; i++) {
            BlockPos at = SPY_CAM.atY(Y - 1).offset(-12 + 7 * i, 0, -8);
            for (BlockPos p : BlockPos.betweenClosed(at, at.offset(4, 0, 4))) {
                level.setBlockAndUpdate(p, Blocks.WOOL.pick(wool[i]).defaultBlockState());
            }
        }
        BlockPos pond = SPY_CAM.atY(Y - 1).offset(4, 0, 4);
        for (BlockPos p : BlockPos.betweenClosed(pond, pond.offset(5, 0, 4))) {
            level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
        }
        level.setBlockAndUpdate(SPY_CAM.above(), Blocks.OAK_FENCE.defaultBlockState());
        level.setBlockAndUpdate(SPY_CAM.above(2), Blocks.OAK_PLANKS.defaultBlockState());
        level.setBlockAndUpdate(SPY_CAM, TorsionBlocks.SPY_CAM.get().defaultBlockState());
        CameraBlockEntity spy = (CameraBlockEntity) level.getBlockEntity(SPY_CAM);
        spy.setItem(0, coil(4096));
        code(spy, 1, DyeColor.RED);
        for (int y = Y; y < CCTV.getY(); y++) {
            level.setBlockAndUpdate(CCTV.atY(y), Blocks.STONE_BRICK_WALL.defaultBlockState());
        }
        level.setBlockAndUpdate(CCTV, TorsionBlocks.CCTV.get().defaultBlockState());
        CameraBlockEntity cctv = (CameraBlockEntity) level.getBlockEntity(CCTV);
        cctv.setItem(0, coil(4096));
        code(cctv, 1, DyeColor.BLUE);
        WorldScenes.retag(level, CCTV, tag -> {
            tag.putFloat("yaw", 180);
            tag.putFloat("pitch", 20);
        });
        for (BlockPos p : BlockPos.betweenClosed(CCTV.offset(-2, -3, -9), CCTV.offset(2, -2, -8))) {
            level.setBlockAndUpdate(p, Blocks.GOLD_BLOCK.defaultBlockState());
        }
    }

    /* Stone 35 blocks a side, wider than the scan, holding a round cave with a tunnel out of it and a pocket */
    private static void caves(ServerLevel level) {
        int r = CaveScannerBlockEntity.RANGE + 1;
        for (BlockPos p : BlockPos.betweenClosed(CAVES.offset(-r, -r, -r), CAVES.offset(r, r, r))) {
            int dx = p.getX() - CAVES.getX();
            int dy = p.getY() - CAVES.getY();
            int dz = p.getZ() - CAVES.getZ();
            boolean hollow = dx * dx + dy * dy + dz * dz <= 36
                    || dx >= 0 && dx <= 13 && Math.abs(dy + dx / 3) <= 1 && Math.abs(dz - dx / 2) <= 1
                    || (dx + 8) * (dx + 8) + (dy - 7) * (dy - 7) + (dz + 6) * (dz + 6) <= 9;
            level.setBlock(p, hollow ? Blocks.AIR.defaultBlockState() : Blocks.STONE.defaultBlockState(),
                    Block.UPDATE_CLIENTS);
        }
        level.setBlockAndUpdate(CAVE_SCANNER, TorsionBlocks.CAVE_SCANNER.get().defaultBlockState());
        ProcessingScenes.engine(level, CAVE_SCANNER.west());
        WorldScenes.retag(level, CAVE_SCANNER, tag -> tag.putIntArray("offset", new int[] {0, 40, 0}));
    }

    /* Ground under the GPR, along its slice: soil, stone and deepslate, with ores, a cave, water and lava */
    private static void ground(ServerLevel level) {
        for (int dx = -30; dx <= 30; dx++) {
            for (int dy = 1; dy <= 30; dy++) {
                int depth = dy + Math.floorMod(dx * 7, 3);
                BlockState b = depth <= 3 ? Blocks.DIRT.defaultBlockState()
                        : depth <= 18 ? Blocks.STONE.defaultBlockState() : Blocks.DEEPSLATE.defaultBlockState();
                double cave = Math.pow((dx + 10) / 7.0, 2) + Math.pow((dy - 12) / 4.0, 2);
                double pond = Math.pow((dx - 14) / 5.0, 2) + Math.pow((dy - 9) / 3.0, 2);
                double pool = Math.pow((dx - 2) / 6.0, 2) + Math.pow((dy - 26) / 2.0, 2);
                if (cave < 1) {
                    b = Blocks.AIR.defaultBlockState();
                } else if (pond < 1) {
                    b = Blocks.WATER.defaultBlockState();
                } else if (pool < 1) {
                    b = Blocks.LAVA.defaultBlockState();
                }
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(GPR.offset(dx, -dy, dz), dz == 0 || b.getFluidState().isEmpty() ? b
                            : Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        BlockState[] ores = {Blocks.COAL_ORE.defaultBlockState(), Blocks.IRON_ORE.defaultBlockState(),
            Blocks.GOLD_ORE.defaultBlockState(), Blocks.REDSTONE_ORE.defaultBlockState(),
            Blocks.DEEPSLATE_DIAMOND_ORE.defaultBlockState(), Blocks.DEEPSLATE_LAPIS_ORE.defaultBlockState()};
        int[][] veins = {{-22, 6}, {4, 8}, {22, 15}, {-4, 17}, {-16, 24}, {16, 27}};
        for (int i = 0; i < veins.length; i++) {
            for (int[] d : new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}, {2, 1}}) {
                for (int dz = -1; dz <= 1; dz++) {
                    level.setBlock(GPR.offset(veins[i][0] + d[0], -veins[i][1] - d[1], dz), ores[i],
                            Block.UPDATE_CLIENTS);
                }
            }
        }
        level.setBlock(GPR.offset(-10, -14, 0), Blocks.SPAWNER.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlockAndUpdate(GPR, TorsionBlocks.GPR.get().defaultBlockState().setValue(GprBlock.AXIS, Axis.X));
        ProcessingScenes.engine(level, GPR.west());
    }

    private static void build(ServerLevel level) {
        level.setBlockAndUpdate(SMOKE_DETECTOR.offset(3, -2, 0), Blocks.NETHERRACK.defaultBlockState());
        level.setBlockAndUpdate(SMOKE_DETECTOR.offset(3, -1, 0), Blocks.FIRE.defaultBlockState());
        level.setBlockAndUpdate(SMOKE_DETECTOR, TorsionBlocks.SMOKE_DETECTOR.get().defaultBlockState());
        ((SmokeDetectorBlockEntity) level.getBlockEntity(SMOKE_DETECTOR)).setItem(0, coil(64));
        level.setBlockAndUpdate(SMOKE_DETECTOR.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(SMOKE_DETECTOR.west(), Blocks.REDSTONE_LAMP.defaultBlockState());
        level.setBlockAndUpdate(PARTICLE_EMITTER, TorsionBlocks.PARTICLE_EMITTER.get().defaultBlockState());
        ParticleEmitterBlockEntity emitter = (ParticleEmitterBlockEntity) level.getBlockEntity(PARTICLE_EMITTER);
        emitter.setItem(0, coil(64));
        emitter.press(ParticleEmitterBlockEntity.PARTICLES.indexOf(ParticleTypes.FLAME));
        ProcessingScenes.turnedUp(level, PLAYER_DETECTOR, TorsionBlocks.PLAYER_DETECTOR.get());
        level.setBlockAndUpdate(PLAYER_DETECTOR, TorsionBlocks.PLAYER_DETECTOR.get().defaultBlockState());
        level.setBlockAndUpdate(PLAYER_DETECTOR.east(), Blocks.REDSTONE_LAMP.defaultBlockState());
        ProcessingScenes.turnedUp(level, MOB_RADAR, TorsionBlocks.MOB_RADAR.get());
        for (BlockPos p : List.of(LANDMINE, TROD_MINE)) {
            level.setBlockAndUpdate(p, TorsionBlocks.LANDMINE.get().defaultBlockState());
            LandmineBlockEntity mine = (LandmineBlockEntity) level.getBlockEntity(p);
            mine.setItem(0, coil(TensionCoilItem.MAX_CHARGE));
            mine.setItem(LandmineBlockEntity.POWDER, new ItemStack(Items.GUNPOWDER));
            mine.setItem(LandmineBlockEntity.POWDER + 1, new ItemStack(Items.GUNPOWDER));
        }
        LandmineBlockEntity trod = (LandmineBlockEntity) level.getBlockEntity(TROD_MINE);
        trod.setItem(LandmineBlockEntity.MODIFIERS, new ItemStack(Items.GLASS));
        trod.setItem(LandmineBlockEntity.MODIFIERS + 1, new ItemStack(Items.BLAZE_POWDER));
        dome(level, FORCE_FIELD, TorsionBlocks.FORCE_FIELD.get(), 6);
        dome(level, CONTAINMENT, TorsionBlocks.CONTAINMENT.get(), 4);
        ProcessingScenes.engine(level, ARROW_GUN.west());
        level.setBlockAndUpdate(ARROW_GUN, TorsionBlocks.ARROW_GUN.get().defaultBlockState()
                .setValue(ArrowGunBlock.FACING, Direction.EAST));
        ((ArrowGunBlockEntity) level.getBlockEntity(ARROW_GUN)).setItem(0, new ItemStack(Items.ARROW, 64));
        ProcessingScenes.engine(level, AIR_GUN.west(2));
        WorldScenes.gearbox(level, AIR_GUN.west(), Direction.EAST, 4, ShaftMaterial.STEEL);
        level.setBlockAndUpdate(AIR_GUN, TorsionBlocks.AIR_GUN.get().defaultBlockState()
                .setValue(AirGunBlock.FACING, Direction.EAST));
        for (BlockPos p : List.of(TNT_CANNON, BLOCK_CANNON)) {
            ProcessingScenes.engine(level, p.west());
        }
        level.setBlockAndUpdate(TNT_CANNON, TorsionBlocks.TNT_CANNON.get().defaultBlockState());
        LaunchCannonBlockEntity tnt = cannon(level, TNT_CANNON);
        tnt.set(LaunchCannonBlockEntity.TARGET_X, TNT_CANNON.getX());
        tnt.set(LaunchCannonBlockEntity.TARGET_Y, Y);
        tnt.set(LaunchCannonBlockEntity.TARGET_Z, TNT_CANNON.getZ() - CANNON_RANGE);
        tnt.set(LaunchCannonBlockEntity.AIMED, 1);
        level.setBlockAndUpdate(BLOCK_CANNON, TorsionBlocks.BLOCK_CANNON.get().defaultBlockState());
        level.setBlockAndUpdate(HEAT_RAY, TorsionBlocks.HEAT_RAY.get().defaultBlockState()
                .setValue(HeatRayBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(HEAT_RAY.east(3), Blocks.SAND.defaultBlockState());
        level.setBlockAndUpdate(HEAT_RAY.east(5), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(HEAT_RAY.east(11), Blocks.OBSIDIAN.defaultBlockState());
        level.setBlockAndUpdate(LASER_GUN.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(LASER_GUN, TorsionBlocks.LASER_GUN.get().defaultBlockState());
        WorldScenes.retag(level, LASER_GUN, tag -> tag.putFloat("yaw", 90));
        level.setBlockAndUpdate(LASER_GUN.east(12), Blocks.SAND.defaultBlockState());
        level.setBlockAndUpdate(HUNG_LASER.above(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(GATLING_GUN.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(GATLING_GUN, TorsionBlocks.GATLING_GUN.get().defaultBlockState());
        WorldScenes.retag(level, GATLING_GUN, tag -> tag.putFloat("yaw", 90));
        for (int i = 0; i < 12; i++) {
            gatling(level).setItem(i, new ItemStack(TorsionItems.named("ball_bearing"), 64 - i * 5));
        }
        gatling(level).setItem(GatlingGunBlockEntity.CLIP, new ItemStack(TorsionItems.named("ball_bearing"), 64));
        level.setBlockAndUpdate(FREEZE_GUN.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(FREEZE_GUN, TorsionBlocks.FREEZE_GUN.get().defaultBlockState());
        WorldScenes.retag(level, FREEZE_GUN, tag -> tag.putFloat("yaw", 90));
        FreezeGunBlockEntity freeze = (FreezeGunBlockEntity) level.getBlockEntity(FREEZE_GUN);
        freeze.setItem(0, new ItemStack(Items.SNOWBALL, 16));
        freeze.setItem(1, new ItemStack(Items.ICE, 4));
        level.setBlockAndUpdate(FLAK_GUN.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(FLAK_GUN, TorsionBlocks.ANTI_AIRCRAFT_GUN.get().defaultBlockState());
        WorldScenes.retag(level, FLAK_GUN, tag -> tag.putFloat("yaw", 90));
        ((AntiAircraftGunBlockEntity) level.getBlockEntity(FLAK_GUN)).setItem(0,
                new ItemStack(TorsionItems.SCRAP.get(), 64));
        level.setBlockAndUpdate(RAILGUN.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(RAILGUN, TorsionBlocks.RAILGUN.get().defaultBlockState());
        WorldScenes.retag(level, RAILGUN, tag -> tag.putFloat("yaw", 90));
        railgun(level).setItem(0, new ItemStack(TorsionItems.RAILGUN_ROUNDS.get(3).get(), 16));
        for (int i = 12; i < RailgunRound.CLASSES; i++) {
            railgun(level).setItem(i - 11, new ItemStack(TorsionItems.RAILGUN_ROUNDS.get(i).get(), 16));
        }
        for (BlockPos p : BlockPos.betweenClosed(RAILGUN.offset(12, 0, -2), RAILGUN.offset(12, 2, 2))) {
            level.setBlockAndUpdate(p, Blocks.GLASS.defaultBlockState());
        }
        for (BlockPos p : BlockPos.betweenClosed(RAILGUN.offset(13, 0, -1), RAILGUN.offset(13, 3, 1))) {
            level.setBlockAndUpdate(p, Blocks.OAK_LOG.defaultBlockState());
        }
        level.setBlockAndUpdate(FLAME_TURRET.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(FLAME_TURRET, TorsionBlocks.FLAME_TURRET.get().defaultBlockState());
        level.setBlockAndUpdate(FIREWORK, TorsionBlocks.FIREWORK_MACHINE.get().defaultBlockState());
        FireworkMachineBlockEntity firework = (FireworkMachineBlockEntity) level.getBlockEntity(FIREWORK);
        Item[] fill = {Items.GUNPOWDER, Items.PAPER, Items.DYE.red(), Items.DYE.yellow(), Items.DYE.lightBlue(),
            Items.FIRE_CHARGE, Items.GOLD_NUGGET, Items.GLOWSTONE_DUST, Items.DIAMOND};
        for (int i = 0; i < fill.length; i++) {
            firework.setItem(i, new ItemStack(fill[i], 64));
        }
        ground(level);
        caves(level);
        level.setBlockAndUpdate(MUSIC_BOX, TorsionBlocks.MUSIC_BOX.get().defaultBlockState());
        ((MusicBoxBlockEntity) level.getBlockEntity(MUSIC_BOX)).loadDemo();
        WorldScenes.retag(level, MUSIC_BOX, tag -> tag.putBoolean("once", false));
        cameras(level);
        displays(level);
        projector(level);
        ProcessingScenes.engine(level, EMP.west(2));
        level.setBlockAndUpdate(EMP.east(2), TorsionBlocks.WIND_ENGINE.get().defaultBlockState());
        level.setBlockAndUpdate(EMP, TorsionBlocks.EMP.get().defaultBlockState());
        level.setBlockAndUpdate(VAN_DE_GRAAFF.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(VAN_DE_GRAAFF, TorsionBlocks.VAN_DE_GRAAFF.get().defaultBlockState());
        level.setBlockAndUpdate(SONIC.west(), TorsionBlocks.GEARBOXES.get(ShaftMaterial.BEDROCK).get()
                .defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack ratio = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.BEDROCK).get());
        ratio.set(TorsionComponents.RATIO, 16);
        level.getBlockEntity(SONIC.west()).applyComponentsFromItemStack(ratio);
        level.setBlockAndUpdate(SONIC, TorsionBlocks.SONIC_WEAPON.get().defaultBlockState());
        ((SonicWeaponBlockEntity) level.getBlockEntity(SONIC)).setDecibels(SonicWeaponBlockEntity.MAX_DECIBELS);
        WorldScenes.retag(level, FLAME_TURRET, tag -> {
            tag.putFloat("yaw", 90);
            tag.putString("fluid", "torsion:jet_fuel");
            tag.putInt("amount", FlameTurretBlockEntity.CAPACITY);
        });
        level.setBlockAndUpdate(HUNG_LASER, TorsionBlocks.LASER_GUN.get().defaultBlockState()
                .setValue(TurretBlock.HANGING, true));
        ProcessingScenes.engine(level, SELF_DESTRUCT.west());
        level.setBlockAndUpdate(SELF_DESTRUCT, TorsionBlocks.SELF_DESTRUCT.get().defaultBlockState());
    }

    /* A gas turbine facing east, fuelled and already up to speed */
    private static void turbine(ServerLevel level, BlockPos turbine) {
        level.setBlockAndUpdate(turbine, TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        ((EngineBlockEntity) level.getBlockEntity(turbine)).use(new ItemStack(TorsionFluids.JET_FUEL.bucket().get()),
                MaterialScenes.player(level), InteractionHand.OFF_HAND);
        WorldScenes.retag(level, turbine, tag -> tag.putIntArray("output",
                new int[] {EngineType.GAS_TURBINE.torque(), EngineType.GAS_TURBINE.omega()}));
    }

    private static void dome(ServerLevel level, BlockPos pos, Block block, int radius) {
        turbine(level, pos.below().west());
        level.setBlockAndUpdate(pos.below(), TorsionBlocks.BEVEL_GEARS.get().defaultBlockState()
                .setValue(BevelGearBlock.INPUT, Direction.WEST).setValue(BevelGearBlock.FACING, Direction.UP));
        level.setBlockAndUpdate(pos, block.defaultBlockState());
        ((DomeBlockEntity) level.getBlockEntity(pos)).setRange(radius);
    }

    private static GatlingGunBlockEntity gatling(ServerLevel level) {
        return (GatlingGunBlockEntity) level.getBlockEntity(GATLING_GUN);
    }

    private static RailgunBlockEntity railgun(ServerLevel level) {
        return (RailgunBlockEntity) level.getBlockEntity(RAILGUN);
    }

    /* A gas turbine started up to the west of the firework machine */
    private static void fireworkMachine(ServerLevel level) {
        BlockPos turbine = FIREWORK.west();
        level.setBlockAndUpdate(turbine, TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        for (int i = 0; i < 4; i++) {
            ((EngineBlockEntity) level.getBlockEntity(turbine)).use(new ItemStack(TorsionFluids.JET_FUEL.bucket()
                    .get()), MaterialScenes.player(level), InteractionHand.OFF_HAND);
        }
        WorldScenes.retag(level, turbine, tag -> tag.putIntArray("output", new int[] {1024, 65536}));
    }
}
