/*
 * A tank of one fluid that its owner keeps as a plain amount, opened to
 * pipes and to other mods' fluid handlers
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class IntTank extends SnapshotJournal<Integer> implements ResourceHandler<FluidResource> {
    private final Supplier<? extends Fluid> fluid;
    private final IntSupplier capacity;
    private final IntSupplier amount;
    private final IntConsumer set;
    private final Runnable changed;
    private final boolean in;
    private final boolean out;
    private final Predicate<Fluid> accepts;
    private final Consumer<Fluid> hold;

    private IntTank(Supplier<? extends Fluid> fluid, IntSupplier capacity, IntSupplier amount, IntConsumer set,
            Runnable changed, boolean in, boolean out, @Nullable Predicate<Fluid> accepts, Consumer<Fluid> hold) {
        this.fluid = fluid;
        this.capacity = capacity;
        this.amount = amount;
        this.set = set;
        this.changed = changed;
        this.in = in;
        this.out = out;
        this.accepts = accepts != null ? accepts : f -> f.isSame(fluid.get());
        this.hold = hold;
    }

    private IntTank(Supplier<? extends Fluid> fluid, IntSupplier capacity, IntSupplier amount, IntConsumer set,
            Runnable changed, boolean output) {
        this(fluid, capacity, amount, set, changed, !output, output, null, f -> { });
    }

    /** An input-only tank kept by {@code amount} and {@code set}; {@code changed} runs once a transfer commits. */
    public IntTank(Supplier<? extends Fluid> fluid, IntSupplier capacity, IntSupplier amount, IntConsumer set,
            Runnable changed) {
        this(fluid, capacity, amount, set, changed, false);
    }

    /**
     * An input tank that takes any fluid {@code accepts} allows while it is
     * empty, handing it to {@code hold}, and only that fluid after.
     */
    public static IntTank anyOf(Predicate<Fluid> accepts, Supplier<? extends Fluid> held, Consumer<Fluid> hold,
            IntSupplier capacity, IntSupplier amount, IntConsumer set, Runnable changed) {
        return new IntTank(held, capacity, amount, set, changed, true, false, accepts, hold);
    }

    /** A tank that takes any fluid while it is empty, only that fluid after, and gives it back. */
    public static IntTank store(Supplier<? extends Fluid> held, Consumer<Fluid> hold, IntSupplier capacity,
            IntSupplier amount, IntConsumer set, Runnable changed) {
        return new IntTank(held, capacity, amount, set, changed, true, true, f -> true, hold);
    }

    /** A tank that only gives out what its owner puts in it. */
    public static IntTank output(Supplier<? extends Fluid> fluid, IntSupplier capacity, IntSupplier amount,
            IntConsumer set, Runnable changed) {
        return new IntTank(fluid, capacity, amount, set, changed, true);
    }

    public Fluid fluid() {
        return fluid.get();
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public FluidResource getResource(int index) {
        return amount.getAsInt() > 0 ? FluidResource.of(fluid.get()) : FluidResource.EMPTY;
    }

    @Override
    public long getAmountAsLong(int index) {
        return amount.getAsInt();
    }

    @Override
    public long getCapacityAsLong(int index, FluidResource resource) {
        return resource.isEmpty() || isValid(index, resource) ? capacity.getAsInt() : 0;
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return amount.getAsInt() == 0 ? accepts.test(resource.getFluid()) : resource.getFluid().isSame(fluid.get());
    }

    @Override
    public int insert(int index, FluidResource resource, int max, TransactionContext transaction) {
        if (!in || !isValid(index, resource)) {
            return 0;
        }
        int added = Math.min(max, capacity.getAsInt() - amount.getAsInt());
        if (added <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        if (amount.getAsInt() == 0) {
            hold.accept(resource.getFluid());
        }
        set.accept(amount.getAsInt() + added);
        return added;
    }

    @Override
    public int extract(int index, FluidResource resource, int max, TransactionContext transaction) {
        if (!out || !isValid(index, resource)) {
            return 0;
        }
        int taken = Math.min(max, amount.getAsInt());
        if (taken <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        set.accept(amount.getAsInt() - taken);
        return taken;
    }

    @Override
    protected Integer createSnapshot() {
        return amount.getAsInt();
    }

    @Override
    protected void revertToSnapshot(Integer snapshot) {
        set.accept(snapshot);
    }

    @Override
    protected void onRootCommit(Integer original) {
        changed.run();
    }
}
