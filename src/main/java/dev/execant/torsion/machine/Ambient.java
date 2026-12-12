/*
 * Ambient temperature seen by machines
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

public final class Ambient {
    private Ambient() {
    }

    /** Degrees Celsius: 30 per unit of biome temperature, 40 more where water evaporates. */
    public static int celsius(Level level, BlockPos pos) {
        int t = Math.round(30 * level.getBiome(pos).value().getBaseTemperature());
        if (scorching(level, pos)) {
            t += 40;
        }
        return t;
    }

    /** Whether water boils away here, as in the nether. */
    public static boolean scorching(Level level, BlockPos pos) {
        return level.environmentAttributes().getValue(EnvironmentAttributes.WATER_EVAPORATES, pos);
    }

    /** Fluid beside it and no air or open block on any face. */
    public static boolean drowned(Level level, BlockPos pos) {
        boolean wet = false;
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (!s.getFluidState().isEmpty()) {
                wet = true;
            } else if (s.isAir() || s.canBeReplaced()) {
                return false;
            }
        }
        return wet;
    }

    private static boolean touchesFluid(Level level, BlockPos pos, TagKey<Fluid> fluid) {
        for (Direction d : Direction.values()) {
            if (level.getFluidState(pos.relative(d)).is(fluid)) {
                return true;
            }
        }
        return false;
    }

    public static boolean touchesWater(Level level, BlockPos pos) {
        return touchesFluid(level, pos, FluidTags.WATER);
    }

    public static boolean touchesLava(Level level, BlockPos pos) {
        return touchesFluid(level, pos, FluidTags.LAVA);
    }

    public static boolean touchesFire(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            if (s.is(Blocks.FIRE) || s.is(Blocks.SOUL_FIRE)) {
                return true;
            }
        }
        return false;
    }

    /** The first face touching one of {@code blocks}, or null. */
    public static @Nullable Direction faceTouching(Level level, BlockPos pos, Block... blocks) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(pos.relative(d));
            for (Block b : blocks) {
                if (s.is(b)) {
                    return d;
                }
            }
        }
        return null;
    }
}
