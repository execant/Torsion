/*
 * Client scenes of tools, weapons, armour and instruments
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import dev.execant.torsion.client.IoOverlay;
import dev.execant.torsion.defence.LaunchCannonBlockEntity;
import dev.execant.torsion.defence.TurretBlockEntity;
import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EthanolMinecart;
import dev.execant.torsion.engine.GasTurbineBlockEntity;
import dev.execant.torsion.gear.BedrockGear;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.item.SpawnerItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.piping.FillingStationBlock;
import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.AutoCrafterBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.transmission.ShaftBlock;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class GearScenes {
    private static final int Y = -60;
    private static final int Z = 340;
    /* A row of stands facing south: steel armour with a sword, then the tools two at a time */
    private static final BlockPos STANDS = new BlockPos(0, Y, Z);
    /* Ripe wheat on watered farmland, reaped from its middle with a steel sickle */
    private static final BlockPos FIELD = new BlockPos(20, Y - 1, Z);
    /* The bedrock tools on a second row of stands, north of the first, the first stand in bedrock armour */
    private static final BlockPos BEDROCK_STANDS = new BlockPos(0, Y, Z - 5);
    /* A five-log oak under a crown of wild leaves, felled from its foot with the bedrock axe */
    private static final BlockPos TREE = new BlockPos(30, Y, Z);
    /*
     * Where the instruments are tried: a cow, then a creeper set on the holder, due north;
     * a stand in goggles and spring boots to the left, the fitted bedrock helmet framed on a post
     * to the right
     */
    private static final BlockPos SURVEYOR = new BlockPos(12, Y, Z + 7);
    /* A filling station turned by a DC engine from the west, ethanol crystals topping it up */
    private static final BlockPos STATION = new BlockPos(26, Y, Z + 6);
    private static final BlockPos CRAFTER = new BlockPos(48, Y, Z + 2);

    private GearScenes() {
    }

    static void add(Script s) {
        s.command("fill -4 " + (Y - 1) + " " + (Z - 6) + " 34 " + (Y + 6) + " " + (Z + 8) + " air")
                .command("fill -4 " + (Y - 1) + " " + (Z - 6) + " 34 " + (Y - 1) + " " + (Z + 8) + " grass_block")
                .server(GearScenes::build)
                .after(40)
                .command("gamemode spectator @p")
                .client(mc -> mc.gui.hud.toggle());
        s.look(STANDS.getX() + 4.5, Y + 1.6, Z + 4.5, 180, 8).shot("m9_steel_gear");
        s.look(BEDROCK_STANDS.getX() + 4.5, Y + 1.6, BEDROCK_STANDS.getZ() + 4.5, 180, 8)
                .shot("m9_bedrock_tools");
        s.look(TREE.getX() + 0.5, Y + 3, TREE.getZ() + 9, 180, 8).shot("m9_tree_standing");
        s.command("gamemode creative @p").server(GearScenes::fell).after(10)
                .command("gamemode spectator @p");
        s.look(TREE.getX() + 0.5, Y + 3, TREE.getZ() + 9, 180, 8).shot("m9_tree_felled");
        s.serverNote(level -> {
            int left = 0;
            for (BlockPos p : BlockPos.betweenClosed(TREE.offset(-2, 0, -2), TREE.offset(2, 6, 2))) {
                left += level.getBlockState(p).isAir() ? 0 : 1;
            }
            return "bedrock axe left " + left + " blocks of the tree";
        });
        s.look(FIELD.getX() + 0.5, Y + 4, FIELD.getZ() + 7, 180, 35).shot("m9_wheat_ripe");
        s.command("gamemode creative @p").server(GearScenes::reap).after(10)
                .command("gamemode spectator @p");
        s.look(FIELD.getX() + 0.5, Y + 4, FIELD.getZ() + 7, 180, 35).shot("m9_wheat_reaped");
        s.serverNote(level -> {
            int green = 0;
            for (BlockPos p : BlockPos.betweenClosed(FIELD.offset(-4, 1, -2), FIELD.offset(4, 1, 2))) {
                /* Not ripe: a sprout may have grown a stage since */
                if (level.getBlockState(p).getValue(CropBlock.AGE) < CropBlock.MAX_AGE) {
                    green++;
                }
            }
            return "sickle replanted " + green + " of 45 wheat";
        });
        /* In survival, as no creature hunts a creative player; the chat cleared of the commands */
        s.command("gamemode survival @p").client(mc -> mc.gui.hud.toggle());
        s.look(SURVEYOR.getX() + 0.5, Y, SURVEYOR.getZ() + 0.5, 180, 8)
                .client(mc -> mc.gui.hud.getChat().clearMessages(false))
                .server(GearScenes::survey).after(10).shot("m9_instruments");
        s.server(level -> fire(level, TorsionItems.STUN_GUN.get(), 100)).after(4).shot("m9_stun_gun");
        s.server(level -> fire(level, TorsionItems.GRAVEL_GUN.get(), 4096)).after(3).shot("m9_gravel_gun");
        /* The fireball caught in flight, and put out before it lands */
        s.server(GearScenes::launch).after(4).shot("m9_fireball_launcher")
                .server(level -> level.getEntitiesOfClass(LargeFireball.class, new AABB(SURVEYOR).inflate(32))
                        .forEach(Entity::discard));
        s.command("gamemode spectator @p");
        s.look(STATION.getX() + 2.5, Y + 0.5, STATION.getZ() + 2.5, 135, 30)
                .client(mc -> mc.gui.hud.getChat().clearMessages(false)).after(2).shot("m9_filling_station");
        s.server(level -> MaterialScenes.player(level).openMenu((FillingStationBlockEntity) level
                .getBlockEntity(STATION))).after(10).shot("m9_filling_station_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        fly(s);
        s.server(GearScenes::craft).after(10).shot("m9_hand_crafter")
                .server(level -> MaterialScenes.player(level).closeContainer()).after(5);
        /* Within the list's reach of the gun */
        s.look(STATION.getX() + 4.5, Y + 1, STATION.getZ() + 3.5, 180, 30);
        s.server(GearScenes::spared).after(10).shot("m9_spared_players")
                .server(level -> MaterialScenes.player(level).closeContainer()).after(5);
        /* A point marked on the ground just ahead, for a TNT cannon there aimed at one */
        s.look(STATION.getX() + 8.5, Y, STATION.getZ() + 9.5, 180, 40);
        s.client(mc -> mc.gui.hud.getChat().clearMessages(false))
                .server(GearScenes::designate).after(5).shot("m9_target_designator");
        s.serverNote(level -> "target designator: the TNT cannon aims at "
                + ((LaunchCannonBlockEntity) level.getBlockEntity(STATION.east(8))).target().toShortString());
        s.client(mc -> mc.gui.hud.getChat().clearMessages(false))
                .server(GearScenes::enchant).after(5).shot("m9_enchanted_machine");
        s.command("fill 38 " + (Y - 1) + " " + (Z - 3) + " 50 " + (Y + 4) + " " + (Z + 6) + " air")
                .command("fill 38 " + (Y - 1) + " " + (Z - 3) + " 50 " + (Y - 1) + " " + (Z + 6) + " grass_block");
        s.look(44.5, Y + 2.5, Z + 5.5, 180, 25);
        s.client(mc -> mc.gui.hud.getChat().clearMessages(false))
                .server(GearScenes::cart).after(4).shot("m9_ethanol_minecart");
        s.look(42.5, Y + 2.5, Z + 3.5, 180, 35);
        s.server(GearScenes::io).after(40).shot("m9_io_goggles")
                .server(level -> MaterialScenes.player(level).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));
        s.client(mc -> IoOverlay.flash(new BlockPos(41, Y, Z - 1))).after(8).shot("m9_screwdriver_flash");
        s.server(GearScenes::afterburner).after(20).shot("m9_afterburner_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.server(GearScenes::pattern).after(10).shot("m9_crafting_pattern");
        s.client(mc -> mc.gui.setScreen(null)).after(5)
                .server(level -> MaterialScenes.player(level)
                        .setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        s.look(CRAFTER.getX() + 0.5, Y + 2, CRAFTER.getZ() + 3.5, 180, 30);
        s.server(GearScenes::crafter).after(10).shot("m9_auto_crafter");
        s.server(level -> MaterialScenes.player(level).openMenu((AutoCrafterBlockEntity) level
                .getBlockEntity(CRAFTER))).after(10).shot("m9_auto_crafter_screen");
        s.client(mc -> mc.gui.setScreen(null)).after(5);
        s.command("gamemode creative @p").server(GearScenes::spawner).after(20).shot("m9_spawner_item")
                .command("gamemode spectator @p");
        s.serverNote(level -> "spawner item: set down " + level.getBlockState(CRAFTER.east(2)));
    }

    /* An auto crafter under a chest, with patterns for planks, a crafting table and sugar */
    private static void crafter(ServerLevel level) {
        level.setBlockAndUpdate(CRAFTER, TorsionBlocks.AUTO_CRAFTER.get().defaultBlockState());
        level.setBlockAndUpdate(CRAFTER.above(), Blocks.CHEST.defaultBlockState());
        AutoCrafterBlockEntity be = (AutoCrafterBlockEntity) level.getBlockEntity(CRAFTER);
        be.setItem(0, ProcessingTests.recipe(level, Items.OAK_LOG, 0));
        be.setItem(1, ProcessingTests.recipe(level, Items.OAK_PLANKS, 0, 1, 3, 4));
        be.setItem(9, ProcessingTests.recipe(level, Items.HONEY_BOTTLE, 4));
        be.setItem(AutoCrafterBlockEntity.OUTPUTS, new ItemStack(Items.OAK_PLANKS, 12));
        be.setItem(AutoCrafterBlockEntity.OUTPUTS + 1, new ItemStack(Items.CRAFTING_TABLE, 2));
    }

    /* A zombie spawner set down beside the crafter from its item, still held */
    private static void spawner(ServerLevel level) {
        Player p = MaterialScenes.player(level);
        BlockPos at = CRAFTER.east(2);
        ItemStack stack = SpawnerItem.of(EntityTypes.ZOMBIE);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false)));
    }

    /* A gas turbine fitted with an afterburner and switched on, its screen open */
    private static void afterburner(ServerLevel level) {
        BlockPos p = new BlockPos(46, Y, Z - 1);
        level.setBlockAndUpdate(p, TorsionBlocks.GAS_TURBINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        GasTurbineBlockEntity be = (GasTurbineBlockEntity) level.getBlockEntity(p);
        be.upgrade(level, new ItemStack(TorsionItems.AFTERBURNER_UPGRADE.get()));
        be.switchBurner();
        MaterialScenes.player(level).openMenu(be, buf -> buf.writeEnum(EngineType.GAS_TURBINE));
    }

    /* A foundry pattern for a bedrock drill bit, 16 to a slot, open in the hand */
    private static void pattern(ServerLevel level) {
        Player p = MaterialScenes.player(level);
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(CraftingPattern.SIZE, ItemStack.EMPTY));
        for (int i : new int[] {0, 1, 2, 3, 4, 5, 7}) {
            grid.set(i, new ItemStack(TorsionItems.named("bedrock_alloy_ingot")));
        }
        ItemStack stack = new ItemStack(TorsionItems.CRAFTING_PATTERN.get());
        stack.set(TorsionComponents.CRAFTING_PATTERN.get(), new CraftingPattern(CraftingPattern.Mode.FOUNDRY, 16,
                ItemContainerContents.fromItems(grid),
                Optional.of(new ItemStackTemplate(TorsionItems.named("bedrock_drill_bit")))));
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        stack.use(level, p, InteractionHand.MAIN_HAND);
    }

    /* A DC engine driving three shafts east, seen through IO goggles */
    private static void io(ServerLevel level) {
        BlockPos engine = new BlockPos(40, Y, Z - 1);
        level.setBlockAndUpdate(engine.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(engine, TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        for (int i = 1; i <= 3; i++) {
            level.setBlockAndUpdate(engine.east(i), TorsionBlocks.SHAFTS.get(ShaftMaterial.STEEL).get()
                    .defaultBlockState().setValue(ShaftBlock.FACING, Direction.EAST));
        }
        MaterialScenes.player(level).setItemSlot(EquipmentSlot.HEAD, new ItemStack(TorsionItems.IO_GOGGLES.get()));
    }

    /* An ethanol minecart on a run of rail, fed a crystal by the player and sent along */
    private static void cart(ServerLevel level) {
        for (int x = 38; x <= 50; x++) {
            level.setBlockAndUpdate(new BlockPos(x, Y, Z + 1), Blocks.RAIL.defaultBlockState());
        }
        EthanolMinecart cart = TorsionEntities.ETHANOL_MINECART.get().create(level, EntitySpawnReason.COMMAND);
        cart.setPos(42.5, Y, Z + 1.5);
        level.addFreshEntity(cart);
        ServerPlayer p = MaterialScenes.player(level);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 4));
        cart.interact(p, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    /* Books of Infinity and Power III spent on an arrow gun just ahead */
    private static void enchant(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        BlockPos at = STATION.east(8).south(5);
        level.setBlockAndUpdate(at, TorsionBlocks.ARROW_GUN.get().defaultBlockState());
        var all = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (var e : List.of(Map.entry(Enchantments.INFINITY, 1), Map.entry(Enchantments.POWER, 3))) {
            ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance(all.getOrThrow(e.getKey()),
                    e.getValue()));
            MachineEnchantments.useBook(level, at, p, book);
        }
    }

    private static void designate(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        BlockPos at = STATION.east(8);
        level.setBlockAndUpdate(at, TorsionBlocks.TNT_CANNON.get().defaultBlockState());
        ((LaunchCannonBlockEntity) level.getBlockEntity(at)).set(LaunchCannonBlockEntity.AIMED, 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.TARGET_DESIGNATOR.get()));
        p.getMainHandItem().use(level, p, InteractionHand.MAIN_HAND);
    }

    /* A laser gun of the player's by the station, sparing a few friends */
    private static void spared(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        BlockPos at = STATION.east(4);
        level.setBlockAndUpdate(at, TorsionBlocks.LASER_GUN.get().defaultBlockState());
        level.getBlockState(at).getBlock().setPlacedBy(level, at, level.getBlockState(at), p, ItemStack.EMPTY);
        TurretBlockEntity gun = (TurretBlockEntity) level.getBlockEntity(at);
        for (String name : List.of("Alder", "Birch", "Cedar", "Hazel", "Larch", "Maple", "Rowan", "Spruce",
                "Willow", "Yew")) {
            gun.spare(NameAndId.createOffline(name));
        }
        gun.openSpared(p);
    }

    /* Sticks offered from two planks in the hand crafter's grid */
    private static void craft(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.HAND_CRAFTER.get()));
        p.getMainHandItem().use(level, p, InteractionHand.MAIN_HAND);
        p.containerMenu.getSlot(1).set(new ItemStack(Items.OAK_PLANKS));
        p.containerMenu.getSlot(4).set(new ItemStack(Items.OAK_PLANKS));
        p.containerMenu.broadcastChanges();
    }

    /*
     * A survival flight on jet fuel, seen from behind: the jump key is held down in the game's
     * own key state, nothing is pressed on the real keyboard or mouse
     */
    private static void fly(Script s) {
        /* The station's menu is closed on the server too, or the worn pack would never reach the client */
        s.server(level -> MaterialScenes.player(level).closeContainer())
                .command("gamemode survival @p")
                .server(level -> MaterialScenes.player(level).setItemSlot(EquipmentSlot.CHEST, jetpack()))
                .look(STATION.getX() + 6.5, Y, STATION.getZ() + 0.5, 180, 10)
                .client(mc -> {
                    mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
                    if (mc.gui.hud.isHidden()) {
                        mc.gui.hud.toggle();
                    }
                    mc.gui.hud.getChat().clearMessages(false);
                    mc.options.keyJump.setDown(true);
                })
                .after(14).shot("m9_jetpack")
                .client(mc -> mc.options.keyJump.setDown(false))
                .note(mc -> String.format(Locale.ROOT, "jetpack, client: %.1f blocks up, rising %.2f a tick",
                        mc.player.getY() - Y, mc.player.getDeltaMovement().y));
        s.serverNote(level -> "jetpack, server: " + FuelHolder.amount(MaterialScenes.player(level)
                .getItemBySlot(EquipmentSlot.CHEST)) + " mB left of 24000");
        /* Spectating before the fall back */
        s.command("gamemode spectator @p")
                .server(level -> MaterialScenes.player(level).setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY))
                .client(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON)).after(5);
    }

    private static ItemStack jetpack() {
        ItemStack pack = new ItemStack(TorsionItems.JETPACK.get());
        FuelHolder.set(pack, TorsionFluids.JET_FUEL.source().get(), 24000);
        pack.set(TorsionComponents.PACK_WINGS, true);
        return pack;
    }

    private static void station(ServerLevel level) {
        level.setBlockAndUpdate(STATION.west(2), Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(STATION.west(), TorsionBlocks.DC_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        level.setBlockAndUpdate(STATION, TorsionBlocks.FILLING_STATION.get().defaultBlockState()
                .setValue(FillingStationBlock.FACING, Direction.WEST));
        FillingStationBlockEntity be = (FillingStationBlockEntity) level.getBlockEntity(STATION);
        be.setItem(FillingStationBlockEntity.FUEL, new ItemStack(TorsionItems.ETHANOL_CRYSTALS.get(), 16));
        be.setItem(FillingStationBlockEntity.INPUT, new ItemStack(TorsionItems.FUEL_TANK.get()));
    }

    /* A second's draw of the launcher: an explosion power of 4 */
    private static void launch(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        ItemStack launcher = new ItemStack(TorsionItems.FIREBALL_LAUNCHER.get());
        TensionCoilItem.setCharge(launcher, 100);
        p.setItemInHand(InteractionHand.MAIN_HAND, launcher);
        launcher.releaseUsing(level, p, launcher.getUseDuration(p) - 20);
    }

    /* The stun gun throws the cow back north; the gravel gun, with gravel to hand, kills what it then finds */
    private static void fire(ServerLevel level, Item tool, int charge) {
        ServerPlayer p = MaterialScenes.player(level);
        ItemStack gun = new ItemStack(tool);
        TensionCoilItem.setCharge(gun, charge);
        p.setItemInHand(InteractionHand.MAIN_HAND, gun);
        p.getInventory().add(new ItemStack(Items.GRAVEL));
        gun.use(level, p, InteractionHand.MAIN_HAND);
    }

    private static void build(ServerLevel level) {
        stand(level, 0, TorsionItems.STEEL_SWORD.get(), TorsionItems.STEEL_SHEARS.get(), true);
        stand(level, 3, TorsionItems.STEEL_PICKAXE.get(), TorsionItems.STEEL_AXE.get(), false);
        stand(level, 6, TorsionItems.STEEL_SHOVEL.get(), TorsionItems.STEEL_HOE.get(), false);
        stand(level, 9, TorsionItems.STEEL_SICKLE.get(), TorsionItems.STEEL_SICKLE.get(), false);
        for (BlockPos p : BlockPos.betweenClosed(FIELD.offset(-4, 0, -2), FIELD.offset(4, 0, 2))) {
            level.setBlockAndUpdate(p, Blocks.FARMLAND.defaultBlockState());
            level.setBlockAndUpdate(p.above(), ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        }
        level.setBlockAndUpdate(FIELD.offset(0, 0, -3), Blocks.WATER.defaultBlockState());
        bedrockStand(level, 0, TorsionItems.BEDROCK_PICKAXE.get(), TorsionItems.BEDROCK_AXE.get());
        bedrockStand(level, 3, TorsionItems.BEDROCK_SHOVEL.get(), TorsionItems.BEDROCK_HOE.get());
        bedrockStand(level, 6, TorsionItems.BEDROCK_SWORD.get(), TorsionItems.BEDROCK_SHEARS.get());
        bedrockStand(level, 9, TorsionItems.BEDROCK_SICKLE.get(), TorsionItems.BEDROCK_SICKLE.get());
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(TREE.offset(-2, 2, -2), TREE.offset(2, 4, 2))) {
            level.setBlock(p, leaves, Block.UPDATE_CLIENTS);
        }
        level.setBlock(TREE.offset(0, 5, 0), leaves, Block.UPDATE_CLIENTS);
        for (int y = 0; y < 5; y++) {
            level.setBlockAndUpdate(TREE.above(y), Blocks.OAK_LOG.defaultBlockState());
        }
        station(level);
        still(level, EntityTypes.COW, SURVEYOR.north(5));
        still(level, EntityTypes.CREEPER, SURVEYOR.north(9));
        ArmorStand goggles = new ArmorStand(level, SURVEYOR.getX() - 1.5, Y, SURVEYOR.getZ() - 3.5);
        goggles.setShowArms(true);
        goggles.setItemSlot(EquipmentSlot.HEAD, new ItemStack(TorsionItems.NIGHT_VISION_GOGGLES.get()));
        goggles.setItemSlot(EquipmentSlot.FEET, new ItemStack(TorsionItems.SPRING_BOOTS.get()));
        goggles.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(TorsionItems.ULTRASOUND.get()));
        level.addFreshEntity(goggles);
        BlockPos post = SURVEYOR.offset(2, 0, -4);
        level.setBlockAndUpdate(post, Blocks.POLISHED_ANDESITE.defaultBlockState());
        level.setBlockAndUpdate(post.above(), Blocks.POLISHED_ANDESITE.defaultBlockState());
        ItemFrame frame = new ItemFrame(level, post.above().south(), Direction.SOUTH);
        ItemStack fitted = BedrockGear.stack(TorsionItems.BEDROCK_HELMET.get(), level.registryAccess());
        fitted.set(TorsionComponents.NIGHT_VISION, Unit.INSTANCE);
        frame.setItem(fitted);
        level.addFreshEntity(frame);
    }

    private static void still(ServerLevel level, EntityType<? extends Mob> type, BlockPos at) {
        Mob m = type.create(level, EntitySpawnReason.COMMAND);
        m.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        m.setNoAi(true);
        m.setPersistenceRequired();
        level.addFreshEntity(m);
    }

    /* The range finder, then the motion tracker with the creeper set on the holder */
    private static void survey(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        for (Mob m : level.getEntitiesOfClass(Creeper.class, new AABB(SURVEYOR).inflate(12))) {
            m.setTarget(p);
        }
        for (Item tool : List.of(TorsionItems.RANGE_FINDER.get(), TorsionItems.MOTION_TRACKER.get())) {
            ItemStack stack = new ItemStack(tool);
            TensionCoilItem.setCharge(stack, 100);
            p.setItemInHand(InteractionHand.MAIN_HAND, stack);
            stack.use(level, p, InteractionHand.MAIN_HAND);
        }
    }

    private static void bedrockStand(ServerLevel level, int x, Item right, Item left) {
        ArmorStand stand = new ArmorStand(level, BEDROCK_STANDS.getX() + x + 0.5, Y, BEDROCK_STANDS.getZ() + 0.5);
        stand.setShowArms(true);
        stand.setItemSlot(EquipmentSlot.MAINHAND, BedrockGear.stack(right, level.registryAccess()));
        stand.setItemSlot(EquipmentSlot.OFFHAND, BedrockGear.stack(left, level.registryAccess()));
        if (x == 0) {
            stand.setItemSlot(EquipmentSlot.HEAD, BedrockGear.stack(TorsionItems.BEDROCK_HELMET.get(),
                    level.registryAccess()));
            stand.setItemSlot(EquipmentSlot.CHEST, BedrockGear.stack(TorsionItems.BEDROCK_CHESTPLATE.get(),
                    level.registryAccess()));
            stand.setItemSlot(EquipmentSlot.LEGS, BedrockGear.stack(TorsionItems.BEDROCK_LEGGINGS.get(),
                    level.registryAccess()));
            stand.setItemSlot(EquipmentSlot.FEET, BedrockGear.stack(TorsionItems.BEDROCK_BOOTS.get(),
                    level.registryAccess()));
        }
        level.addFreshEntity(stand);
    }

    private static void stand(ServerLevel level, int x, Item right, Item left, boolean armour) {
        ArmorStand stand = new ArmorStand(level, STANDS.getX() + x + 0.5, Y, STANDS.getZ() + 0.5);
        stand.setYRot(0);
        stand.setYBodyRot(0);
        stand.setShowArms(true);
        stand.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(right));
        stand.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(left));
        if (armour) {
            stand.setItemSlot(EquipmentSlot.HEAD, new ItemStack(TorsionItems.STEEL_HELMET.get()));
            stand.setItemSlot(EquipmentSlot.CHEST, new ItemStack(TorsionItems.STEEL_CHESTPLATE.get()));
            stand.setItemSlot(EquipmentSlot.LEGS, new ItemStack(TorsionItems.STEEL_LEGGINGS.get()));
            stand.setItemSlot(EquipmentSlot.FEET, new ItemStack(TorsionItems.STEEL_BOOTS.get()));
        }
        level.addFreshEntity(stand);
    }

    private static void fell(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        ItemStack held = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.BEDROCK_AXE.get()));
        p.gameMode.destroyBlock(TREE);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
    }

    private static void reap(ServerLevel level) {
        ServerPlayer p = MaterialScenes.player(level);
        ItemStack held = p.getMainHandItem().copy();
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TorsionItems.STEEL_SICKLE.get()));
        p.gameMode.destroyBlock(FIELD.above());
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
    }
}
