/*
 * Tells an alternating redstone signal from a steady one
 *
 * Copyright (c) 2026 execant. All rights reserved.
 *
 * A signal counts as alternating while the last three ticks saw it both on
 * and off: any clock with a period of four ticks or less keeps it so. A
 * machine given a redstone upgrade has a clock of its own, which runs while
 * no signal comes in and clicks every 6 ticks.
 */
package dev.execant.torsion.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class RedstoneCycle {
    private static final int WINDOW = 3;
    private static final int MASK = (1 << WINDOW) - 1;
    public static final int CLICK_TICKS = 6;

    private int seen;
    private int samples;
    private boolean clock;
    private boolean alternating;

    /** Samples the signal at {@code pos}, and clicks the clock if one runs; called once a tick. */
    public void update(ServerLevel level, BlockPos pos) {
        update(level.hasNeighborSignal(pos));
        if (clock && alternating && level.getGameTime() % CLICK_TICKS == 0) {
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.25F, 0.66F);
        }
    }

    public void update(boolean on) {
        seen = (seen << 1 | (on ? 1 : 0)) & MASK;
        samples = Math.min(WINDOW, samples + 1);
        alternating = clock && !on || samples == WINDOW && seen != 0 && seen != MASK;
    }

    public boolean alternating() {
        return alternating;
    }

    public boolean clock() {
        return clock;
    }

    public void clock(boolean fitted) {
        clock = fitted;
    }
}
