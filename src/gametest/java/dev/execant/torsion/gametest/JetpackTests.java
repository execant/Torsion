/*
 * Jetpack tests: fuel burnt in flight, lift on what the wearer rides,
 * going off on fire, refuelling, and the bench's fittings and plates
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import static dev.execant.torsion.bench.BenchBlockEntity.TRAY;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.authlib.GameProfile;
import dev.execant.torsion.bench.BenchBlockEntity;
import dev.execant.torsion.gear.Jetpack;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.piping.FillingStationBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Unit;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.Minecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

final class JetpackTests {
    static final int MAX_TICKS = 100;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "jetpack_burns_fuel_by_the_keys_held", JetpackTests::burns,
            "bedrock_jetpack_burns_twice_as_fast", JetpackTests::bedrockBurns,
            "jetpack_lifts_what_its_wearer_rides", JetpackTests::lifts,
            "jetpack_goes_off_on_fire_without_fins", JetpackTests::goesOff,
            "fuel_tank_refuels_a_worn_jetpack", JetpackTests::refuels,
            "filling_station_fills_jetpacks", JetpackTests::station,
            "bench_fits_jetpacks", JetpackTests::fittings,
            "bench_plates_and_unplates_jetpacks", JetpackTests::plates,
            "jetpack_wings_fold_when_sneaking", JetpackTests::wings);

    private static final Input RISE_AHEAD = new Input(true, false, false, false, true, false, false);
    private static final Input RISE = new Input(false, false, false, false, true, false, false);

    private JetpackTests() {
    }

    private static ItemStack pack(Item item, Fluid fluid, int amount) {
        ItemStack stack = new ItemStack(item);
        FuelHolder.set(stack, fluid, amount);
        return stack;
    }

    private static Fluid ethanol() {
        return TorsionFluids.ETHANOL.source().get();
    }

    private static FakePlayer wearing(GameTestHelper h, ItemStack pack, Input keys) {
        FakePlayer p = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "torsion_flier"));
        Vec3 v = h.absoluteVec(new Vec3(2.5, 3, 2.5));
        p.snapTo(v.x, v.y, v.z, 0, 0);
        p.setItemSlot(EquipmentSlot.CHEST, pack);
        p.setLastClientInput(keys);
        return p;
    }

    /* Twenty ticks of flight in a row hold ten of the ticks fuel is taken on */
    private static void burnFor(GameTestHelper h, FakePlayer p, int expected) {
        int[] ticks = {0};
        h.onEachTick(() -> {
            if (ticks[0]++ < 20) {
                Jetpack.serve(p, p.getItemBySlot(EquipmentSlot.CHEST));
            }
        });
        h.succeedWhen(() -> {
            h.assertValueEqual(ticks[0] > 20, true, "twenty ticks flown");
            h.assertValueEqual(FuelHolder.amount(p.getItemBySlot(EquipmentSlot.CHEST)), expected, "fuel left");
            h.assertValueEqual(p.fallDistance, -2.0, "fall distance");
        });
    }

    /* Rising takes a unit every other tick, and holding forward another */
    private static void burns(GameTestHelper h) {
        burnFor(h, wearing(h, pack(TorsionItems.JETPACK.get(), ethanol(), 1000), RISE_AHEAD), 980);
    }

    private static void bedrockBurns(GameTestHelper h) {
        ItemStack pack = pack(TorsionItems.BEDROCK_JETPACK.get(), ethanol(), 1000);
        burnFor(h, wearing(h, pack, RISE), 980);
    }

    /* A minecart is the server's to move: rising from rest it gains 0.2 a tick, half again for the rider */
    @SuppressWarnings("removal")
    private static void lifts(GameTestHelper h) {
        Player p = h.makeMockServerPlayerInLevel();
        p.setItemSlot(EquipmentSlot.CHEST, pack(TorsionItems.JETPACK.get(), ethanol(), 1000));
        Minecart cart = EntityTypes.MINECART.create(h.getLevel(), EntitySpawnReason.COMMAND);
        cart.snapTo(h.absoluteVec(new Vec3(2.5, 2, 2.5)));
        h.getLevel().addFreshEntity(cart);
        h.assertTrue(p.startRiding(cart, true, false), "player did not board the minecart");
        Jetpack.fly(p, p.getItemBySlot(EquipmentSlot.CHEST), RISE);
        h.assertTrue(Math.abs(cart.getDeltaMovement().y - 0.3) < 1e-9,
                "minecart rising at " + cart.getDeltaMovement().y);
        p.stopRiding();
        cart.discard();
        h.succeed();
    }

    private static void goesOff(GameTestHelper h) {
        h.assertTrue(h.getLevel().getDifficulty().getId() >= Difficulty.NORMAL.getId(),
                "difficulty is " + h.getLevel().getDifficulty());
        FakePlayer p = wearing(h, pack(TorsionItems.STEEL_JETPACK.get(), ethanol(), 1000), RISE);
        p.setRemainingFireTicks(100);
        ItemStack cooled = pack(TorsionItems.STEEL_JETPACK.get(), ethanol(), 1000);
        cooled.set(TorsionComponents.PACK_FINS, Unit.INSTANCE);
        FakePlayer q = wearing(h, cooled, RISE);
        q.setRemainingFireTicks(100);
        Jetpack.serve(q, q.getItemBySlot(EquipmentSlot.CHEST));
        h.assertTrue(q.getItemBySlot(EquipmentSlot.CHEST).is(TorsionItems.STEEL_JETPACK.get()),
                "cooled pack went off");
        Jetpack.serve(p, p.getItemBySlot(EquipmentSlot.CHEST));
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).is(TorsionItems.STEEL_CHESTPLATE.get()),
                "left wearing " + p.getItemBySlot(EquipmentSlot.CHEST));
        h.succeed();
    }

    /* A can tops up a worn pack until the pack is full, and never mixes fuels */
    private static void refuels(GameTestHelper h) {
        FakePlayer p = wearing(h, pack(TorsionItems.JETPACK.get(), ethanol(), 20000), RISE);
        ItemStack can = pack(TorsionItems.FUEL_TANK.get(), ethanol(), 16000);
        p.setItemInHand(InteractionHand.MAIN_HAND, can);
        can.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertValueEqual(FuelHolder.amount(p.getItemBySlot(EquipmentSlot.CHEST)), Jetpack.CAPACITY,
                "ethanol in the pack");
        h.assertValueEqual(FuelHolder.amount(can), 6000, "ethanol left in the can");
        ItemStack jet = pack(TorsionItems.FUEL_TANK.get(), TorsionFluids.JET_FUEL.source().get(), 1000);
        p.setItemSlot(EquipmentSlot.CHEST, pack(TorsionItems.JETPACK.get(), ethanol(), 100));
        p.setItemInHand(InteractionHand.MAIN_HAND, jet);
        jet.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertValueEqual(FuelHolder.amount(jet), 1000, "jet fuel poured onto ethanol");
        h.succeed();
    }

    private static void station(GameTestHelper h) {
        FillingStationBlockEntity be = FillingStationTests.station(h);
        try (Transaction tx = Transaction.openRoot()) {
            be.tank(Direction.UP).insert(FluidResource.of(TorsionFluids.JET_FUEL.source().get()), 100, tx);
            tx.commit();
        }
        be.setItem(FillingStationBlockEntity.INPUT, new ItemStack(TorsionItems.BEDROCK_JETPACK.get()));
        h.succeedWhen(() -> {
            ItemStack held = be.getItem(FillingStationBlockEntity.FILLING);
            h.assertTrue(held.is(TorsionItems.BEDROCK_JETPACK.get()), "jetpack not taken into the bay");
            h.assertValueEqual(FuelHolder.amount(held), 100, "jet fuel in the jetpack");
            h.assertValueEqual(be.signal(), 15, "signal with nothing left to pour");
        });
    }

    private static BenchBlockEntity bench(GameTestHelper h, ItemStack centre) {
        h.setBlock(new BlockPos(1, 2, 1), TorsionBlocks.ENGINEERING_BENCH.get());
        BenchBlockEntity b = h.getBlockEntity(new BlockPos(1, 2, 1), BenchBlockEntity.class);
        b.setItem(4, centre);
        return b;
    }

    private static void fittings(GameTestHelper h) {
        BenchBlockEntity b = bench(h, pack(TorsionItems.JETPACK.get(), ethanol(), 500));
        b.setItem(3, new ItemStack(TorsionItems.COOLING_FIN.get()));
        b.setItem(5, new ItemStack(TorsionItems.COOLING_FIN.get(), 2));
        ItemStack cooled = b.craft(h.getLevel());
        h.assertTrue(cooled.has(TorsionComponents.PACK_FINS), "no fins on " + cooled);
        h.assertValueEqual(FuelHolder.amount(cooled), 500, "fuel kept");
        h.assertTrue(b.getItem(3).isEmpty() && b.getItem(5).getCount() == 1, "fins not used up");
        h.assertTrue(b.getItem(4).isEmpty(), "pack left in the grid");

        b.setItem(5, ItemStack.EMPTY);
        b.setItem(4, cooled);
        b.setItem(7, new ItemStack(TorsionItems.GAS_TURBINE.get()));
        ItemStack boosted = b.craft(h.getLevel());
        h.assertTrue(boosted.has(TorsionComponents.PACK_TURBINE) && boosted.has(TorsionComponents.PACK_FINS),
                "turbine not fitted to " + boosted);

        b.setItem(4, pack(TorsionItems.BEDROCK_JETPACK.get(), ethanol(), 1));
        for (int i = 0; i < 3; i++) {
            b.setItem(i, new ItemStack(TorsionItems.STEEL_INGOT.get()));
        }
        h.assertTrue(b.result(h.getLevel()).isEmpty(), "bedrock pack winged with steel");
        for (int i = 0; i < 3; i++) {
            b.setItem(i, new ItemStack(TorsionItems.named("bedrock_alloy_ingot")));
        }
        h.assertTrue(Jetpack.winged(b.craft(h.getLevel())), "bedrock pack not winged");
        h.succeed();
    }

    private static void plates(GameTestHelper h) {
        BenchBlockEntity b = bench(h, ItemStack.EMPTY);
        ItemStack bare = pack(TorsionItems.JETPACK.get(), ethanol(), 700);
        bare.set(TorsionComponents.PACK_WINGS, false);
        ItemStack plate = new ItemStack(TorsionItems.STEEL_CHESTPLATE.get());
        plate.setDamageValue(40);
        b.setItem(2, bare);
        b.setItem(6, plate);
        ItemStack made = b.craft(h.getLevel());
        h.assertTrue(made.is(TorsionItems.STEEL_JETPACK.get()), "made " + made);
        h.assertValueEqual(FuelHolder.amount(made), 700, "fuel kept");
        h.assertValueEqual(made.getDamageValue(), 40, "plate's wear kept");
        h.assertTrue(made.has(TorsionComponents.PACK_WINGS), "wings lost");

        b.setItem(4, made);
        h.assertTrue(b.takeApart(h.getLevel()), "pack not unplated");
        h.assertTrue(b.getItem(TRAY).is(TorsionItems.STEEL_CHESTPLATE.get())
                && b.getItem(TRAY).getDamageValue() == 40, "plate back as " + b.getItem(TRAY));
        ItemStack back = b.getItem(TRAY + 1);
        h.assertTrue(back.is(TorsionItems.JETPACK.get()) && FuelHolder.amount(back) == 700
                && back.has(TorsionComponents.PACK_WINGS) && !back.isDamaged(), "pack back as " + back);
        h.assertTrue(b.getItem(4).isEmpty(), "plated pack left in the grid");
        h.succeed();
    }

    private static void wings(GameTestHelper h) {
        FakePlayer p = wearing(h, ItemStack.EMPTY, RISE);
        ItemStack pack = new ItemStack(TorsionItems.JETPACK.get());
        pack.set(TorsionComponents.PACK_WINGS, true);
        p.setItemInHand(InteractionHand.MAIN_HAND, pack);
        p.setShiftKeyDown(true);
        pack.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertFalse(Jetpack.winged(pack), "wings still spread");
        h.assertTrue(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "pack put on instead");
        p.setShiftKeyDown(false);
        pack.use(h.getLevel(), p, InteractionHand.MAIN_HAND);
        h.assertFalse(p.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "pack not put on");
        h.succeed();
    }
}
