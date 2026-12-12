/*
 * A solar plant: towers and mirrors touching one another, and what they
 * add up to
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.solar;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;

/**
 * @param primary    bottom block of the tower that drives a shaft, the
 *                   tallest by effective height
 * @param multiplier what the towers' effective heights add up to
 * @param mirrors    every mirror in the plant
 * @param aims       each mirror's target: the top of the tower nearest it
 */
public record SolarPlant(@Nullable BlockPos primary, int multiplier, List<BlockPos> mirrors,
        Map<BlockPos, BlockPos> aims) {
    /** Most blocks one plant takes in. */
    static final int MAX_BLOCKS = 4096;
    /** Most of a tower that counts. */
    static final int MAX_TOWER = 32;
    /* Each further tower counts this much less than the one before */
    private static final double FALLOFF = 0.72;
    /* Sums round down to one of these */
    private static final int[] STEPS = {0, 1, 2, 3, 4, 5, 6, 8, 10, 12, 16, 20, 24, 32};
    /* Moonlight by phase, from full moon on */
    private static final float[] MOON = {1, 0.8F, 0.5F, 0.2F, 0.05F, 0.2F, 0.5F, 0.8F};

    static final SolarPlant NONE = new SolarPlant(null, 0, List.of(), Map.of());

    private record Tower(BlockPos bottom, BlockPos top, int height) {
    }

    /** The plant {@code start} belongs to. */
    static SolarPlant scan(Level level, BlockPos start) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        List<BlockPos> mirrors = new ArrayList<>();
        Map<Long, BlockPos> bottoms = new HashMap<>();
        todo.add(start);
        seen.add(start);
        while (!todo.isEmpty() && seen.size() < MAX_BLOCKS) {
            BlockPos p = todo.poll();
            var block = level.getBlockState(p).getBlock();
            if (block instanceof MirrorBlock) {
                mirrors.add(p);
            } else if (block instanceof SolarTowerBlock) {
                bottoms.merge(BlockPos.asLong(p.getX(), 0, p.getZ()), p, (a, b) -> a.getY() <= b.getY() ? a : b);
            }
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                var b = level.getBlockState(n).getBlock();
                if ((b instanceof MirrorBlock || b instanceof SolarTowerBlock) && seen.add(n)) {
                    todo.add(n);
                }
            }
        }
        List<Tower> towers = new ArrayList<>();
        for (BlockPos bottom : bottoms.values()) {
            BlockPos top = bottom;
            while (level.getBlockState(top.above()).getBlock() instanceof SolarTowerBlock) {
                top = top.above();
            }
            towers.add(new Tower(bottom, top, height(level, bottom)));
        }
        towers.sort(Comparator.comparingInt(Tower::height).reversed());
        double sum = 0;
        double f = 1;
        for (Tower t : towers) {
            sum += t.height * f;
            f *= FALLOFF;
        }
        int steps = 0;
        for (int s : STEPS) {
            if (s <= sum) {
                steps = s;
            }
        }
        Map<BlockPos, BlockPos> aims = new HashMap<>();
        for (BlockPos m : mirrors) {
            towers.stream()
                    .min(Comparator.comparingDouble(t -> m.distToCenterSqr(t.top.getX(), m.getY(), t.top.getZ())))
                    .ifPresent(t -> aims.put(m, t.top));
        }
        return new SolarPlant(towers.isEmpty() ? null : towers.get(0).bottom, steps, List.copyOf(mirrors),
                Map.copyOf(aims));
    }

    /** Turns every mirror toward its tower. */
    void aim(Level level) {
        aims.forEach((m, top) -> {
            if (level.getBlockEntity(m) instanceof MirrorBlockEntity be) {
                be.aim(top);
            }
        });
    }

    /* Tower blocks from the highest level with a mirror beside it up, within the limit */
    private static int height(Level level, BlockPos bottom) {
        int h = 0;
        BlockPos p = bottom;
        for (int i = 0; i < MAX_TOWER && level.getBlockState(p).getBlock() instanceof SolarTowerBlock; i++) {
            p = p.above();
            h = (besideMirror(level, p) ? 0 : h) + 1;
        }
        return h;
    }

    private static boolean besideMirror(Level level, BlockPos p) {
        for (Direction d : Direction.values()) {
            if (level.getBlockState(p.relative(d)).getBlock() instanceof MirrorBlock) {
                return true;
            }
        }
        return false;
    }

    /** Light the plant's mirrors work by, 0 to 15: the sun's through the weather, else the moon's. */
    public static float light(Level level, BlockPos pos) {
        if (!level.dimensionType().hasSkyLight()) {
            return 0;
        }
        float sun = (1 - level.getSkyDarken() / 11F) * 0.8F + 0.2F;
        if (sun > 0.21F) {
            return (int) (15 * sun);
        }
        int phase = level.environmentAttributes().getValue(EnvironmentAttributes.MOON_PHASE, pos).index();
        return 15 * 0.2F * MOON[phase];
    }

    /** Share of the light that reaches the tower: working mirrors over all, times the light over 15. */
    float brightness(Level level) {
        if (mirrors.isEmpty()) {
            return 0;
        }
        int working = 0;
        for (BlockPos m : mirrors) {
            if (level.getBlockEntity(m) instanceof MirrorBlockEntity be && be.working()) {
                working++;
            }
        }
        return (float) working / mirrors.size() * light(level, mirrors.get(0)) / 15;
    }
}
