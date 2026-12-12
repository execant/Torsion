/*
 * A machine that pipes can join, on the sides it chooses
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public interface FluidPort {
    /** The tank pipes and other mods reach on {@code side}, or null for none there. */
    @Nullable IntTank tank(@Nullable Direction side);

    /** Every tank on {@code side}, for machines with more than one there. */
    default List<IntTank> tanks(@Nullable Direction side) {
        IntTank t = tank(side);
        return t == null ? List.of() : List.of(t);
    }

    /** What pipes and other mods trade with on {@code side}, or null for nothing. */
    default @Nullable ResourceHandler<FluidResource> handler(@Nullable Direction side) {
        List<IntTank> ts = tanks(side);
        return ts.isEmpty() ? null : ts.size() == 1 ? ts.get(0) : new TankGroup(ts);
    }

    /** Whether a pipe of {@code kind} joins this block on {@code side}. */
    default boolean joins(PipeKind kind, Direction side) {
        for (IntTank t : tanks(side)) {
            if (kind.accepts(t.fluid())) {
                return true;
            }
        }
        return false;
    }
}
