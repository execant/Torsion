/*
 * Several of a machine's tanks behind one face, as one fluid handler
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.List;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Index i is tank i's only slot. */
record TankGroup(List<IntTank> tanks) implements ResourceHandler<FluidResource> {
    @Override
    public int size() {
        return tanks.size();
    }

    @Override
    public FluidResource getResource(int index) {
        return tanks.get(index).getResource(0);
    }

    @Override
    public long getAmountAsLong(int index) {
        return tanks.get(index).getAmountAsLong(0);
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return tanks.get(index).getCapacityAsLong(0, resource);
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return tanks.get(index).isValid(0, resource);
    }

    @Override
    public int insert(int index, FluidResource resource, int max, TransactionContext transaction) {
        return tanks.get(index).insert(0, resource, max, transaction);
    }

    @Override
    public int extract(int index, FluidResource resource, int max, TransactionContext transaction) {
        return tanks.get(index).extract(0, resource, max, transaction);
    }
}
