/*
 * The handbook's contents: chapters of pages, each page a note on how
 * things work or the blocks and items it covers
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import java.util.List;

import dev.execant.torsion.Torsion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class Handbook {
    public static final String KEY = "handbook.torsion.";

    /**
     * A page, its text under {@code handbook.torsion.page.<key>}. A titled
     * page takes its title from that key's {@code .title}, the others the
     * name of their icon; {@code covers} are the item ids it tells of.
     */
    public record Page(String key, String icon, List<String> covers, boolean titled) {
        public Component title() {
            return titled ? Component.translatable(KEY + "page." + key + ".title")
                    : new ItemStack(Handbook.icon(icon)).getHoverName();
        }

        public Component text() {
            return Component.translatable(KEY + "page." + key);
        }
    }

    public record Chapter(String name, String icon, List<Page> pages) {
        public Component title() {
            return Component.translatable(KEY + "chapter." + name);
        }

        public Component intro() {
            return Component.translatable(KEY + "chapter." + name + ".intro");
        }
    }

    public static final List<Chapter> CHAPTERS = List.of(
            chapter("basics", "power_gauge",
                    note("power", "power_gauge"),
                    note("carrying", "steel_shaft"),
                    note("making", "engineering_bench"),
                    note("heat", "cooling_fin"),
                    note("wear", "lubricant_bucket"),
                    note("sound", "minecraft:white_wool"),
                    note("redstone", "redstone_upgrade"),
                    note("enchanting", "minecraft:enchanted_book")),
            chapter("engines", "dc_engine",
                    item("dc_engine"), item("wind_engine"), item("steam_engine"), item("ac_engine"),
                    item("hydrokinetic_engine"), item("gasoline_engine"), item("performance_engine"),
                    item("microturbine"), item("gas_turbine"), item("engine_control_unit"),
                    family("solar", "solar_tower", "solar_tower", "solar_mirror"),
                    family("engine_upgrades", "performance_upgrade", "performance_upgrade",
                            "afterburner_upgrade"),
                    family("integrated_gearbox", "integrated_gearbox_4", "integrated_gearbox_housing",
                            "integrated_gearbox_2", "integrated_gearbox_4", "integrated_gearbox_8",
                            "integrated_gearbox_16")),
            chapter("converters", "magnetostatic_engine",
                    item("magnetostatic_engine"),
                    family("magnetostatic_upgrades", "magnetostatic_upgrade_1", "magnetostatic_upgrade_1",
                            "magnetostatic_upgrade_2", "magnetostatic_upgrade_3", "magnetostatic_upgrade_4",
                            "magnetostatic_upgrade_5", "efficiency_upgrade"),
                    item("dynamo"), item("flux_upgrade")),
            chapter("transmission", "steel_gearbox",
                    family("shafts", "steel_shaft", "wood_shaft", "stone_shaft", "steel_shaft",
                            "tungsten_shaft", "diamond_shaft", "bedrock_shaft"),
                    item("cross_shaft"),
                    family("gearboxes", "steel_gearbox", "wood_gearbox", "stone_gearbox", "steel_gearbox",
                            "tungsten_gearbox", "diamond_gearbox", "bedrock_gearbox"),
                    item("bevel_gears"), item("clutch"), item("worm_gearbox"), item("high_ratio_gearbox"),
                    item("cvt"),
                    family("flywheels", "iron_flywheel", "wood_flywheel", "stone_flywheel", "iron_flywheel",
                            "gold_flywheel", "tungsten_flywheel", "depleted_uranium_flywheel",
                            "bedrock_flywheel"),
                    family("spring_accumulators", "spring_accumulator", "spring_accumulator",
                            "bedrock_spring_accumulator"),
                    item("coil_winder"),
                    family("belts", "pulley", "pulley", "takeoff_pulley", "sprocket", "drive_belt",
                            "drive_chain"),
                    item("splitter"), item("distribution_clutch"), item("selector_clutch"),
                    family("power_bus", "power_bus", "power_bus", "bus_controller"),
                    item("dynamometer")),
            chapter("workshop", "engineering_bench",
                    item("foundry"), item("engineering_bench"), item("heater"), item("friction_heater"),
                    item("cooling_fin"), item("magnetizer")),
            chapter("processing", "grinder",
                    item("grinder"), item("extractor"), item("centrifuge"), item("compactor"),
                    item("pulse_jet_furnace"), item("lava_furnace"), item("fermenter"), item("fractionator"),
                    item("drop_processor"), item("wetter"), item("crystallizer"), item("drying_bed"),
                    item("grindstone"), item("rock_melter"), item("obsidian_maker"), item("refrigerator"),
                    item("aggregator")),
            chapter("piping", "pipe",
                    family("pipes", "pipe", "pipe", "fuel_line", "hose", "bedrock_pipe"),
                    family("fittings", "valve_pipe", "valve_pipe", "bypass_pipe", "separator_pipe",
                            "suction_pipe"),
                    item("pipe_pump"), item("pump"), item("reservoir"), item("bucket_filler"),
                    item("filling_station"), item("fuel_tank"), item("spiller"), item("spillway"),
                    family("fluids", "lubricant_bucket", "lubricant_bucket", "ethanol_bucket",
                            "jet_fuel_bucket", "liquid_nitrogen_bucket", "poison_bucket")),
            chapter("farming", "fan",
                    item("fan"), item("sprinkler"), item("lawn_sprinkler"), item("hydrator"),
                    item("fertilizer"), item("woodcutter"), item("defoliator"), item("aerosolizer"),
                    item("mob_harvester"), item("auto_breeder"), item("bait_box"), item("spawner_controller"),
                    family("canola", "canola_seeds", "canola_seeds", "dense_canola_seeds", "canola_husks"),
                    item("composter")),
            chapter("building", "borer",
                    item("borer"), item("sonic_borer"), item("bedrock_breaker"), item("pile_driver"),
                    item("block_filler"), item("line_builder"), item("terraformer"), item("weather_controller"),
                    item("chunk_loader"), item("area_igniter")),
            chapter("light", "floodlight",
                    item("floodlight"), item("light_bridge"), item("beam_mirror"), item("lamp")),
            chapter("logistics", "sorting_machine",
                    item("sorting_machine"), item("item_filter"), item("vacuum"), item("item_cannon"),
                    item("scalable_chest"), item("item_refresher"), item("item_pump"), item("auto_crafter")),
            chapter("surveying", "mob_radar",
                    item("cave_scanner"), item("gpr"), item("mob_radar"), item("player_detector"),
                    family("cameras", "cctv", "cctv", "spy_cam", "screen"), item("smoke_detector")),
            chapter("display", "projector",
                    item("display"), item("projector"), item("music_box"), item("particle_emitter"),
                    item("firework_machine"), item("decorative_tank")),
            chapter("defence", "landmine",
                    item("landmine"), item("air_gun"), item("arrow_gun"),
                    family("domes", "force_field", "force_field", "containment"),
                    family("cannons", "tnt_cannon", "tnt_cannon", "block_cannon", "target_designator"),
                    item("heat_ray"),
                    family("turrets", "laser_gun", "laser_gun", "gatling_gun", "freeze_gun",
                            "anti_aircraft_gun", "flame_turret", "cannon_key"),
                    item("railgun"), item("sonic_weapon"), item("van_de_graaff"), item("emp"),
                    item("self_destruct")),
            chapter("tools", "screwdriver",
                    item("screwdriver"), item("power_gauge"),
                    family("steel_tools", "steel_pickaxe", "steel_pickaxe", "steel_axe", "steel_shovel",
                            "steel_sword", "steel_hoe", "steel_shears", "steel_sickle", "steel_helmet",
                            "steel_chestplate", "steel_leggings", "steel_boots"),
                    family("bedrock_tools", "bedrock_pickaxe", "bedrock_pickaxe", "bedrock_axe",
                            "bedrock_shovel", "bedrock_sword", "bedrock_hoe", "bedrock_shears", "bedrock_sickle"),
                    family("bedrock_armour", "bedrock_chestplate", "bedrock_helmet", "bedrock_chestplate",
                            "bedrock_leggings", "bedrock_boots"),
                    family("tension_coils", "tension_coil", "tension_coil", "bedrock_coil"),
                    family("instruments", "range_finder", "range_finder", "ultrasound", "motion_tracker"),
                    family("spring_tools", "gravel_gun", "hand_vacuum", "stun_gun", "gravel_gun",
                            "fireball_launcher", "hand_pump", "handheld_piston"),
                    family("goggles", "io_goggles", "night_vision_goggles", "io_goggles"),
                    family("spring_boots", "spring_boots", "spring_boots", "bedrock_spring_boots"),
                    family("jetpacks", "jetpack", "jetpack", "steel_jetpack", "bedrock_jetpack"),
                    item("ethanol_minecart"), item("hand_crafter"), item("crafting_pattern"),
                    family("spawners", "spawner", "spawner")),
            chapter("materials", "steel_ingot",
                    family("steel", "steel_ingot", "steel_ingot", "steel_block", "spring_steel_ingot", "scrap",
                            "iron_scrap"),
                    family("tungsten", "tungsten_ingot", "tungsten_flakes", "tungsten_ingot",
                            "spring_tungsten_ingot"),
                    family("bedrock_alloy", "bedrock_alloy_ingot", "bedrock_dust", "bedrock_alloy_ingot",
                            "bedrock_alloy_block"),
                    family("carbon", "anthracite", "coke", "coke_block", "anthracite", "anthracite_block",
                            "prismane", "lonsdaleite", "lonsdaleite_block"),
                    family("metals", "silver_ingot", "silver_flakes", "silver_ingot", "aluminum_flakes",
                            "aluminum_ingot", "aluminum_powder", "silumin_ingot", "red_gold_dust", "red_gold_ingot",
                            "silicon_dust", "silicon"),
                    family("ores", "iron_ore_flakes", "iron_ore_dust", "iron_ore_slurry", "iron_ore_solution",
                            "iron_ore_flakes"),
                    family("parts", "steel_gear", "steel_rod", "steel_gear", "steel_gear_unit_2", "steel_bearing",
                            "steel_shaft_core", "base_panel", "machine_mount", "ball_bearing", "worm_gear"),
                    family("components", "impeller", "impeller", "compressor", "turbine", "combustor", "diffuser",
                            "circuit_board", "lcd_screen", "power_module"),
                    family("byproducts", "sawdust", "sawdust", "salt", "tar", "coal_dust", "netherrack_dust",
                            "silver_iodide", "ammonium_nitrate", "sludge", "filtered_sludge", "yeast", "flour",
                            "compost"),
                    family("blast_proof", "blast_glass", "blast_glass", "blast_pane", "blast_shielding")));

    private Handbook() {
    }

    /** The item an icon id names, in Torsion's namespace unless it gives one. */
    public static Item icon(String id) {
        return BuiltInRegistries.ITEM.getValue(id.contains(":") ? Identifier.parse(id) : Torsion.id(id));
    }

    private static Chapter chapter(String name, String icon, Page... pages) {
        return new Chapter(name, icon, List.of(pages));
    }

    private static Page item(String id) {
        return new Page(id, id, List.of(id), false);
    }

    private static Page family(String key, String icon, String... covers) {
        return new Page(key, icon, List.of(covers), true);
    }

    private static Page note(String key, String icon) {
        return new Page(key, icon, List.of(), true);
    }
}
