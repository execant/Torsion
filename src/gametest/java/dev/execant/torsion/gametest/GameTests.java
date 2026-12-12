/*
 * Registers every in-world test suite
 *
 * Each suite runs on torsion:bench in one shared environment, with its
 * own time limit.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import dev.execant.torsion.Torsion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

@EventBusSubscriber(modid = Torsion.MODID)
final class GameTests {
    private static final Identifier BENCH = Torsion.id("bench");
    /* Room for a borer's face of 7 by 5, and for mobs to get away */
    private static final Identifier QUARRY = Torsion.id("quarry");

    /* Isolated suites run each test in a batch of its own, for machines that reach into neighbouring tests */
    private record Suite(Map<String, Consumer<GameTestHelper>> tests, int maxTicks, boolean isolated,
            Identifier structure) {
        Suite(Map<String, Consumer<GameTestHelper>> tests, int maxTicks, boolean isolated) {
            this(tests, maxTicks, isolated, BENCH);
        }

        Suite(Map<String, Consumer<GameTestHelper>> tests, int maxTicks) {
            this(tests, maxTicks, false);
        }
    }

    private static final List<Suite> SUITES = List.of(
            new Suite(PowerTests.TESTS, PowerTests.MAX_TICKS),
            new Suite(MaterialTests.TESTS, MaterialTests.MAX_TICKS),
            new Suite(FoundryTests.TESTS, FoundryTests.MAX_TICKS),
            new Suite(BenchTests.TESTS, BenchTests.MAX_TICKS),
            new Suite(WearTests.TESTS, WearTests.MAX_TICKS),
            new Suite(TransmissionTests.TESTS, TransmissionTests.MAX_TICKS),
            new Suite(TransmissionTests.PORTAL_TESTS, TransmissionTests.PORTAL_TICKS),
            new Suite(EngineTests.TESTS, EngineTests.MAX_TICKS),
            new Suite(ConverterTests.TESTS, ConverterTests.MAX_TICKS),
            new Suite(GaugeTests.TESTS, GaugeTests.MAX_TICKS),
            new Suite(HandbookTests.TESTS, HandbookTests.MAX_TICKS),
            new Suite(EngineTests.QUARRY, EngineTests.MAX_TICKS, false, QUARRY),
            new Suite(ProcessingTests.TESTS, ProcessingTests.MAX_TICKS),
            new Suite(PipingTests.TESTS, PipingTests.MAX_TICKS),
            new Suite(LogisticsTests.TESTS, LogisticsTests.MAX_TICKS),
            new Suite(LogisticsTests.AREA_TESTS, LogisticsTests.MAX_TICKS, true),
            new Suite(FarmingTests.TESTS, FarmingTests.MAX_TICKS),
            new Suite(SolarTests.TESTS, SolarTests.MAX_TICKS),
            new Suite(ExtractorTests.TESTS, ExtractorTests.MAX_TICKS),
            new Suite(PulseJetTests.TESTS, PulseJetTests.MAX_TICKS),
            new Suite(CentrifugeTests.TESTS, CentrifugeTests.MAX_TICKS),
            new Suite(DryingTests.TESTS, DryingTests.MAX_TICKS),
            new Suite(RefrigeratorTests.TESTS, RefrigeratorTests.MAX_TICKS),
            new Suite(AggregatorTests.TESTS, AggregatorTests.MAX_TICKS),
            new Suite(FillingStationTests.TESTS, FillingStationTests.MAX_TICKS),
            new Suite(DecorativeTankTests.TESTS, DecorativeTankTests.MAX_TICKS),
            new Suite(JetpackTests.TESTS, JetpackTests.MAX_TICKS),
            new Suite(MiningTests.TESTS, MiningTests.MAX_TICKS),
            new Suite(MiningTests.ALONE, MiningTests.MAX_TICKS, true),
            new Suite(MiningTests.QUARRY, MiningTests.MAX_TICKS, false, QUARRY),
            new Suite(MiningTests.SONIC, MiningTests.MAX_TICKS, true, QUARRY),
            new Suite(WorldTests.TESTS, WorldTests.MAX_TICKS, true),
            new Suite(WorldTests.QUARRY, WorldTests.MAX_TICKS, true, QUARRY),
            new Suite(WorldTests.TERRAFORM, WorldTests.MAX_TICKS, true),
            new Suite(DefenceTests.TESTS, DefenceTests.MAX_TICKS),
            new Suite(DefenceTests.ALONE, DefenceTests.MAX_TICKS, true),
            new Suite(DefenceTests.QUARRY, DefenceTests.MAX_TICKS, false, QUARRY),
            new Suite(GearTests.TESTS, GearTests.MAX_TICKS),
            new Suite(BedrockGearTests.TESTS, BedrockGearTests.MAX_TICKS, false, QUARRY),
            new Suite(ToolTests.TESTS, ToolTests.MAX_TICKS));

    /*
     * Where the last isolated test ran. A finished test stays in the world with its machines running, and the
     * chunks next to a later test's tick: an air gun or sonic weapon left there reaches into that test.
     */
    private static @Nullable AABB finished;
    /* Room round a test for what it threw or spawned past its walls */
    private static final double STRAY = 16;

    private GameTests() {
    }

    @SubscribeEvent
    static void registerFunctions(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, r -> SUITES.forEach(
                s -> s.tests().forEach((name, fn) -> r.register(Torsion.id(name), s.isolated() ? alone(fn) : fn))));
    }

    /* Isolated tests run one at a time, so whatever ran before one has finished: take its machines out */
    private static Consumer<GameTestHelper> alone(Consumer<GameTestHelper> fn) {
        return h -> {
            if (finished != null) {
                clear(h.getLevel(), finished);
            }
            finished = h.getBounds();
            fn.accept(h);
        };
    }

    private static void clear(ServerLevel level, AABB box) {
        for (BlockPos p : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
                BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            BlockEntity be = level.getBlockEntity(p);
            if (be != null && !(be instanceof TestInstanceBlockEntity)) {
                level.removeBlock(p, false);
            }
        }
        level.getEntities((Entity) null, box.inflate(STRAY), e -> !(e instanceof Player)).forEach(Entity::discard);
    }

    @SubscribeEvent
    static void registerTests(RegisterGameTestsEvent event) {
        Holder<TestEnvironmentDefinition<?>> env = event.registerEnvironment(Torsion.id("default"));
        for (Suite s : SUITES) {
            for (String name : s.tests().keySet()) {
                Identifier id = Torsion.id(name);
                Holder<TestEnvironmentDefinition<?>> batch = s.isolated()
                        ? event.registerEnvironment(Torsion.id("alone/" + name)) : env;
                event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                        new TestData<>(batch, s.structure(), s.maxTicks(), 0, true)));
            }
        }
    }
}
