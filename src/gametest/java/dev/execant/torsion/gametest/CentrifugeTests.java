/*
 * In-world tests of the centrifuge, slow at the speeds a test can reach
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.engine.EngineBlock;
import dev.execant.torsion.engine.EngineBlockEntity;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.CentrifugeBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.transmission.GearboxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;

final class CentrifugeTests {
    static final int MAX_TICKS = 1200;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "centrifuge_filters_sludge", CentrifugeTests::sludge,
            "centrifuge_wrings_lubricant_from_husks", CentrifugeTests::husks,
            "centrifuge_wrings_more_with_luck_of_the_sea", CentrifugeTests::lucky);

    private CentrifugeTests() {
    }

    private static BlockPos at(int x, int z) {
        return new BlockPos(x, 1, z);
    }

    /* A performance engine geared up four times to 4096 rad/s and turned up into a centrifuge: 480 ticks a turn */
    private static CentrifugeBlockEntity centrifuge(GameTestHelper h, ItemStack input) {
        h.setBlock(at(1, 2), TorsionBlocks.PERFORMANCE_ENGINE.get().defaultBlockState()
                .setValue(EngineBlock.FACING, Direction.EAST));
        EngineBlockEntity engine = h.getBlockEntity(at(1, 2), EngineBlockEntity.class);
        for (int i = 0; i < 4; i++) {
            for (ItemStack fuel : new ItemStack[] {new ItemStack(TorsionFluids.ETHANOL.bucket().get()),
                    new ItemStack(Items.WATER_BUCKET)}) {
                engine.use(fuel, h.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
            }
        }
        engine.items().setItem(1, new ItemStack(Items.BLAZE_POWDER, 16));
        TransmissionTests.gearbox(h, at(2, 2), 4, Direction.EAST);
        GearboxBlock block = TorsionBlocks.GEARBOXES.get(ShaftMaterial.STEEL).get();
        BlockPos box = h.absolutePos(at(2, 2));
        block.switchMode(h.getLevel(), box, h.getLevel().getBlockState(box));
        TransmissionTests.bevel(h, at(3, 2), Direction.WEST, Direction.UP);
        h.setBlock(at(3, 2).above(), TorsionBlocks.CENTRIFUGE.get());
        CentrifugeBlockEntity be = h.getBlockEntity(at(3, 2).above(), CentrifugeBlockEntity.class);
        be.setItem(CentrifugeBlockEntity.INPUT, input);
        return be;
    }

    private static int count(CentrifugeBlockEntity be, Item item) {
        int n = 0;
        for (int i = CentrifugeBlockEntity.OUTPUTS; i < CentrifugeBlockEntity.SLOTS; i++) {
            if (be.getItem(i).is(item)) {
                n += be.getItem(i).getCount();
            }
        }
        return n;
    }

    /* Two sludge a turn, each nearly always giving filtered sludge */
    private static void sludge(GameTestHelper h) {
        CentrifugeBlockEntity be = centrifuge(h, new ItemStack(TorsionItems.SLUDGE.get(), 6));
        h.succeedWhen(() -> {
            h.assertTrue(count(be, TorsionItems.FILTERED_SLUDGE.get()) >= 1, "filtered sludge");
            h.assertTrue(be.getItem(CentrifugeBlockEntity.INPUT).getCount() <= 4, "sludge used two at a time");
        });
    }

    /* Luck of the Sea III: 117 mB a husk rather than 90 */
    private static void lucky(GameTestHelper h) {
        CentrifugeBlockEntity be = centrifuge(h, new ItemStack(TorsionItems.CANOLA_HUSKS.get(), 2));
        DefenceTests.enchant(h, at(3, 2).above(), Enchantments.LUCK_OF_THE_SEA, 3);
        h.succeedWhen(() -> {
            h.assertTrue(be.amount() > 0, "no lubricant");
            h.assertValueEqual(be.amount() % 117, 0, "lubricant " + be.amount() + " mod 117");
        });
    }

    private static void husks(GameTestHelper h) {
        CentrifugeBlockEntity be = centrifuge(h, new ItemStack(TorsionItems.CANOLA_HUSKS.get(), 2));
        h.succeedWhen(() -> h.assertTrue(be.amount() >= 90, "lubricant " + be.amount()));
    }
}
