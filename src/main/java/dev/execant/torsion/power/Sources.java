/*
 * A walk up the power train finding the engines that feed a block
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
 * Started by a block that merges power to learn what feeds it: how many
 * engines, whether a merger with bedrock gears lies on the way, and whether
 * the power comes round to the asker itself.
 */
public final class Sources {
    private final DriveBlockEntity asker;
    private final Set<GlobalPos> seen = new HashSet<>();
    private final Set<BlockPos> engines = new HashSet<>();
    private boolean looping;
    private boolean bedrock;

    private Sources(DriveBlockEntity asker) {
        this.asker = asker;
    }

    /** Everything that feeds {@code asker} through any of its {@code faces}. */
    public static Sources of(DriveBlockEntity asker, Direction... faces) {
        Sources walk = new Sources(asker);
        for (Direction face : faces) {
            walk.next(asker.getLevel(), asker.getBlockPos(), face);
        }
        return walk;
    }

    /** Follows the block on {@code side} of {@code pos}, which feeds {@code pos}. */
    public void next(Level level, BlockPos pos, Direction side) {
        BlockPos p = pos.relative(side);
        if (level == asker.getLevel() && p.equals(asker.getBlockPos())) {
            looping = true;
            return;
        }
        if (seen.add(GlobalPos.of(level.dimension(), p)) && level.getBlockEntity(p) instanceof DriveBlockEntity be) {
            be.sources(side.getOpposite(), this);
        }
    }

    public void engine(BlockPos pos) {
        engines.add(pos.immutable());
    }

    public void bedrockMerger() {
        bedrock = true;
    }

    public int engines() {
        return engines.size();
    }

    public boolean looping() {
        return looping;
    }

    public boolean bedrock() {
        return bedrock;
    }
}
