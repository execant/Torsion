/*
 * Item registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.decor.DecorativeTankItem;
import dev.execant.torsion.defence.CannonKeyItem;
import dev.execant.torsion.defence.RailgunRound;
import dev.execant.torsion.engine.IntegratedGearboxItem;
import dev.execant.torsion.farming.DenseCanolaSeedsItem;
import dev.execant.torsion.gear.BedrockArmourItem;
import dev.execant.torsion.gear.BedrockAxe;
import dev.execant.torsion.gear.BedrockGear;
import dev.execant.torsion.gear.BedrockHoe;
import dev.execant.torsion.gear.BedrockJetpackItem;
import dev.execant.torsion.gear.BedrockPickaxe;
import dev.execant.torsion.gear.BedrockShears;
import dev.execant.torsion.gear.BedrockShovel;
import dev.execant.torsion.gear.BedrockSickle;
import dev.execant.torsion.gear.BedrockSpringBootsItem;
import dev.execant.torsion.gear.BedrockSword;
import dev.execant.torsion.gear.Jetpack;
import dev.execant.torsion.gear.JetpackItem;
import dev.execant.torsion.gear.NightVisionGogglesItem;
import dev.execant.torsion.gear.SickleItem;
import dev.execant.torsion.gear.SpringBootsItem;
import dev.execant.torsion.gear.SteelGear;
import dev.execant.torsion.item.FuelTankItem;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.item.HandbookItem;
import dev.execant.torsion.processing.ExtractorOre;
import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.item.ScrewdriverItem;
import dev.execant.torsion.item.ShaftCoreItem;
import dev.execant.torsion.item.SpawnerItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.UpgradeItem;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionEntities;
import dev.execant.torsion.tool.CraftingPatternItem;
import dev.execant.torsion.tool.FireballLauncherItem;
import dev.execant.torsion.tool.GravelGunItem;
import dev.execant.torsion.tool.HandCrafterItem;
import dev.execant.torsion.tool.HandPumpItem;
import dev.execant.torsion.tool.HandheldPistonItem;
import dev.execant.torsion.tool.MotionTrackerItem;
import dev.execant.torsion.tool.RangeFinderItem;
import dev.execant.torsion.tool.StunGunItem;
import dev.execant.torsion.tool.TargetDesignatorItem;
import dev.execant.torsion.tool.TileSelectorItem;
import dev.execant.torsion.tool.UltrasoundItem;
import dev.execant.torsion.tool.VacuumItem;
import dev.execant.torsion.transmission.FlywheelMaterial;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.GearboxItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Torsion.MODID);

    /** Materials, crafting parts and storage blocks, in creative tab order. */
    public static final List<DeferredItem<? extends Item>> INGREDIENTS = new ArrayList<>();
    private static final Map<String, DeferredItem<Item>> NAMED = new HashMap<>();

    /** Tools, weapons and armour after the screwdriver and gauge, in creative tab order. */
    public static final List<DeferredItem<? extends Item>> GEAR = new ArrayList<>();

    public static final DeferredItem<ScrewdriverItem> SCREWDRIVER =
            ITEMS.registerItem("screwdriver", ScrewdriverItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<PowerGaugeItem> POWER_GAUGE =
            ITEMS.registerItem("power_gauge", PowerGaugeItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<HandbookItem> HANDBOOK =
            ITEMS.registerItem("handbook", HandbookItem::new, p -> p.stacksTo(1));
    public static final DeferredItem<SpawnerItem> SPAWNER = ITEMS.registerItem("spawner", SpawnerItem::new);

    public static final DeferredItem<Item> STEEL_PICKAXE =
            gear("steel_pickaxe", SteelGear.Pickaxe::new, p -> p.pickaxe(SteelGear.TOOLS, 1, -2.8F));
    public static final DeferredItem<Item> STEEL_AXE = gear("steel_axe", SteelGear.Axe::new, p -> p);
    public static final DeferredItem<Item> STEEL_SHOVEL =
            gear("steel_shovel", p -> new ShovelItem(SteelGear.TOOLS, 1.5F, -3, p), p -> p);
    /* The hoe and sword keep iron's blow; only the other tools strike harder */
    public static final DeferredItem<Item> STEEL_HOE =
            gear("steel_hoe", p -> new HoeItem(SteelGear.TOOLS, -3, -1, p), p -> p);
    public static final DeferredItem<Item> STEEL_SWORD =
            gear("steel_sword", Item::new, p -> p.sword(SteelGear.TOOLS, 2, -2.4F));
    public static final DeferredItem<Item> STEEL_SHEARS = gear("steel_shears", ShearsItem::new,
            p -> p.durability(SteelGear.DURABILITY).repairable(SteelGear.INGOTS)
                    .component(DataComponents.TOOL, ShearsItem.createToolProperties()));
    public static final DeferredItem<Item> STEEL_SICKLE = gear("steel_sickle", p -> new SickleItem(4, 4, 4, 4, p),
            p -> p.durability(SteelGear.DURABILITY).repairable(SteelGear.INGOTS).enchantable(14)
                    .attributes(SickleItem.attributes(4)));
    public static final DeferredItem<Item> STEEL_HELMET = armour("steel_helmet", SteelGear.ARMOUR, ArmorType.HELMET);
    public static final DeferredItem<Item> STEEL_CHESTPLATE =
            armour("steel_chestplate", SteelGear.ARMOUR, ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> STEEL_LEGGINGS =
            armour("steel_leggings", SteelGear.ARMOUR, ArmorType.LEGGINGS);
    public static final DeferredItem<Item> STEEL_BOOTS = armour("steel_boots", SteelGear.ARMOUR, ArmorType.BOOTS);
    public static final DeferredItem<Item> BEDROCK_PICKAXE = bedrock("bedrock_pickaxe", BedrockPickaxe::new,
            p -> p.attributes(BedrockGear.blow(5, -2.8F)));
    public static final DeferredItem<Item> BEDROCK_AXE = bedrock("bedrock_axe", BedrockAxe::new, p -> p);
    public static final DeferredItem<Item> BEDROCK_SHOVEL = bedrock("bedrock_shovel", BedrockShovel::new, p -> p);
    public static final DeferredItem<Item> BEDROCK_HOE = bedrock("bedrock_hoe", BedrockHoe::new, p -> p);
    public static final DeferredItem<Item> BEDROCK_SWORD = bedrock("bedrock_sword", BedrockSword::new,
            p -> p.sword(BedrockGear.TOOLS, BedrockSword.DAMAGE, -2.4F));
    public static final DeferredItem<Item> BEDROCK_SHEARS = bedrock("bedrock_shears", BedrockShears::new,
            p -> p.component(DataComponents.TOOL, ShearsItem.createToolProperties()));
    public static final DeferredItem<Item> BEDROCK_SICKLE = bedrock("bedrock_sickle", BedrockSickle::new,
            p -> p.attributes(SickleItem.attributes(6)));
    public static final DeferredItem<Item> BEDROCK_HELMET = bedrockArmour("bedrock_helmet", ArmorType.HELMET);
    public static final DeferredItem<Item> BEDROCK_CHESTPLATE =
            bedrockArmour("bedrock_chestplate", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> BEDROCK_LEGGINGS = bedrockArmour("bedrock_leggings", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> BEDROCK_BOOTS = bedrockArmour("bedrock_boots", ArmorType.BOOTS);
    public static final DeferredItem<Item> RANGE_FINDER = gear("range_finder", RangeFinderItem::new, p -> p);
    public static final DeferredItem<Item> ULTRASOUND = gear("ultrasound", UltrasoundItem::new, p -> p);
    public static final DeferredItem<Item> MOTION_TRACKER = gear("motion_tracker", MotionTrackerItem::new, p -> p);
    public static final DeferredItem<Item> NIGHT_VISION_GOGGLES =
            gear("night_vision_goggles", NightVisionGogglesItem::new, p -> p);
    public static final DeferredItem<Item> SPRING_BOOTS = gear("spring_boots", SpringBootsItem::new, p -> p);
    public static final DeferredItem<Item> PERFORMANCE_UPGRADE = upgrade("performance_upgrade");
    public static final DeferredItem<Item> AFTERBURNER_UPGRADE = upgrade("afterburner_upgrade");
    public static final DeferredItem<Item> REDSTONE_UPGRADE = upgrade("redstone_upgrade");
    /** Magnetostatic engine tiers 1 to 5, in order. */
    public static final List<DeferredItem<Item>> MAGNETOSTATIC_UPGRADES = IntStream.rangeClosed(1, 5)
            .mapToObj(n -> upgrade("magnetostatic_upgrade_" + n)).toList();
    public static final DeferredItem<Item> EFFICIENCY_UPGRADE = upgrade("efficiency_upgrade");
    public static final DeferredItem<Item> FLUX_UPGRADE = upgrade("flux_upgrade");
    public static final DeferredItem<Item> INTEGRATED_GEARBOX_HOUSING =
            integratedGearbox("integrated_gearbox_housing", 0);
    public static final DeferredItem<Item> INTEGRATED_GEARBOX_2 = integratedGearbox("integrated_gearbox_2", 2);
    public static final DeferredItem<Item> INTEGRATED_GEARBOX_4 = integratedGearbox("integrated_gearbox_4", 4);
    public static final DeferredItem<Item> INTEGRATED_GEARBOX_8 = integratedGearbox("integrated_gearbox_8", 8);
    public static final DeferredItem<Item> INTEGRATED_GEARBOX_16 = integratedGearbox("integrated_gearbox_16", 16);
    public static final DeferredItem<Item> IO_GOGGLES = gear("io_goggles", Item::new, p -> p.stacksTo(1)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD)
                    .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                    .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Torsion.id("io_goggles"))).build()));
    public static final DeferredItem<Item> HAND_VACUUM = gear("hand_vacuum", VacuumItem::new, p -> p);
    public static final DeferredItem<Item> GRAVEL_GUN = gear("gravel_gun", GravelGunItem::new, p -> p);
    public static final DeferredItem<Item> FIREBALL_LAUNCHER = gear("fireball_launcher", FireballLauncherItem::new,
            p -> p);
    public static final DeferredItem<Item> FUEL_TANK = gear("fuel_tank", FuelTankItem::new, p -> p);
    public static final DeferredItem<Item> HAND_CRAFTER = gear("hand_crafter", HandCrafterItem::new, p -> p);
    public static final DeferredItem<Item> CRAFTING_PATTERN =
            gear("crafting_pattern", CraftingPatternItem::new, p -> p.stacksTo(16));
    public static final DeferredItem<Item> CANNON_KEY = gear("cannon_key", CannonKeyItem::new, p -> p);
    public static final DeferredItem<Item> TARGET_DESIGNATOR = gear("target_designator", TargetDesignatorItem::new,
            p -> p);
    public static final DeferredItem<Item> HAND_PUMP = gear("hand_pump", HandPumpItem::new, p -> p.enchantable(14));
    public static final DeferredItem<Item> HANDHELD_PISTON = gear("handheld_piston", HandheldPistonItem::new, p -> p);
    public static final DeferredItem<Item> TILE_SELECTOR = gear("tile_selector", TileSelectorItem::new, p -> p);
    public static final DeferredItem<Item> JETPACK = gear("jetpack", p -> new JetpackItem(false, p),
            p -> p.component(DataComponents.EQUIPPABLE, Jetpack.worn("jetpack", SoundEvents.ARMOR_EQUIP_IRON)));
    public static final DeferredItem<Item> STEEL_JETPACK = gear("steel_jetpack", p -> new JetpackItem(true, p),
            p -> p.humanoidArmor(SteelGear.ARMOUR, ArmorType.CHESTPLATE)
                    .component(DataComponents.EQUIPPABLE, Jetpack.worn("steel_jetpack", SoundEvents.ARMOR_EQUIP_IRON)));
    public static final DeferredItem<Item> BEDROCK_JETPACK = bedrock("bedrock_jetpack", BedrockJetpackItem::new,
            p -> p.humanoidArmor(BedrockGear.ARMOUR, ArmorType.CHESTPLATE).component(DataComponents.EQUIPPABLE,
                    Jetpack.worn("bedrock_jetpack", SoundEvents.ARMOR_EQUIP_NETHERITE)));
    /* An iron sword's enchantability */
    public static final DeferredItem<Item> STUN_GUN = gear("stun_gun", StunGunItem::new, p -> p.enchantable(14));
    public static final DeferredItem<Item> BEDROCK_SPRING_BOOTS = bedrock("bedrock_spring_boots",
            BedrockSpringBootsItem::new, p -> p.humanoidArmor(BedrockGear.ARMOUR, ArmorType.BOOTS));

    public static final DeferredItem<Item> STEEL_INGOT = ingredient("steel_ingot");
    public static final DeferredItem<Item> SCRAP = ingredient("scrap");
    /** Railgun rounds by class, lightest first. */
    public static final List<DeferredItem<RailgunRound>> RAILGUN_ROUNDS = railgunRounds();
    public static final DeferredItem<Item> EXPLOSIVE_SHELL = ITEMS.registerSimpleItem("explosive_shell");
    public static final DeferredItem<Item> ETHANOL_MINECART = ITEMS.registerItem("ethanol_minecart",
            p -> new MinecartItem(TorsionEntities.ETHANOL_MINECART.get(), p), p -> p.stacksTo(1));
    public static final DeferredItem<Item> SAWDUST = ingredient("sawdust");
    public static final DeferredItem<Item> BEDROCK_DUST = ingredient("bedrock_dust");

    public static final Map<GearPart, Map<ShaftMaterial, DeferredItem<Item>>> PARTS;
    public static final DeferredItem<Item> ETHANOL_CRYSTALS;
    public static final DeferredItem<Item> COAL_DUST;
    public static final DeferredItem<Item> ALUMINUM_POWDER;
    public static final DeferredItem<Item> NETHERRACK_DUST;
    public static final DeferredItem<Item> TAR;
    public static final DeferredItem<Item> SLUDGE;
    public static final DeferredItem<Item> FILTERED_SLUDGE;
    public static final DeferredItem<Item> COMPOST;
    public static final DeferredItem<Item> YEAST;
    public static final DeferredItem<Item> MIRROR;
    public static final DeferredItem<Item> LENS;
    public static final DeferredItem<Item> SILVER_IODIDE;
    public static final DeferredItem<Item> DIFFUSER;
    public static final DeferredItem<Item> DRY_ICE;
    public static final DeferredItem<Item> SALT;
    public static final DeferredItem<Item> DRIVE_BELT;
    public static final DeferredItem<Item> TURBINE;
    public static final DeferredItem<Item> COMPRESSOR;
    public static final DeferredItem<Item> DRIVE_CHAIN;
    public static final DeferredItem<TensionCoilItem> TENSION_COIL;
    public static final DeferredItem<TensionCoilItem> BEDROCK_COIL;

    public static final Map<ShaftMaterial, DeferredItem<BlockItem>> SHAFTS;
    public static final Map<ShaftMaterial, DeferredItem<GearboxItem>> GEARBOXES;
    public static final DeferredItem<BlockItem> CROSS_SHAFT = ITEMS.registerSimpleBlockItem(TorsionBlocks.CROSS_SHAFT);
    public static final DeferredItem<BlockItem> BEVEL_GEARS = ITEMS.registerSimpleBlockItem(TorsionBlocks.BEVEL_GEARS);
    public static final DeferredItem<BlockItem> CLUTCH = ITEMS.registerSimpleBlockItem(TorsionBlocks.CLUTCH);
    public static final Map<FlywheelMaterial, DeferredItem<BlockItem>> FLYWHEELS;
    public static final DeferredItem<BlockItem> WORM_GEARBOX =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.WORM_GEARBOX);
    public static final DeferredItem<BlockItem> ACCUMULATOR =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.ACCUMULATOR);
    public static final DeferredItem<BlockItem> BEDROCK_ACCUMULATOR =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.BEDROCK_ACCUMULATOR);
    public static final DeferredItem<BlockItem> PULLEY = ITEMS.registerSimpleBlockItem(TorsionBlocks.PULLEY);
    public static final DeferredItem<BlockItem> SPROCKET = ITEMS.registerSimpleBlockItem(TorsionBlocks.SPROCKET);
    public static final DeferredItem<BlockItem> TAKEOFF_PULLEY =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.TAKEOFF_PULLEY);
    public static final DeferredItem<BlockItem> WINDER = ITEMS.registerSimpleBlockItem(TorsionBlocks.WINDER);
    public static final DeferredItem<BlockItem> DYNAMOMETER =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.DYNAMOMETER);
    public static final DeferredItem<BlockItem> BUS_CONTROLLER =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.BUS_CONTROLLER);
    public static final DeferredItem<BlockItem> POWER_BUS = ITEMS.registerSimpleBlockItem(TorsionBlocks.POWER_BUS);
    public static final DeferredItem<BlockItem> CVT = ITEMS.registerSimpleBlockItem(TorsionBlocks.CVT);
    public static final DeferredItem<BlockItem> HIGH_RATIO_GEARBOX =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.HIGH_RATIO_GEARBOX);
    public static final DeferredItem<BlockItem> DISTRIBUTION_CLUTCH =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.DISTRIBUTION_CLUTCH);
    public static final DeferredItem<BlockItem> SELECTOR_CLUTCH =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.SELECTOR_CLUTCH);
    public static final DeferredItem<BlockItem> SPLITTER = ITEMS.registerSimpleBlockItem(TorsionBlocks.SPLITTER);
    public static final DeferredItem<BlockItem> DC_ENGINE = ITEMS.registerSimpleBlockItem(TorsionBlocks.DC_ENGINE);
    public static final DeferredItem<BlockItem> WIND_ENGINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.WIND_ENGINE);
    public static final DeferredItem<BlockItem> STEAM_ENGINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.STEAM_ENGINE);
    public static final DeferredItem<BlockItem> AC_ENGINE = ITEMS.registerSimpleBlockItem(TorsionBlocks.AC_ENGINE);
    public static final DeferredItem<BlockItem> HYDROKINETIC_ENGINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.HYDROKINETIC_ENGINE);
    public static final DeferredItem<BlockItem> GASOLINE_ENGINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.GASOLINE_ENGINE);
    public static final DeferredItem<BlockItem> PERFORMANCE_ENGINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.PERFORMANCE_ENGINE);
    public static final DeferredItem<BlockItem> CANOLA_SEEDS = ITEMS.registerItem("canola_seeds",
            p -> new BlockItem(TorsionBlocks.CANOLA.get(), p), Item.Properties::useItemDescriptionPrefix);
    public static final DeferredItem<DenseCanolaSeedsItem> DENSE_CANOLA_SEEDS =
            ITEMS.registerItem("dense_canola_seeds", DenseCanolaSeedsItem::new);
    public static final DeferredItem<Item> CANOLA_HUSKS = ingredient("canola_husks");
    public static final DeferredItem<BlockItem> PIPE = ITEMS.registerSimpleBlockItem(TorsionBlocks.PIPE);
    public static final DeferredItem<BlockItem> FUEL_LINE = ITEMS.registerSimpleBlockItem(TorsionBlocks.FUEL_LINE);
    public static final DeferredItem<BlockItem> HOSE = ITEMS.registerSimpleBlockItem(TorsionBlocks.HOSE);
    public static final DeferredItem<BlockItem> BEDROCK_PIPE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.BEDROCK_PIPE);
    public static final DeferredItem<BlockItem> VALVE_PIPE = ITEMS.registerSimpleBlockItem(TorsionBlocks.VALVE_PIPE);
    public static final DeferredItem<BlockItem> BYPASS_PIPE = ITEMS.registerSimpleBlockItem(TorsionBlocks.BYPASS_PIPE);
    public static final DeferredItem<BlockItem> SEPARATOR_PIPE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.SEPARATOR_PIPE);
    public static final DeferredItem<BlockItem> SUCTION_PIPE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.SUCTION_PIPE);
    public static final DeferredItem<BlockItem> MICROTURBINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.MICROTURBINE);
    public static final DeferredItem<BlockItem> GAS_TURBINE = ITEMS.registerSimpleBlockItem(TorsionBlocks.GAS_TURBINE);
    public static final DeferredItem<BlockItem> MAGNETOSTATIC_ENGINE =
            ITEMS.registerSimpleBlockItem(TorsionBlocks.MAGNETOSTATIC_ENGINE);
    public static final DeferredItem<BlockItem> DYNAMO = ITEMS.registerSimpleBlockItem(TorsionBlocks.DYNAMO);

    /** Machines, in creative tab order. */
    public static final List<DeferredItem<BlockItem>> MACHINES = new ArrayList<>();
    public static final DeferredItem<BlockItem> ENGINEERING_BENCH = machine(TorsionBlocks.ENGINEERING_BENCH);
    public static final DeferredItem<BlockItem> FOUNDRY = machine(TorsionBlocks.FOUNDRY);
    public static final DeferredItem<BlockItem> MAGNETIZER = machine(TorsionBlocks.MAGNETIZER);
    public static final DeferredItem<BlockItem> GRINDER = machine(TorsionBlocks.GRINDER);
    public static final DeferredItem<BlockItem> FRACTIONATOR = machine(TorsionBlocks.FRACTIONATOR);
    public static final DeferredItem<BlockItem> FERMENTER = machine(TorsionBlocks.FERMENTER);
    public static final DeferredItem<BlockItem> EXTRACTOR = machine(TorsionBlocks.EXTRACTOR);
    public static final DeferredItem<BlockItem> CENTRIFUGE = machine(TorsionBlocks.CENTRIFUGE);
    public static final DeferredItem<BlockItem> COMPACTOR = machine(TorsionBlocks.COMPACTOR);
    public static final DeferredItem<BlockItem> FRICTION_HEATER = machine(TorsionBlocks.FRICTION_HEATER);
    public static final DeferredItem<BlockItem> OBSIDIAN_MAKER = machine(TorsionBlocks.OBSIDIAN_MAKER);
    public static final DeferredItem<BlockItem> ROCK_MELTER = machine(TorsionBlocks.ROCK_MELTER);
    public static final DeferredItem<BlockItem> HEATER = machine(TorsionBlocks.HEATER);
    public static final DeferredItem<BlockItem> CRYSTALLIZER = machine(TorsionBlocks.CRYSTALLIZER);
    public static final DeferredItem<BlockItem> DRYING_BED = machine(TorsionBlocks.DRYING_BED);
    public static final DeferredItem<BlockItem> COMPOSTER = machine(TorsionBlocks.COMPOSTER);
    public static final DeferredItem<BlockItem> GRINDSTONE = machine(TorsionBlocks.GRINDSTONE);
    public static final DeferredItem<BlockItem> REFRIGERATOR = machine(TorsionBlocks.REFRIGERATOR);
    public static final DeferredItem<BlockItem> AGGREGATOR = machine(TorsionBlocks.AGGREGATOR);
    public static final DeferredItem<BlockItem> WETTER = machine(TorsionBlocks.WETTER);
    public static final DeferredItem<BlockItem> BIG_FURNACE = machine(TorsionBlocks.BIG_FURNACE);
    public static final DeferredItem<BlockItem> DROP_PROCESSOR = machine(TorsionBlocks.DROP_PROCESSOR);
    public static final DeferredItem<BlockItem> PUMP = machine(TorsionBlocks.PUMP);
    public static final DeferredItem<BlockItem> RESERVOIR = machine(TorsionBlocks.RESERVOIR);
    public static final DeferredItem<BlockItem> PIPE_PUMP = machine(TorsionBlocks.PIPE_PUMP);
    public static final DeferredItem<BlockItem> BUCKET_FILLER = machine(TorsionBlocks.BUCKET_FILLER);
    public static final DeferredItem<BlockItem> FILLING_STATION = machine(TorsionBlocks.FILLING_STATION);
    public static final DeferredItem<BlockItem> SPILLER = machine(TorsionBlocks.SPILLER);
    public static final DeferredItem<BlockItem> SPILLWAY = machine(TorsionBlocks.SPILLWAY);
    public static final DeferredItem<BlockItem> SORTING = machine(TorsionBlocks.SORTING);
    public static final DeferredItem<BlockItem> ITEM_FILTER = machine(TorsionBlocks.ITEM_FILTER);
    public static final DeferredItem<BlockItem> AUTO_CRAFTER = machine(TorsionBlocks.AUTO_CRAFTER);
    public static final DeferredItem<BlockItem> VACUUM = machine(TorsionBlocks.VACUUM);
    public static final DeferredItem<BlockItem> ITEM_CANNON = machine(TorsionBlocks.ITEM_CANNON);
    public static final DeferredItem<BlockItem> SCALABLE_CHEST = machine(TorsionBlocks.SCALABLE_CHEST);
    public static final DeferredItem<BlockItem> ITEM_REFRESHER = machine(TorsionBlocks.ITEM_REFRESHER);
    public static final DeferredItem<BlockItem> FAN = machine(TorsionBlocks.FAN);
    public static final DeferredItem<BlockItem> SPRINKLER = machine(TorsionBlocks.SPRINKLER);
    public static final DeferredItem<BlockItem> LAWN_SPRINKLER = machine(TorsionBlocks.LAWN_SPRINKLER);
    public static final DeferredItem<BlockItem> HYDRATOR = machine(TorsionBlocks.HYDRATOR);
    public static final DeferredItem<BlockItem> FERTILIZER = machine(TorsionBlocks.FERTILIZER);
    public static final DeferredItem<BlockItem> WOODCUTTER = machine(TorsionBlocks.WOODCUTTER);
    public static final DeferredItem<BlockItem> DEFOLIATOR = machine(TorsionBlocks.DEFOLIATOR);
    public static final DeferredItem<BlockItem> AEROSOLIZER = machine(TorsionBlocks.AEROSOLIZER);
    public static final DeferredItem<BlockItem> MOB_HARVESTER = machine(TorsionBlocks.MOB_HARVESTER);
    public static final DeferredItem<BlockItem> AUTO_BREEDER = machine(TorsionBlocks.AUTO_BREEDER);
    public static final DeferredItem<BlockItem> BAIT_BOX = machine(TorsionBlocks.BAIT_BOX);
    public static final DeferredItem<BlockItem> SPAWNER_CONTROLLER = machine(TorsionBlocks.SPAWNER_CONTROLLER);
    public static final DeferredItem<BlockItem> AREA_IGNITER = machine(TorsionBlocks.AREA_IGNITER);
    public static final DeferredItem<BlockItem> FLOODLIGHT = machine(TorsionBlocks.FLOODLIGHT);
    public static final DeferredItem<BlockItem> LIGHT_BRIDGE = machine(TorsionBlocks.LIGHT_BRIDGE);
    public static final DeferredItem<BlockItem> BEAM_MIRROR = machine(TorsionBlocks.BEAM_MIRROR);
    public static final DeferredItem<BlockItem> WEATHER_CONTROLLER = machine(TorsionBlocks.WEATHER_CONTROLLER);
    public static final DeferredItem<BlockItem> CHUNK_LOADER = machine(TorsionBlocks.CHUNK_LOADER);
    public static final DeferredItem<BlockItem> ITEM_PUMP = machine(TorsionBlocks.ITEM_PUMP);
    public static final DeferredItem<BlockItem> BEDROCK_BREAKER = machine(TorsionBlocks.BEDROCK_BREAKER);
    public static final DeferredItem<BlockItem> PILE_DRIVER = machine(TorsionBlocks.PILE_DRIVER);
    public static final DeferredItem<BlockItem> BLOCK_FILLER = machine(TorsionBlocks.BLOCK_FILLER);
    public static final DeferredItem<BlockItem> LINE_BUILDER = machine(TorsionBlocks.LINE_BUILDER);
    public static final DeferredItem<BlockItem> LAMP = machine(TorsionBlocks.LAMP);
    public static final DeferredItem<BlockItem> BORER = machine(TorsionBlocks.BORER);
    public static final DeferredItem<BlockItem> SONIC_BORER = machine(TorsionBlocks.SONIC_BORER);
    public static final DeferredItem<BlockItem> TERRAFORMER = machine(TorsionBlocks.TERRAFORMER);
    public static final DeferredItem<BlockItem> SELF_DESTRUCT = machine(TorsionBlocks.SELF_DESTRUCT);
    public static final DeferredItem<BlockItem> SMOKE_DETECTOR = machine(TorsionBlocks.SMOKE_DETECTOR);
    public static final DeferredItem<BlockItem> PARTICLE_EMITTER = machine(TorsionBlocks.PARTICLE_EMITTER);
    public static final DeferredItem<BlockItem> FIREWORK_MACHINE = machine(TorsionBlocks.FIREWORK_MACHINE);
    public static final DeferredItem<BlockItem> MUSIC_BOX = machine(TorsionBlocks.MUSIC_BOX);
    public static final DeferredItem<BlockItem> DISPLAY = machine(TorsionBlocks.DISPLAY);
    public static final DeferredItem<Item> MUSIC_DISC = ITEMS.registerItem("music_disc", Item::new,
            p -> p.stacksTo(16));
    public static final DeferredItem<BlockItem> PROJECTOR = machine(TorsionBlocks.PROJECTOR);
    public static final DeferredItem<DecorativeTankItem> DECORATIVE_TANK = ITEMS.registerItem("decorative_tank",
            p -> new DecorativeTankItem(TorsionBlocks.DECORATIVE_TANK.get(), p),
            Item.Properties::useBlockDescriptionPrefix);
    public static final DeferredItem<Item> SLIDE = ITEMS.registerItem("slide", Item::new);
    public static final DeferredItem<BlockItem> PLAYER_DETECTOR = machine(TorsionBlocks.PLAYER_DETECTOR);
    public static final DeferredItem<BlockItem> MOB_RADAR = machine(TorsionBlocks.MOB_RADAR);
    public static final DeferredItem<BlockItem> GPR = machine(TorsionBlocks.GPR);
    public static final DeferredItem<BlockItem> CAVE_SCANNER = machine(TorsionBlocks.CAVE_SCANNER);
    public static final DeferredItem<BlockItem> CCTV = machine(TorsionBlocks.CCTV);
    public static final DeferredItem<BlockItem> SPY_CAM = machine(TorsionBlocks.SPY_CAM);
    public static final DeferredItem<BlockItem> SCREEN = machine(TorsionBlocks.SCREEN);
    public static final DeferredItem<BlockItem> LANDMINE = machine(TorsionBlocks.LANDMINE);
    public static final DeferredItem<BlockItem> AIR_GUN = machine(TorsionBlocks.AIR_GUN);
    public static final DeferredItem<BlockItem> FORCE_FIELD = machine(TorsionBlocks.FORCE_FIELD);
    public static final DeferredItem<BlockItem> CONTAINMENT = machine(TorsionBlocks.CONTAINMENT);
    public static final DeferredItem<BlockItem> ARROW_GUN = machine(TorsionBlocks.ARROW_GUN);
    public static final DeferredItem<BlockItem> TNT_CANNON = machine(TorsionBlocks.TNT_CANNON);
    public static final DeferredItem<BlockItem> BLOCK_CANNON = machine(TorsionBlocks.BLOCK_CANNON);
    public static final DeferredItem<BlockItem> HEAT_RAY = machine(TorsionBlocks.HEAT_RAY);
    public static final DeferredItem<BlockItem> LASER_GUN = machine(TorsionBlocks.LASER_GUN);
    public static final DeferredItem<BlockItem> GATLING_GUN = machine(TorsionBlocks.GATLING_GUN);
    public static final DeferredItem<BlockItem> FREEZE_GUN = machine(TorsionBlocks.FREEZE_GUN);
    public static final DeferredItem<BlockItem> ANTI_AIRCRAFT_GUN = machine(TorsionBlocks.ANTI_AIRCRAFT_GUN);
    public static final DeferredItem<BlockItem> RAILGUN = machine(TorsionBlocks.RAILGUN);
    public static final DeferredItem<BlockItem> FLAME_TURRET = machine(TorsionBlocks.FLAME_TURRET);
    public static final DeferredItem<BlockItem> SONIC_WEAPON = machine(TorsionBlocks.SONIC_WEAPON);
    public static final DeferredItem<BlockItem> VAN_DE_GRAAFF = machine(TorsionBlocks.VAN_DE_GRAAFF);
    public static final DeferredItem<BlockItem> EMP = machine(TorsionBlocks.EMP);
    public static final DeferredItem<BlockItem> PULSE_JET_FURNACE = machine(TorsionBlocks.PULSE_JET_FURNACE);
    public static final DeferredItem<BlockItem> BLAST_GLASS = machine(TorsionBlocks.BLAST_GLASS);
    public static final DeferredItem<BlockItem> BLAST_PANE = machine(TorsionBlocks.BLAST_PANE);
    public static final DeferredItem<BlockItem> COOLING_FIN = machine(TorsionBlocks.COOLING_FIN);
    public static final DeferredItem<BlockItem> ENGINE_CONTROL_UNIT = machine(TorsionBlocks.ENGINE_CONTROL_UNIT);
    public static final DeferredItem<BlockItem> SOLAR_TOWER = machine(TorsionBlocks.SOLAR_TOWER);
    public static final DeferredItem<BlockItem> SOLAR_MIRROR = machine(TorsionBlocks.SOLAR_MIRROR);

    static {
        for (String name : List.of(
                "bedrock_alloy_ingot", "spring_steel_ingot", "tungsten_ingot", "spring_tungsten_ingot",
                "aluminum_ingot", "silumin_ingot", "silver_ingot", "red_gold_ingot",
                "coke", "anthracite", "lonsdaleite", "prismane", "silicon",
                "iron_scrap", "netherrack_dust", "coal_dust", "aluminum_powder", "silicon_dust",
                "red_gold_dust", "salt", "ammonium_nitrate", "silver_iodide", "flour", "compost",
                "sludge", "filtered_sludge", "ethanol_crystals", "tar", "dry_ice", "yeast")) {
            ingredient(name);
        }

        Map<GearPart, Map<ShaftMaterial, DeferredItem<Item>>> parts = new EnumMap<>(GearPart.class);
        for (GearPart part : GearPart.values()) {
            Map<ShaftMaterial, DeferredItem<Item>> byMaterial = new EnumMap<>(ShaftMaterial.class);
            for (ShaftMaterial m : ShaftMaterial.values()) {
                if (part.registered(m)) {
                    byMaterial.put(m, ingredient(part.id(m), part == GearPart.SHAFT_CORE ? ShaftCoreItem::new
                            : Item::new));
                }
            }
            parts.put(part, Collections.unmodifiableMap(byMaterial));
        }
        PARTS = Collections.unmodifiableMap(parts);

        for (String name : List.of(
                "base_panel", "machine_mount", "ball_bearing", "worm_gear",
                "impeller", "compressor", "turbine", "compound_compressor", "compound_turbine",
                "diffuser", "combustor", "high_temperature_combustor", "igniter",
                "cylinder", "aluminum_cylinder", "radiator", "condenser", "gold_coil", "paddle_plate",
                "drill_bit", "bedrock_drill_bit", "press_head", "saw_blade", "mixer",
                "drive_belt", "drive_chain", "brake",
                "radar_unit", "sonar_unit", "circuit_board", "lcd_screen", "power_module",
                "alternator", "linear_induction_motor", "propeller_blade", "rotor_hub",
                "lens", "mirror", "emitter_bulb", "barrel",
                "railgun_head", "railgun_base", "railgun_aiming_unit")) {
            ingredient(name);
        }
        for (ExtractorOre ore : ExtractorOre.values()) {
            for (ExtractorOre.Stage stage : ExtractorOre.Stage.values()) {
                ingredient(ore.item(stage));
            }
        }
        for (String metal : List.of("silver", "tungsten", "aluminum")) {
            ingredient(metal + "_flakes");
        }
        ETHANOL_CRYSTALS = NAMED.get("ethanol_crystals");
        COAL_DUST = NAMED.get("coal_dust");
        ALUMINUM_POWDER = NAMED.get("aluminum_powder");
        NETHERRACK_DUST = NAMED.get("netherrack_dust");
        TAR = NAMED.get("tar");
        SLUDGE = NAMED.get("sludge");
        FILTERED_SLUDGE = NAMED.get("filtered_sludge");
        COMPOST = NAMED.get("compost");
        YEAST = NAMED.get("yeast");
        MIRROR = NAMED.get("mirror");
        LENS = NAMED.get("lens");
        SILVER_IODIDE = NAMED.get("silver_iodide");
        DIFFUSER = NAMED.get("diffuser");
        DRY_ICE = NAMED.get("dry_ice");
        SALT = NAMED.get("salt");
        DRIVE_BELT = NAMED.get("drive_belt");
        TURBINE = NAMED.get("turbine");
        COMPRESSOR = NAMED.get("compressor");
        DRIVE_CHAIN = NAMED.get("drive_chain");
        TENSION_COIL = coil("tension_coil", false);
        BEDROCK_COIL = coil("bedrock_coil", true);

        for (DeferredBlock<?> block : TorsionBlocks.STORAGE) {
            INGREDIENTS.add(ITEMS.registerSimpleBlockItem(block));
        }

        Map<ShaftMaterial, DeferredItem<BlockItem>> shafts = new EnumMap<>(ShaftMaterial.class);
        Map<ShaftMaterial, DeferredItem<GearboxItem>> gearboxes = new EnumMap<>(ShaftMaterial.class);
        for (ShaftMaterial m : ShaftMaterial.values()) {
            shafts.put(m, ITEMS.registerSimpleBlockItem(TorsionBlocks.SHAFTS.get(m)));
            var block = TorsionBlocks.GEARBOXES.get(m);
            gearboxes.put(m, ITEMS.registerItem(block.getId().getPath(), p -> new GearboxItem(block.get(), p),
                    p -> p.useBlockDescriptionPrefix()
                            .component(TorsionComponents.RATIO.get(), GearboxBlockEntity.RATIOS[0])));
        }
        SHAFTS = Collections.unmodifiableMap(shafts);
        GEARBOXES = Collections.unmodifiableMap(gearboxes);

        Map<FlywheelMaterial, DeferredItem<BlockItem>> flywheels = new EnumMap<>(FlywheelMaterial.class);
        for (FlywheelMaterial m : FlywheelMaterial.values()) {
            ingredient(m.getSerializedName() + "_flywheel_core");
            flywheels.put(m, ITEMS.registerSimpleBlockItem(TorsionBlocks.FLYWHEELS.get(m)));
        }
        FLYWHEELS = Collections.unmodifiableMap(flywheels);
    }

    private TorsionItems() {
    }

    private static DeferredItem<TensionCoilItem> coil(String name, boolean bedrock) {
        DeferredItem<TensionCoilItem> item = ITEMS.registerItem(name, p -> new TensionCoilItem(p, bedrock));
        INGREDIENTS.add(item);
        return item;
    }

    private static List<DeferredItem<RailgunRound>> railgunRounds() {
        List<DeferredItem<RailgunRound>> rounds = new ArrayList<>();
        for (int i = 0; i < RailgunRound.CLASSES; i++) {
            int weight = i;
            DeferredItem<RailgunRound> round = ITEMS.registerItem("railgun_round_" + i,
                    p -> new RailgunRound(p, weight));
            INGREDIENTS.add(round);
            rounds.add(round);
        }
        return List.copyOf(rounds);
    }

    private static DeferredItem<Item> integratedGearbox(String name, int ratio) {
        return gear(name, p -> new IntegratedGearboxItem(ratio, p), p -> p.stacksTo(1));
    }

    /** The magnetostatic engine's upgrade to {@code tier}, 1 to 5. */
    public static Item magnetostaticUpgrade(int tier) {
        return MAGNETOSTATIC_UPGRADES.get(tier - 1).get();
    }

    /** The integrated gearbox of {@code ratio}, 2 to 16. */
    public static Item integratedGearbox(int ratio) {
        return switch (ratio) {
            case 2 -> INTEGRATED_GEARBOX_2.get();
            case 4 -> INTEGRATED_GEARBOX_4.get();
            case 8 -> INTEGRATED_GEARBOX_8.get();
            default -> INTEGRATED_GEARBOX_16.get();
        };
    }

    private static DeferredItem<Item> upgrade(String name) {
        return gear(name, UpgradeItem::new, p -> p.stacksTo(16));
    }

    private static DeferredItem<Item> gear(String name, Function<Item.Properties, ? extends Item> make,
            UnaryOperator<Item.Properties> props) {
        DeferredItem<Item> item = ITEMS.registerItem(name, make, props);
        GEAR.add(item);
        return item;
    }

    private static DeferredItem<Item> bedrock(String name, Function<Item.Properties, ? extends Item> make,
            UnaryOperator<Item.Properties> props) {
        return gear(name, make, p -> BedrockGear.unbreakable(props.apply(p.stacksTo(1))));
    }

    private static DeferredItem<Item> bedrockArmour(String name, ArmorType type) {
        return bedrock(name, p -> new BedrockArmourItem(type, p), p -> p.humanoidArmor(BedrockGear.ARMOUR, type));
    }

    private static DeferredItem<Item> armour(String name, ArmorMaterial material, ArmorType type) {
        return gear(name, Item::new, p -> p.humanoidArmor(material, type));
    }

    private static DeferredItem<Item> ingredient(String name) {
        return ingredient(name, Item::new);
    }

    private static DeferredItem<Item> ingredient(String name, Function<Item.Properties, Item> factory) {
        DeferredItem<Item> item = ITEMS.registerItem(name, factory);
        INGREDIENTS.add(item);
        NAMED.put(name, item);
        return item;
    }

    /** The plain crafting ingredient called {@code name}. */
    public static Item named(String name) {
        return NAMED.get(name).get();
    }

    /** What the extractor's {@code stage} makes of {@code ore}. */
    public static Item extract(ExtractorOre ore, ExtractorOre.Stage stage) {
        return NAMED.get(ore.item(stage)).get();
    }

    /** The flakes the extractor sometimes adds to {@code ore}'s, or null for none. */
    public static @Nullable Item bonusFlakes(ExtractorOre ore) {
        return ore.bonus == null ? null : NAMED.get(ExtractorOre.bonusFlakes(ore.bonus)).get();
    }

    /** The {@code part} made of {@code m}; the wood rod is a stick. */
    public static Item part(GearPart part, ShaftMaterial m) {
        if (!part.registered(m)) {
            if (part == GearPart.ROD) {
                return Items.STICK;
            }
            throw new IllegalArgumentException("no " + part + " in " + m);
        }
        return PARTS.get(part).get(m).get();
    }

    private static DeferredItem<BlockItem> machine(DeferredBlock<?> block) {
        DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(block);
        MACHINES.add(item);
        return item;
    }
}
