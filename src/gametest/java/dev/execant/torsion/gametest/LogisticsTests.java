/*
 * In-world tests of the item logistics machines
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.logistics.ItemCannonBlockEntity;
import dev.execant.torsion.logistics.ItemFilterBlockEntity;
import dev.execant.torsion.logistics.ItemPumpBlock;
import dev.execant.torsion.logistics.ItemPumpBlockEntity;
import dev.execant.torsion.logistics.SortingBlock;
import dev.execant.torsion.logistics.ScalableChestBlock;
import dev.execant.torsion.logistics.ScalableChestBlockEntity;
import dev.execant.torsion.logistics.ScalableChestMenu;
import dev.execant.torsion.logistics.SortingBlockEntity;
import dev.execant.torsion.logistics.VacuumBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class LogisticsTests {
    static final int MAX_TICKS = 200;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("sorting_machine_sends_items_by_its_filters", LogisticsTests::sorts),
            Map.entry("sorting_machine_takes_items_lying_on_it", LogisticsTests::lying),
            Map.entry("sorting_machine_needs_power", LogisticsTests::unpowered),
            Map.entry("item_filter_lets_in_only_what_matches", LogisticsTests::filters),
            Map.entry("item_filter_rules_and_redstone", LogisticsTests::filterRules),
            Map.entry("item_filter_needs_power", LogisticsTests::filterUnpowered),
            Map.entry("item_cannon_fires_into_another", LogisticsTests::cannon),
            Map.entry("item_cannon_holds_fire_with_no_target", LogisticsTests::cannonUnaimed),
            Map.entry("scalable_chest_grows_with_its_power", LogisticsTests::chest),
            Map.entry("scalable_chest_keeps_nine_slots_unpowered", LogisticsTests::chestUnpowered),
            Map.entry("scalable_chest_keeps_its_items_when_broken", LogisticsTests::chestBroken),
            Map.entry("scalable_chest_saves_its_high_slots", LogisticsTests::chestSaved));

    /** Tests of machines whose reach goes past their own test. */
    static final Map<String, Consumer<GameTestHelper>> AREA_TESTS = Map.ofEntries(
            Map.entry("vacuum_swallows_items_and_experience", LogisticsTests::vacuum),
            Map.entry("vacuum_empties_the_chest_beside_it", LogisticsTests::vacuumChest),
            Map.entry("vacuum_needs_power", LogisticsTests::vacuumUnpowered),
            Map.entry("item_refresher_keeps_items_from_despawning", LogisticsTests::refresher),
            Map.entry("item_refresher_needs_power", LogisticsTests::refresherUnpowered),
            Map.entry("item_pump_blows_along_a_line_of_pumps", LogisticsTests::pumpLine),
            Map.entry("item_pump_matches_by_narrow_common_tags", LogisticsTests::pumpTags),
            Map.entry("item_pump_sprays_into_the_open", LogisticsTests::pumpSpill),
            Map.entry("item_pump_needs_power", LogisticsTests::pumpUnpowered));

    private static final BlockPos SORTER = new BlockPos(2, 1, 2);

    private LogisticsTests() {
    }

    /*
     * A sorting machine at (2, 1, 2) with its shaft to the west, cobblestone
     * filtered south and dirt east, each into a chest
     */
    private static SortingBlockEntity sorter(GameTestHelper h, boolean powered) {
        h.setBlock(SORTER, TorsionBlocks.SORTING.get().defaultBlockState()
                .setValue(SortingBlock.FACING, Direction.WEST));
        if (powered) {
            ProcessingTests.engine(h, SORTER.west());
        }
        SortingBlockEntity be = h.getBlockEntity(SORTER, SortingBlockEntity.class);
        h.assertTrue(be.setFilter(0, new ItemStack(Items.COBBLESTONE)), "cobblestone filter refused");
        h.assertTrue(be.setFilter(SortingBlockEntity.ROW, new ItemStack(Items.DIRT)), "dirt filter refused");
        h.assertFalse(be.setFilter(1, new ItemStack(Items.COBBLESTONE)), "cobblestone filtered twice");
        h.setBlock(SORTER.south(), Blocks.CHEST);
        h.setBlock(SORTER.east(), Blocks.CHEST);
        return be;
    }

    private static int count(GameTestHelper h, BlockPos pos, Item item) {
        Container c = h.getBlockEntity(pos, ChestBlockEntity.class);
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) {
            n += c.getItem(i).is(item) ? c.getItem(i).getCount() : 0;
        }
        return n;
    }

    private static void sorts(GameTestHelper h) {
        sorter(h, true);
        h.setBlock(SORTER.above(), Blocks.CHEST);
        h.setBlock(SORTER.below(), Blocks.CHEST);
        Container above = h.getBlockEntity(SORTER.above(), ChestBlockEntity.class);
        above.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
        above.setItem(1, new ItemStack(Items.DIRT, 3));
        above.setItem(2, new ItemStack(Items.SAND, 2));
        h.succeedWhen(() -> {
            h.assertValueEqual(count(h, SORTER.south(), Items.COBBLESTONE), 4, "cobblestone south");
            h.assertValueEqual(count(h, SORTER.east(), Items.DIRT), 3, "dirt east");
            h.assertValueEqual(count(h, SORTER.below(), Items.SAND), 2, "sand below");
        });
    }

    private static void lying(GameTestHelper h) {
        sorter(h, true);
        Vec3 top = h.absoluteVec(Vec3.atBottomCenterOf(SORTER.above()));
        h.getLevel().addFreshEntity(new ItemEntity(h.getLevel(), top.x, top.y, top.z,
                new ItemStack(Items.COBBLESTONE, 5), 0, 0, 0));
        h.succeedWhen(() -> h.assertValueEqual(count(h, SORTER.south(), Items.COBBLESTONE), 5,
                "cobblestone south"));
    }

    /* An item filter at (2, 1, 2) turned by an engine to its west, its template an oak log */
    private static ItemFilterBlockEntity filter(GameTestHelper h, boolean powered) {
        h.setBlock(SORTER, TorsionBlocks.ITEM_FILTER.get());
        if (powered) {
            ProcessingTests.engine(h, SORTER.west());
        }
        ItemFilterBlockEntity be = h.getBlockEntity(SORTER, ItemFilterBlockEntity.class);
        be.setItem(ItemFilterBlockEntity.TEMPLATE, new ItemStack(Items.OAK_LOG));
        return be;
    }

    /* A hopper above feeds it; only oak logs pass, and of those not the blacklisted named one */
    private static void filters(GameTestHelper h) {
        ItemFilterBlockEntity be = filter(h, true);
        ItemStack named = new ItemStack(Items.OAK_LOG);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("kept"));
        be.setItem(ItemFilterBlockEntity.BLACKLIST, named.copy());
        h.setBlock(SORTER.above(), Blocks.HOPPER);
        Container hopper = h.getBlockEntity(SORTER.above(), HopperBlockEntity.class);
        hopper.setItem(0, new ItemStack(Items.BIRCH_LOG, 2));
        hopper.setItem(1, new ItemStack(Items.OAK_LOG, 3));
        hopper.setItem(2, named);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.getItem(ItemFilterBlockEntity.BUFFER).getCount(), 3, "oak logs let in");
            h.assertTrue(be.getItem(ItemFilterBlockEntity.BUFFER).is(Items.OAK_LOG), "buffer holds oak");
            h.assertValueEqual(hopper.getItem(0).getCount(), 2, "birch logs held back");
            h.assertValueEqual(hopper.getItem(2).getCount(), 1, "blacklisted log held back");
        });
    }

    private static void filterRules(GameTestHelper h) {
        ItemFilterBlockEntity be = filter(h, true);
        h.runAfterDelay(5, () -> {
            h.assertTrue(be.accepts(new ItemStack(Items.OAK_LOG)), "oak log refused");
            h.assertFalse(be.accepts(new ItemStack(Items.BIRCH_LOG)), "birch log taken");
            be.cycle(ItemFilterBlockEntity.ITEM);
            be.cycle(ItemFilterBlockEntity.ITEM);
            h.assertFalse(be.accepts(new ItemStack(Items.BIRCH_LOG)), "birch log taken without its tags");
            be.cycle(ItemFilterBlockEntity.TAGS);
            be.cycle(ItemFilterBlockEntity.TAGS);
            h.assertTrue(be.accepts(new ItemStack(Items.BIRCH_LOG)), "birch log refused with item and tags ignored");
            be.cycle(ItemFilterBlockEntity.MOD);
            h.assertFalse(be.accepts(new ItemStack(Items.BIRCH_LOG)), "vanilla log taken with the mod mismatched");
            h.setBlock(SORTER.north(), Blocks.REDSTONE_BLOCK);
            h.assertTrue(be.accepts(new ItemStack(Items.BIRCH_LOG)), "redstone did not turn the answer over");
            h.succeed();
        });
    }

    private static void filterUnpowered(GameTestHelper h) {
        ItemFilterBlockEntity be = filter(h, false);
        h.runAfterDelay(5, () -> {
            h.assertFalse(be.accepts(new ItemStack(Items.OAK_LOG)), "oak log taken without power");
            h.succeed();
        });
    }

    /* A vacuum at (2, 1, 2) turned by an engine to its west */
    private static VacuumBlockEntity vacuum(GameTestHelper h, boolean powered) {
        h.setBlock(SORTER, TorsionBlocks.VACUUM.get());
        if (powered) {
            ProcessingTests.engine(h, SORTER.west());
        }
        return h.getBlockEntity(SORTER, VacuumBlockEntity.class);
    }

    /* A finished test stays in the world, still running: take out a machine that reaches past its own */
    static void halt(GameTestHelper h, BlockPos machine) {
        h.setBlock(machine, Blocks.AIR);
    }

    private static int held(VacuumBlockEntity be, Item item) {
        return be.items().stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }

    /* Cobblestone and an orb three blocks off are drawn in; the experience then comes back out */
    private static void vacuum(GameTestHelper h) {
        VacuumBlockEntity be = vacuum(h, true);
        Vec3 off = h.absoluteVec(new Vec3(4.5, 1.2, 4.5));
        h.getLevel().addFreshEntity(new ItemEntity(h.getLevel(), off.x, off.y, off.z,
                new ItemStack(Items.COBBLESTONE, 5)));
        h.getLevel().addFreshEntity(new ExperienceOrb(h.getLevel(), off.x, off.y, off.z, 7));
        h.succeedWhen(() -> {
            h.assertValueEqual(held(be, Items.COBBLESTONE), 5, "cobblestone inside");
            h.assertValueEqual(be.experience(), 7, "experience kept");
            be.release();
            h.assertValueEqual(be.experience(), 0, "experience left after letting it out");
            halt(h, SORTER);
        });
    }

    private static void vacuumChest(GameTestHelper h) {
        VacuumBlockEntity be = vacuum(h, true);
        h.setBlock(SORTER.south(), Blocks.CHEST);
        ChestBlockEntity chest = h.getBlockEntity(SORTER.south(), ChestBlockEntity.class);
        chest.setItem(3, new ItemStack(Items.DIRT, 10));
        h.succeedWhen(() -> {
            h.assertValueEqual(held(be, Items.DIRT), 10, "dirt inside");
            h.assertTrue(chest.isEmpty(), "chest emptied");
            halt(h, SORTER);
        });
    }

    private static void vacuumUnpowered(GameTestHelper h) {
        VacuumBlockEntity be = vacuum(h, false);
        h.setBlock(SORTER.south(), Blocks.CHEST);
        h.getBlockEntity(SORTER.south(), ChestBlockEntity.class).setItem(0, new ItemStack(Items.DIRT, 10));
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(held(be, Items.DIRT), 0, "dirt taken without power");
            h.succeed();
        });
    }

    /* Turned from below at 256 rad/s, a cannon at (3, 2, 2) holding cobblestone, a second one at (3, 2, 5) */
    private static ItemCannonBlockEntity[] cannons(GameTestHelper h) {
        AggregatorTests.turnedUp(h, false, TorsionBlocks.ITEM_CANNON.get());
        ItemCannonBlockEntity from = h.getBlockEntity(new BlockPos(3, 2, 2), ItemCannonBlockEntity.class);
        from.setItem(4, new ItemStack(Items.COBBLESTONE, 3));
        h.setBlock(new BlockPos(3, 2, 5), TorsionBlocks.ITEM_CANNON.get());
        return new ItemCannonBlockEntity[] {from, h.getBlockEntity(new BlockPos(3, 2, 5), ItemCannonBlockEntity.class)};
    }

    private static void cannon(GameTestHelper h) {
        ItemCannonBlockEntity[] c = cannons(h);
        c[0].aim(h.getLevel().dimension(), h.absolutePos(new BlockPos(3, 2, 5)));
        h.succeedWhen(() -> {
            h.assertTrue(c[0].isEmpty(), "cobblestone left in the first");
            h.assertValueEqual(c[1].getItem(0).getCount(), 3, "cobblestone in the second");
        });
    }

    private static void cannonUnaimed(GameTestHelper h) {
        ItemCannonBlockEntity[] c = cannons(h);
        c[0].aim(h.getLevel().dimension(), h.absolutePos(new BlockPos(0, 2, 0)));
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(c[0].getItem(4).getCount(), 3, "cobblestone fired at nothing");
            h.succeed();
        });
    }

    /* A scalable chest at (2, 1, 2), its shaft to the west where the engine may be */
    private static ScalableChestBlockEntity chest(GameTestHelper h, boolean powered) {
        h.setBlock(SORTER, TorsionBlocks.SCALABLE_CHEST.get().defaultBlockState()
                .setValue(ScalableChestBlock.FACING, Direction.WEST));
        if (powered) {
            ProcessingTests.engine(h, SORTER.west());
        }
        return h.getBlockEntity(SORTER, ScalableChestBlockEntity.class);
    }

    /* 262 kW is room for all 972 slots, and it opens once the power has held a second */
    private static void chest(GameTestHelper h) {
        ScalableChestBlockEntity be = chest(h, true);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.slots(), ScalableChestBlockEntity.SIZE, "slots");
            h.assertTrue(be.canPlaceItem(971, new ItemStack(Items.DIRT)), "last slot shut");
            h.assertTrue(be.canOpen(), "chest shut");
            be.setItem(ScalableChestBlockEntity.PAGE + 2, new ItemStack(Items.EMERALD, 4));
            Player p = h.makeMockPlayer(GameType.SURVIVAL);
            ScalableChestMenu menu = (ScalableChestMenu) be.createMenu(0, p.getInventory(), p);
            h.assertTrue(menu.clickMenuButton(p, ScalableChestMenu.NEXT_BUTTON), "page not turned");
            h.assertValueEqual(menu.page(), 1, "page");
            h.assertValueEqual(menu.getSlot(2).getItem().getCount(), 4, "emeralds on the second page");
            h.assertFalse(menu.clickMenuButton(p, ScalableChestMenu.PREVIOUS_BUTTON + 5), "unknown button taken");
        });
    }

    private static void chestUnpowered(GameTestHelper h) {
        ScalableChestBlockEntity be = chest(h, false);
        h.runAfterDelay(20, () -> {
            h.assertValueEqual(be.slots(), ScalableChestBlockEntity.BASE, "slots");
            h.assertTrue(be.canPlaceItem(8, new ItemStack(Items.DIRT)), "ninth slot shut");
            h.assertFalse(be.canPlaceItem(9, new ItemStack(Items.DIRT)), "tenth slot open");
            h.assertFalse(be.canOpen(), "opens without power");
            h.succeed();
        });
    }

    /* Saved and loaded again, as when its chunk unloads: slots past 255 too */
    private static void chestSaved(GameTestHelper h) {
        ScalableChestBlockEntity be = chest(h, false);
        be.setItem(700, new ItemStack(Items.DIAMOND, 7));
        be.setItem(3, new ItemStack(Items.STICK, 2));
        CompoundTag tag = be.saveWithoutMetadata(h.getLevel().registryAccess());
        h.setBlock(SORTER, Blocks.AIR);
        ScalableChestBlockEntity loaded = chest(h, false);
        loaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, h.getLevel().registryAccess(),
                tag));
        h.assertValueEqual(loaded.getItem(700).getCount(), 7, "diamonds kept");
        h.assertValueEqual(loaded.getItem(3).getCount(), 2, "sticks kept");
        h.succeed();
    }

    /* Broken, its item carries what it held into the chest placed from it */
    private static void chestBroken(GameTestHelper h) {
        ScalableChestBlockEntity be = chest(h, false);
        be.setItem(700, new ItemStack(Items.DIAMOND, 7));
        be.setItem(3, new ItemStack(Items.STICK, 2));
        h.getLevel().destroyBlock(h.absolutePos(SORTER), true);
        h.runAfterDelay(2, () -> {
            ItemStack dropped = h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(SORTER))
                    .inflate(2)).stream().map(ItemEntity::getItem)
                    .filter(s -> s.is(TorsionItems.SCALABLE_CHEST.get())).findFirst().orElse(ItemStack.EMPTY);
            h.assertFalse(dropped.isEmpty(), "no chest dropped");
            ScalableChestBlockEntity placed = chest(h, false);
            placed.applyComponentsFromItemStack(dropped);
            h.assertValueEqual(placed.getItem(700).getCount(), 7, "diamonds kept");
            h.assertValueEqual(placed.getItem(3).getCount(), 2, "sticks kept");
            h.succeed();
        });
    }

    /* Cobblestone two blocks from a refresher, ten ticks from despawning */
    private static ItemEntity aging(GameTestHelper h, boolean powered) {
        h.setBlock(SORTER, TorsionBlocks.ITEM_REFRESHER.get());
        if (powered) {
            ProcessingTests.engine(h, SORTER.west());
        }
        Vec3 at = h.absoluteVec(new Vec3(4.5, 1.2, 2.5));
        ItemEntity e = new ItemEntity(h.getLevel(), at.x, at.y, at.z, new ItemStack(Items.COBBLESTONE), 0, 0, 0);
        e.lifespan = 10;
        h.getLevel().addFreshEntity(e);
        return e;
    }

    private static void refresher(GameTestHelper h) {
        h.runAfterDelay(60, () -> {
            ItemEntity e = aging(h, true);
            h.runAfterDelay(60, () -> {
                h.assertTrue(e.isAlive(), "cobblestone despawned");
                h.assertTrue(e.lifespan > e.getAge(), "lifespan not pushed past its age");
                halt(h, SORTER);
                h.succeed();
            });
        });
    }

    private static void refresherUnpowered(GameTestHelper h) {
        ItemEntity e = aging(h, false);
        h.runAfterDelay(40, () -> {
            h.assertFalse(e.isAlive(), "cobblestone kept without power");
            h.succeed();
        });
    }

    private static void unpowered(GameTestHelper h) {
        sorter(h, false);
        h.setBlock(SORTER.above(), Blocks.CHEST);
        Container above = h.getBlockEntity(SORTER.above(), ChestBlockEntity.class);
        above.setItem(0, new ItemStack(Items.COBBLESTONE, 4));
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(count(h, SORTER.south(), Items.COBBLESTONE), 0, "cobblestone moved");
            h.succeed();
        });
    }

    private static final BlockPos PUMP = new BlockPos(2, 1, 2);

    /* An item pump at (2, 1, 2) blowing north out of a chest to its south, turned from the west */
    private static ItemPumpBlockEntity pump(GameTestHelper h, boolean powered, ItemStack... load) {
        h.setBlock(PUMP.south(), Blocks.CHEST);
        Container source = h.getBlockEntity(PUMP.south(), ChestBlockEntity.class);
        for (int i = 0; i < load.length; i++) {
            source.setItem(i, load[i]);
        }
        h.setBlock(PUMP, TorsionBlocks.ITEM_PUMP.get().defaultBlockState()
                .setValue(ItemPumpBlock.FACING, Direction.NORTH));
        if (powered) {
            ProcessingTests.engine(h, PUMP.west());
        }
        return h.getBlockEntity(PUMP, ItemPumpBlockEntity.class);
    }

    /* A second pump turns the stream up into a chest; the dirt the first one's filter names stays behind */
    private static void pumpLine(GameTestHelper h) {
        h.setBlock(PUMP.north(), TorsionBlocks.ITEM_PUMP.get().defaultBlockState()
                .setValue(ItemPumpBlock.FACING, Direction.UP));
        h.setBlock(PUMP.north().above(), Blocks.CHEST);
        ItemPumpBlockEntity be = pump(h, true, new ItemStack(Items.COBBLESTONE, 10), new ItemStack(Items.DIRT, 5));
        be.setFilter(0, new ItemStack(Items.DIRT));
        h.succeedWhen(() -> {
            h.assertValueEqual(count(h, PUMP.north().above(), Items.COBBLESTONE), 10, "cobblestone moved");
            h.assertValueEqual(count(h, PUMP.south(), Items.DIRT), 5, "dirt left");
        });
    }

    /* Only iron ore, but deepslate iron ore shares c:ores/iron; gold ore stays */
    private static void pumpTags(GameTestHelper h) {
        h.setBlock(PUMP.north(), Blocks.CHEST);
        ItemPumpBlockEntity be = pump(h, true, new ItemStack(Items.DEEPSLATE_IRON_ORE, 3),
                new ItemStack(Items.GOLD_ORE, 2));
        be.setFilter(4, new ItemStack(Items.IRON_ORE));
        be.toggle(ItemPumpBlockEntity.WHITELIST);
        h.succeedWhen(() -> {
            h.assertValueEqual(count(h, PUMP.north(), Items.DEEPSLATE_IRON_ORE), 3, "deepslate iron ore moved");
            h.assertValueEqual(count(h, PUMP.south(), Items.GOLD_ORE), 2, "gold ore left");
        });
    }

    private static void pumpSpill(GameTestHelper h) {
        pump(h, true, new ItemStack(Items.COBBLESTONE, 6));
        h.succeedWhen(() -> {
            h.assertValueEqual(count(h, PUMP.south(), Items.COBBLESTONE), 0, "cobblestone left");
            AABB around = new AABB(h.absolutePos(PUMP)).inflate(8);
            int loose = h.getLevel().getEntitiesOfClass(ItemEntity.class, around).stream()
                    .mapToInt(e -> e.getItem().getCount()).sum();
            h.assertValueEqual(loose, 6, "cobblestone sprayed");
        });
    }

    private static void pumpUnpowered(GameTestHelper h) {
        h.setBlock(PUMP.north(), Blocks.CHEST);
        pump(h, false, new ItemStack(Items.COBBLESTONE, 6));
        h.runAfterDelay(40, () -> {
            h.assertValueEqual(count(h, PUMP.south(), Items.COBBLESTONE), 6, "cobblestone left");
            h.succeed();
        });
    }
}
