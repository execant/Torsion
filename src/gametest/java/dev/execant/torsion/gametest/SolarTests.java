/*
 * In-world tests of the solar plant
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gametest;

import java.util.Map;
import java.util.function.Consumer;

import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.solar.MirrorBlockEntity;
import dev.execant.torsion.solar.SolarPlant;
import dev.execant.torsion.solar.SolarTowerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.Fluids;

final class SolarTests {
    static final int MAX_TICKS = 200;
    static final Map<String, Consumer<GameTestHelper>> TESTS = Map.of(
            "solar_plant_adds_up_towers_and_mirrors", SolarTests::plant,
            "solar_tower_drives_in_daylight", SolarTests::drives,
            "solar_mirrors_aim_at_the_nearest_tower_top", SolarTests::aims,
            "solar_mirror_faces_between_light_and_tower", SolarTests::facing);

    private SolarTests() {
    }

    /* A tower three high at (2, 2) with the eight mirrors around its foot */
    private static SolarTowerBlockEntity tower(GameTestHelper h) {
        for (int y = 1; y <= 3; y++) {
            h.setBlock(new BlockPos(2, y, 2), TorsionBlocks.SOLAR_TOWER.get());
        }
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                if (x != 2 || z != 2) {
                    h.setBlock(new BlockPos(x, 1, z), TorsionBlocks.SOLAR_MIRROR.get());
                }
            }
        }
        return h.getBlockEntity(new BlockPos(2, 1, 2), SolarTowerBlockEntity.class);
    }

    private static void plant(GameTestHelper h) {
        SolarTowerBlockEntity be = tower(h);
        h.runAfterDelay(2, () -> {
            SolarPlant plant = be.plant();
            h.assertValueEqual(plant.primary(), h.absolutePos(new BlockPos(2, 1, 2)), "primary tower");
            h.assertValueEqual(plant.mirrors().size(), 8, "mirrors");
            h.assertValueEqual(plant.multiplier(), 3, "tower multiplier");
            h.succeed();
        });
    }

    /*
     * Water from pipes on top of the tower, which feed its foot; in daylight it
     * turns at 512 rad/s, boiling 300 mB a tick
     */
    private static void drives(GameTestHelper h) {
        SolarTowerBlockEntity be = tower(h);
        h.setBlock(new BlockPos(2, 4, 2), TorsionBlocks.PIPE.get());
        h.setBlock(new BlockPos(2, 5, 2), TorsionBlocks.PIPE.get());
        h.getBlockEntity(new BlockPos(2, 5, 2), FluidPipeBlockEntity.class).fill(Fluids.WATER, 40_000);
        h.runAfterDelay(40, () -> {
            if (SolarPlant.light(h.getLevel(), h.absolutePos(new BlockPos(2, 2, 2))) >= 15) {
                h.assertValueEqual(be.output().omega(), SolarTowerBlockEntity.SPEED, "speed");
                h.assertValueEqual(be.output().torque(), SolarTowerBlockEntity.torque(1, 3, 8), "torque");
            }
            h.succeed();
        });
    }

    /* A second, shorter tower east of the first: the mirror between them that is nearer it aims at it */
    private static void aims(GameTestHelper h) {
        tower(h);
        h.setBlock(new BlockPos(4, 1, 2), TorsionBlocks.SOLAR_MIRROR.get());
        h.setBlock(new BlockPos(5, 1, 2), TorsionBlocks.SOLAR_TOWER.get());
        h.setBlock(new BlockPos(5, 2, 2), TorsionBlocks.SOLAR_TOWER.get());
        h.runAfterDelay(2, () -> {
            h.assertValueEqual(target(h, 3), h.absolutePos(new BlockPos(2, 3, 2)), "mirror by the tall tower");
            h.assertValueEqual(target(h, 4), h.absolutePos(new BlockPos(5, 2, 2)), "mirror by the short tower");
            h.succeed();
        });
    }

    private static @Nullable BlockPos target(GameTestHelper h, int x) {
        return h.getBlockEntity(new BlockPos(x, 1, 2), MirrorBlockEntity.class).target();
    }

    /* Sun overhead and the tower due east at the mirror's height: the pane faces up and east alike */
    private static void facing(GameTestHelper h) {
        Vector3f n = MirrorBlockEntity.facing(new Vector3f(0, 1, 0), BlockPos.ZERO, new BlockPos(10, 0, 0));
        float half = Mth.SQRT_OF_TWO / 2;
        h.assertTrue(n.distance(half, half, 0) < 1e-5F, "pane normal " + n);
        h.succeed();
    }
}
