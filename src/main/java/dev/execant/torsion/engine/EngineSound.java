/*
 * The sound an engine replays while it runs
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionSounds;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;

/**
 * Each sound starts again as the last one ends: {@code ticks} is its length at {@code pitch}, and a lower
 * pitch plays it out for longer.
 */
public record EngineSound(Supplier<SoundEvent> event, int ticks, float volume, float pitch) {
    /* Wool about an engine leaves this much of its sound */
    static final float MUFFLED = 0.3125F;

    public static EngineSound of(EngineType type) {
        return switch (type) {
            case DC, AC -> new EngineSound(TorsionSounds.ELECTRIC_ENGINE, 116, 0.125F, 1);
            case GASOLINE, PERFORMANCE -> new EngineSound(TorsionSounds.COMBUSTION_ENGINE, 128, 0.33F, 0.9F);
            case STEAM -> new EngineSound(TorsionSounds.STEAM_ENGINE, 66, 0.7F, 1);
            case HYDROKINETIC -> new EngineSound(TorsionSounds.HYDROKINETIC_ENGINE, 58, 1, 0.9F);
            case WIND -> new EngineSound(TorsionSounds.WIND_ENGINE, 205, 1.1F, 1);
            case MICROTURBINE -> new EngineSound(TorsionSounds.MICROTURBINE, 20, 0.125F, 2);
            case GAS_TURBINE -> new EngineSound(TorsionSounds.GAS_TURBINE, 50, 1, 1);
        };
    }

    /** Ticks between starts when played at {@code shift} times its pitch. */
    public int length(float shift) {
        return (int) (ticks / shift);
    }

    /** Wool above and below, the control unit counting as wool below, or above and on both sides off the shaft. */
    public static boolean muffled(Level level, BlockPos pos, Direction facing) {
        if (!wool(level, pos.above())) {
            return false;
        }
        if (wool(level, pos.below()) || level.getBlockEntity(pos.below()) instanceof EngineControlUnitBlockEntity) {
            return true;
        }
        Direction side = facing.getClockWise();
        return wool(level, pos.relative(side)) && wool(level, pos.relative(side.getOpposite()));
    }

    private static boolean wool(Level level, BlockPos pos) {
        return level.getBlockState(pos).is(BlockTags.WOOL);
    }
}
