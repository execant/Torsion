/*
 * A walk down the power train adding up the torque its machines need
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;

/**
 * Started by a block that stores energy (a flywheel) to learn how hard the
 * blocks it drives pull back. Each block is asked once, so loops end.
 */
public final class Load {
    private final DriveBlockEntity asker;
    private final Set<GlobalPos> seen = new HashSet<>();

    private Load(DriveBlockEntity asker) {
        this.asker = asker;
        seen.add(GlobalPos.of(asker.getLevel().dimension(), asker.getBlockPos()));
    }

    /** Torque needed by everything {@code asker} drives through its {@code face}, in N·m. */
    public static int of(DriveBlockEntity asker, Direction face) {
        Load walk = new Load(asker);
        return (int) Math.ceil(Math.max(0, walk.next(asker.getLevel(), asker.getBlockPos(), face)));
    }

    public DriveBlockEntity asker() {
        return asker;
    }

    /** Load of the block on {@code side} of {@code pos}, which may only count if it reads from {@code pos}. */
    public double next(Level level, BlockPos pos, Direction side) {
        BlockPos p = pos.relative(side);
        if (!seen.add(GlobalPos.of(level.dimension(), p))
                || !(level.getBlockEntity(p) instanceof DriveBlockEntity be)) {
            return 0;
        }
        return be.load(side.getOpposite(), this);
    }
}
