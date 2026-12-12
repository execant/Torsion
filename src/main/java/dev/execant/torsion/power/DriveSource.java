/*
 * Blocks that offer rotational power to their neighbours
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

public interface DriveSource {
    /** What this block offers to the neighbour touching its {@code face}. */
    Drive driveAt(Direction face);

    /** What the neighbour on {@code side} of {@code pos} offers toward it; marks the side read for IO goggles. */
    static Drive read(Level level, BlockPos pos, Direction side) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof DriveBlockEntity reader) {
            reader.read(side);
        }
        if (level.getBlockEntity(pos.relative(side)) instanceof DriveSource src) {
            return src.driveAt(side.getOpposite());
        }
        return Drive.NONE;
    }
}
