/*
 * Game tests for the machines that move ground: the bedrock breaker, pile
 * driver, block filler, line builder, borer and sonic borer
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import dev.execant.torsion.transmission.ShaftBlock;
import dev.execant.torsion.world.BedrockBreakerBlock;
import dev.execant.torsion.world.BedrockBreakerBlockEntity;
import dev.execant.torsion.world.BedrockSliceBlock;
import dev.execant.torsion.world.BlockFillerBlockEntity;
import dev.execant.torsion.world.BorerBlock;
import dev.execant.torsion.world.BorerBlockEntity;
import dev.execant.torsion.world.LineBuilderBlock;
import dev.execant.torsion.world.LineBuilderBlockEntity;
import dev.execant.torsion.world.PileDriverBlock;
import dev.execant.torsion.world.PileDriverBlockEntity;
import dev.execant.torsion.world.SonicBorerBlock;
import dev.execant.torsion.world.SonicBorerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

final class MiningTests {
    /* A breaker turned at 4096 rad/s takes 240 ticks a step */
    static final int MAX_TICKS = 600;

    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.ofEntries(
            Map.entry("bedrock_breaker_clears_stone_and_slices_bedrock", MiningTests::slices),
            Map.entry("bedrock_breaker_grinds_the_last_slice_to_dust", MiningTests::dust),
            Map.entry("bedrock_breaker_needs_its_torque", MiningTests::weak),
            Map.entry("pile_driver_needs_its_torque", MiningTests::weakDriver),
            Map.entry("block_filler_fills_a_pit_from_the_bottom", MiningTests::filler),
            Map.entry("block_filler_needs_power", MiningTests::fillerIdle),
            Map.entry("line_builder_pushes_a_line_out", MiningTests::builder),
            Map.entry("line_builder_will_not_push_a_chest", MiningTests::builderBlocked));

    /* Its blows shake and shatter things well past its own bench, so these run alone */
    static final Map<String, Consumer<GameTestHelper>> ALONE = Map.of(
            "pile_driver_breaks_a_layer_and_drives_its_pile", MiningTests::driver);

    /* Built on the quarry, which has room for a whole face */
    static final Map<String, Consumer<GameTestHelper>> QUARRY = Map.of(
            "borer_cuts_its_face_and_moves_on", MiningTests::borer,
            "borer_jams_on_bedrock", MiningTests::borerJammed,
            "borer_keeps_stone_whole_with_silk_touch", MiningTests::borerSilk);

    /* Blasts and bursts that carry well past the quarry, run alone on it */
    static final Map<String, Consumer<GameTestHelper>> SONIC = Map.of(
            "sonic_borer_breaks_out_a_plane", MiningTests::sonic,
            "sonic_borer_will_not_blast_at_bedrock", MiningTests::sonicBlocked,
            "sonic_borer_bursts_on_too_much_power", MiningTests::sonicBurst);

    private static final BlockPos BREAKER = new BlockPos(3, 1, 2);

    private MiningTests() {
    }

    /*
     * A gas turbine at (1, 1, 2), already at speed, through a diamond gearbox at 16:1 gives the breaker
     * 16384 Nm at 4096 rad/s; or with {@code geared} off, the turbine's own 1024 Nm through a diamond shaft
     */
    private static BedrockBreakerBlockEntity breaker(GameTestHelper h, boolean geared) {
        BlockPos at = new BlockPos(1, 1, 2);
        EngineBlockEntity engine = EngineTests.engine(h, at, TorsionBlocks.GAS_TURBINE.get());
        for (int i = 0; i < 3; i++) {
            EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        }
        EngineTests.spunUp(h, engine);
        BlockPos box = at.east();
        if (geared) {
            GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.DIAMOND).get();
            h.setBlock(box, block.defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
            ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.DIAMOND).get());
            stack.set(TorsionComponents.RATIO, 16);
            stack.set(TorsionComponents.LUBRICANT, 1000);
            h.getBlockEntity(box, GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
        } else {
            /* Steel would fly apart at the turbine's speed */
            h.setBlock(box, TorsionBlocks.SHAFTS.get(ShaftMaterial.DIAMOND).get().defaultBlockState()
                    .setValue(ShaftBlock.FACING, Direction.EAST));
        }
        h.setBlock(BREAKER, TorsionBlocks.BEDROCK_BREAKER.get().defaultBlockState()
                .setValue(BedrockBreakerBlock.FACING, Direction.EAST));
        return h.getBlockEntity(BREAKER, BedrockBreakerBlockEntity.class);
    }

    private static void halt(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 2), Blocks.AIR);
    }

    /* Stone in front goes without a drop, then the bedrock behind it starts to wear */
    private static void slices(GameTestHelper h) {
        breaker(h, true);
        h.setBlock(BREAKER.east(), Blocks.STONE);
        h.setBlock(BREAKER.east(2), Blocks.BEDROCK);
        h.succeedWhen(() -> {
            h.assertBlockPresent(Blocks.AIR, BREAKER.east());
            BlockState slice = h.getBlockState(BREAKER.east(2));
            h.assertTrue(slice.is(TorsionBlocks.BEDROCK_SLICE.get()), "no slice: " + slice);
            h.assertValueEqual(slice.getValue(BedrockSliceBlock.FACING), Direction.WEST, "worn side");
            halt(h);
        });
    }

    /* The last sixteenth of a slice comes out as dust, into the chest on the breaker */
    private static void dust(GameTestHelper h) {
        breaker(h, true);
        h.setBlock(BREAKER.above(), Blocks.CHEST);
        h.setBlock(BREAKER.east(), TorsionBlocks.BEDROCK_SLICE.get().defaultBlockState()
                .setValue(BedrockSliceBlock.FACING, Direction.WEST).setValue(BedrockSliceBlock.STAGE, 15));
        Container chest = h.getBlockEntity(BREAKER.above(), ChestBlockEntity.class);
        h.succeedWhen(() -> {
            h.assertBlockPresent(Blocks.AIR, BREAKER.east());
            h.assertTrue(chest.getItem(0).is(TorsionItems.BEDROCK_DUST.get()), "no dust: " + chest.getItem(0));
            h.assertValueEqual(chest.getItem(0).getCount(), BedrockBreakerBlockEntity.DUST, "dust");
            halt(h);
        });
    }

    /* 64 MW at 1024 Nm is power enough but too little torque */
    private static void weak(GameTestHelper h) {
        breaker(h, false);
        h.setBlock(BREAKER.east(), Blocks.BEDROCK);
        h.runAfterDelay(300, () -> {
            h.assertBlockPresent(TorsionBlocks.SHAFTS.get(ShaftMaterial.DIAMOND).get(), new BlockPos(2, 1, 2));
            h.assertBlockPresent(Blocks.BEDROCK, BREAKER.east());
            halt(h);
            h.succeed();
        });
    }

    private static final BlockPos DRIVER = new BlockPos(4, 2, 2);

    private static void bedrockGearbox(GameTestHelper h, BlockPos pos, int ratio) {
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.BEDROCK).get();
        h.setBlock(pos, block.defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.BEDROCK).get());
        stack.set(TorsionComponents.RATIO, ratio);
        h.getBlockEntity(pos, GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
    }

    /*
     * A performance engine geared down through bedrock gearboxes from the west, along the top of the
     * bench: at 16:1, 16:1 and 2:1 it gives 131072 Nm at 2 rad/s, a blow every 18 ticks
     */
    private static PileDriverBlockEntity driver(GameTestHelper h, int... ratios) {
        BlockPos at = DRIVER.west(ratios.length + 1);
        ProcessingTests.engine(h, at);
        for (int ratio : ratios) {
            at = at.east();
            bedrockGearbox(h, at, ratio);
        }
        h.setBlock(DRIVER, TorsionBlocks.PILE_DRIVER.get().defaultBlockState()
                .setValue(PileDriverBlock.AXIS, Direction.Axis.X));
        return h.getBlockEntity(DRIVER, PileDriverBlockEntity.class);
    }

    private static int loose(GameTestHelper h, Item item) {
        AABB around = new AABB(h.absolutePos(DRIVER)).inflate(8);
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, around).stream()
                .filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
    }

    /*
     * Stone crushes to cobblestone before it breaks, obsidian takes five blows, a pig under the hammer
     * dies and glass nearby shatters; once the layer is clear the pile goes down into it
     */
    private static void driver(GameTestHelper h) {
        PileDriverBlockEntity be = driver(h, 16, 16, 2);
        BlockPos layer = DRIVER.below();
        h.setBlock(layer.west(2), Blocks.STONE);
        h.setBlock(layer.north(2), Blocks.DIRT);
        h.setBlock(layer.east(2), Blocks.OBSIDIAN);
        h.setBlock(DRIVER.east(2).south(2), Blocks.GLASS);
        h.spawnWithNoFreeWill(EntityTypes.PIG, layer);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.depth(), 1, "depth");
            h.assertBlockPresent(TorsionBlocks.PILE.get(), layer);
            h.assertBlockPresent(Blocks.STONE, layer.below());
            h.assertBlockPresent(Blocks.AIR, DRIVER.east(2).south(2));
            h.assertEntityNotPresent(EntityTypes.PIG);
            h.assertValueEqual(loose(h, Items.COBBLESTONE), 1, "cobblestone");
            h.assertValueEqual(loose(h, Items.OBSIDIAN), 1, "obsidian");
            h.setBlock(DRIVER.west(4), Blocks.AIR);
        });
    }

    /* 65536 Nm is not enough to lift the hammer however fast it turns */
    private static void weakDriver(GameTestHelper h) {
        driver(h, 16, 16);
        h.setBlock(DRIVER.below(), Blocks.STONE);
        h.runAfterDelay(60, () -> {
            h.assertBlockPresent(Blocks.STONE, DRIVER.below());
            h.setBlock(DRIVER.west(3), Blocks.AIR);
            h.succeed();
        });
    }

    private static final BlockPos FILLER = new BlockPos(2, 3, 2);

    /* A filler over a pit 3 across and 2 deep with water standing in one corner, holding ten dirt */
    private static BlockFillerBlockEntity filler(GameTestHelper h, boolean powered) {
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                if (x == 0 || x == 4 || z == 0 || z == 4) {
                    h.setBlock(x, 1, z, Blocks.STONE);
                    h.setBlock(x, 2, z, Blocks.STONE);
                }
            }
        }
        h.setBlock(1, 1, 1, Blocks.WATER);
        h.setBlock(FILLER, TorsionBlocks.BLOCK_FILLER.get());
        if (powered) {
            ProcessingTests.engine(h, FILLER.west());
        }
        BlockFillerBlockEntity be = h.getBlockEntity(FILLER, BlockFillerBlockEntity.class);
        be.setItem(0, new ItemStack(Items.DIRT, 10));
        return be;
    }

    private static int dirt(GameTestHelper h, int y) {
        int n = 0;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                n += h.getBlockState(new BlockPos(x, y, z)).is(Blocks.DIRT) ? 1 : 0;
            }
        }
        return n;
    }

    private static void filler(GameTestHelper h) {
        BlockFillerBlockEntity be = filler(h, true);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(0).isEmpty(), "dirt left in the filler");
            h.assertValueEqual(dirt(h, 1), 9, "dirt on the floor of the pit, over the water too");
            h.assertValueEqual(dirt(h, 2), 1, "dirt above it");
            h.assertBlockPresent(Blocks.DIRT, FILLER.below());
            h.setBlock(FILLER.west(), Blocks.AIR);
        });
    }

    /* Nothing is laid without power, and blocks that carry contents are refused */
    private static void fillerIdle(GameTestHelper h) {
        BlockFillerBlockEntity be = filler(h, false);
        h.assertFalse(be.canPlaceItem(0, new ItemStack(Items.CHEST)), "a chest accepted");
        h.runAfterDelay(60, () -> {
            h.assertValueEqual(be.getItem(0).getCount(), 10, "dirt in the filler");
            h.assertBlockPresent(Blocks.WATER, new BlockPos(1, 1, 1));
            h.succeed();
        });
    }

    private static final BlockPos BUILDER = new BlockPos(2, 1, 2);

    /* A performance engine geared 4:1 down to 1024 Nm from the west, two stone in front, two cobblestone in store */
    private static LineBuilderBlockEntity builder(GameTestHelper h, Block ahead) {
        ProcessingTests.engine(h, BUILDER.west(2));
        TransmissionTests.gearbox(h, BUILDER.west(), 4, Direction.EAST);
        h.setBlock(BUILDER, TorsionBlocks.LINE_BUILDER.get().defaultBlockState()
                .setValue(LineBuilderBlock.FACING, Direction.EAST));
        h.setBlock(BUILDER.east(), ahead);
        h.setBlock(BUILDER.east(2), Blocks.STONE);
        LineBuilderBlockEntity be = h.getBlockEntity(BUILDER, LineBuilderBlockEntity.class);
        be.setItem(4, new ItemStack(Items.COBBLESTONE, 2));
        return be;
    }

    private static void builder(GameTestHelper h) {
        LineBuilderBlockEntity be = builder(h, Blocks.STONE);
        h.succeedWhen(() -> {
            h.assertTrue(be.getItem(4).isEmpty(), "cobblestone left in store");
            h.assertBlockPresent(Blocks.COBBLESTONE, BUILDER.east());
            h.assertBlockPresent(Blocks.COBBLESTONE, BUILDER.east(2));
            h.assertBlockPresent(Blocks.STONE, BUILDER.east(3));
            h.assertBlockPresent(Blocks.STONE, BUILDER.east(4));
            h.assertBlockPresent(Blocks.AIR, BUILDER.east(5));
            h.setBlock(BUILDER.west(2), Blocks.AIR);
        });
    }

    private static void builderBlocked(GameTestHelper h) {
        LineBuilderBlockEntity be = builder(h, Blocks.CHEST);
        h.runAfterDelay(80, () -> {
            h.assertValueEqual(be.getItem(4).getCount(), 2, "cobblestone in store");
            h.assertBlockPresent(Blocks.CHEST, BUILDER.east());
            h.assertBlockPresent(Blocks.STONE, BUILDER.east(2));
            h.setBlock(BUILDER.west(2), Blocks.AIR);
            h.succeed();
        });
    }

    private static final BlockPos BORER = new BlockPos(1, 1, 4);

    /*
     * A borer facing east off a gas turbine at full speed, before a wall of stone 3 deep that fills its
     * face, a chest on top; set to cut the 3 by 3 at the bottom of the middle
     */
    private static BorerBlockEntity borer(GameTestHelper h, Block wall) {
        EngineBlockEntity engine = EngineTests.engine(h, BORER.west(), TorsionBlocks.GAS_TURBINE.get());
        for (int i = 0; i < 3; i++) {
            EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        }
        EngineTests.spunUp(h, engine);
        for (BlockPos p : BlockPos.betweenClosed(BORER.offset(1, 0, -3), BORER.offset(3, 4, 3))) {
            h.setBlock(p.immutable(), wall);
        }
        h.setBlock(BORER, TorsionBlocks.BORER.get().defaultBlockState().setValue(BorerBlock.FACING, Direction.EAST));
        h.setBlock(BORER.above(), Blocks.CHEST);
        BorerBlockEntity be = h.getBlockEntity(BORER, BorerBlockEntity.class);
        for (int i = 2; i <= 4; i++) {
            for (int j = 2; j <= 4; j++) {
                be.setCut(i, j, true);
            }
        }
        return be;
    }

    private static int cobblestone(GameTestHelper h) {
        ChestBlockEntity chest = h.getBlockEntity(BORER.above(), ChestBlockEntity.class);
        int n = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            n += chest.getItem(i).is(Items.COBBLESTONE) ? chest.getItem(i).getCount() : 0;
        }
        return n;
    }

    /* The whole face first, then only the cells set: 35 cobblestone and 9 more for each cut after */
    private static void borer(GameTestHelper h) {
        BorerBlockEntity be = borer(h, Blocks.STONE);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.step(), 4, "step");
            h.assertFalse(be.jammed(), "borer jammed");
            for (BlockPos p : BlockPos.betweenClosed(BORER.offset(1, 0, -3), BORER.offset(1, 4, 3))) {
                h.assertBlockPresent(Blocks.AIR, p);
            }
            h.assertBlockPresent(Blocks.AIR, BORER.offset(3, 2, 1));
            h.assertBlockPresent(Blocks.STONE, BORER.offset(3, 3, 0));
            h.assertBlockPresent(Blocks.STONE, BORER.offset(3, 0, 2));
            h.assertValueEqual(cobblestone(h), 35 + 9 + 9, "cobblestone in the chest");
            h.setBlock(BORER.west(), Blocks.AIR);
        });
    }

    private static void borerSilk(GameTestHelper h) {
        BorerBlockEntity be = borer(h, Blocks.STONE);
        DefenceTests.enchant(h, BORER, Enchantments.SILK_TOUCH, 1);
        h.succeedWhen(() -> {
            h.assertValueEqual(be.step(), 4, "step");
            ChestBlockEntity chest = h.getBlockEntity(BORER.above(), ChestBlockEntity.class);
            int stone = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                stone += chest.getItem(i).is(Items.STONE) ? chest.getItem(i).getCount() : 0;
            }
            h.assertValueEqual(stone, 35 + 9 + 9, "stone in the chest");
            h.assertValueEqual(cobblestone(h), 0, "cobblestone in the chest");
            h.setBlock(BORER.west(), Blocks.AIR);
        });
    }

    private static void borerJammed(GameTestHelper h) {
        BorerBlockEntity be = borer(h, Blocks.STONE);
        h.setBlock(BORER.offset(1, 2, 2), Blocks.BEDROCK);
        h.succeedWhen(() -> {
            h.assertTrue(be.jammed(), "borer still cutting");
            h.assertValueEqual(be.step(), 1, "step");
            h.assertBlockPresent(Blocks.STONE, BORER.east());
            h.setBlock(BORER.west(), Blocks.AIR);
        });
    }

    private static final BlockPos HORN = new BlockPos(2, 3, 4);

    /*
     * A sonic borer facing east before a 7x7 wall of stone 4 blocks off, the floor taken up between so the
     * first plane it meets is the wall, off a performance engine geared 16:1 down to 4096 Nm: 4 kPa a tick
     */
    private static SonicBorerBlockEntity sonic(GameTestHelper h, Block centre) {
        ProcessingTests.engine(h, HORN.west(2));
        TransmissionTests.gearbox(h, HORN.west(), 16, Direction.EAST);
        for (BlockPos p : BlockPos.betweenClosed(HORN.offset(1, -3, -3), HORN.offset(4, -3, 3))) {
            h.setBlock(p.immutable(), Blocks.AIR);
        }
        for (BlockPos p : BlockPos.betweenClosed(HORN.offset(5, -3, -3), HORN.offset(5, 3, 3))) {
            h.setBlock(p.immutable(), Blocks.STONE);
        }
        h.setBlock(HORN.east(5), centre);
        h.setBlock(HORN, TorsionBlocks.SONIC_BORER.get().defaultBlockState()
                .setValue(SonicBorerBlock.FACING, Direction.EAST));
        return h.getBlockEntity(HORN, SonicBorerBlockEntity.class);
    }

    /* A spawner at the heart of the plane comes away whole */
    private static void sonic(GameTestHelper h) {
        sonic(h, Blocks.SPAWNER);
        h.getBlockEntity(HORN.east(5), SpawnerBlockEntity.class).setEntityId(EntityTypes.ZOMBIE,
                h.getLevel().getRandom());
        h.succeedWhen(() -> {
            for (BlockPos p : BlockPos.betweenClosed(HORN.offset(5, -2, -3), HORN.offset(5, 3, 3))) {
                h.assertBlockPresent(Blocks.AIR, p);
            }
            h.assertItemEntityPresent(Items.COBBLESTONE);
            h.assertTrue(BedrockGearTests.spawnerDropped(h, EntityTypes.ZOMBIE), "no zombie spawner");
            h.setBlock(HORN.west(2), Blocks.AIR);
        });
    }

    private static void sonicBlocked(GameTestHelper h) {
        SonicBorerBlockEntity be = sonic(h, Blocks.BEDROCK);
        h.runAfterDelay(240, () -> {
            h.assertBlockPresent(Blocks.STONE, HORN.offset(5, 1, 1));
            h.assertTrue(be.pressure() < 1000, "pressure past bursting");
            h.setBlock(HORN.west(2), Blocks.AIR);
            h.succeed();
        });
    }

    /* A gas turbine geared down 4:1 gives 1024 kPa a tick, more than a blast a tick can spend */
    private static void sonicBurst(GameTestHelper h) {
        EngineBlockEntity engine = EngineTests.engine(h, HORN.west(2), TorsionBlocks.GAS_TURBINE.get());
        EngineTests.pour(h, engine, TorsionFluids.JET_FUEL.bucket().get());
        EngineTests.spunUp(h, engine);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.DIAMOND).get();
        h.setBlock(HORN.west(), block.defaultBlockState().setValue(GearboxBlock.FACING, Direction.EAST));
        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.DIAMOND).get());
        stack.set(TorsionComponents.RATIO, 4);
        stack.set(TorsionComponents.LUBRICANT, 1000);
        h.getBlockEntity(HORN.west(), GearboxBlockEntity.class).applyComponentsFromItemStack(stack);
        h.setBlock(HORN, TorsionBlocks.SONIC_BORER.get().defaultBlockState()
                .setValue(SonicBorerBlock.FACING, Direction.EAST));
        h.succeedWhen(() -> {
            h.assertBlockNotPresent(TorsionBlocks.SONIC_BORER.get(), HORN);
            h.setBlock(HORN.west(2), Blocks.AIR);
        });
    }
}
