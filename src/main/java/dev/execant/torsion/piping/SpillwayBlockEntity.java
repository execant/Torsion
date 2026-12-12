/*
 * Spillway: takes water from a waterfall or drains the pool at its open
 * end, a block at a time, for pipes below it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SpillwayBlockEntity extends BlockEntity implements FluidPort {
    public static final int CAPACITY = 8000;
    /** What a waterfall into its open end gives each tick. */
    static final int FALL = 50;
    static final int ACROSS = 64;
    static final int ABOVE = 24;
    /* How far a pool is followed from the open end, and the most blocks one survey gathers */
    static final int DEPTH = 240;
    static final int SURVEY = 4096;

    private int amount;
    /* The pool being drained, highest and nearest first, and what it has drained so far */
    private final List<BlockPos> pool = new ArrayList<>();
    private final List<BlockPos> drained = new ArrayList<>();

    private final IntTank tank = IntTank.output(() -> Fluids.WATER, () -> CAPACITY, () -> amount, n -> amount = n,
            this::setChanged);

    public SpillwayBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SPILLWAY.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    public Direction facing() {
        return getBlockState().getValue(SpillwayBlock.FACING);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpillwayBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private static boolean water(FluidState f) {
        return f.is(FluidTags.WATER);
    }

    private void tick(ServerLevel level) {
        BlockPos end = worldPosition.relative(facing());
        if (!pool.isEmpty()) {
            drain(level);
        } else if (water(level.getFluidState(end))) {
            FluidState above = level.getFluidState(end.above());
            if (water(above) && !above.isSource()) {
                gain(FALL);
            } else {
                survey(level, end);
            }
        }
        /* Water running onto the chute itself is swallowed */
        if (water(level.getFluidState(worldPosition.above()))) {
            level.setBlockAndUpdate(worldPosition.above(), Blocks.AIR.defaultBlockState());
        }
    }

    private void gain(int n) {
        amount = Math.min(CAPACITY, amount + n);
        setChanged();
    }

    /* A block of the pool when there is room for it; what is drained is kept empty until the pool is done */
    private void drain(ServerLevel level) {
        if (amount + 1000 <= CAPACITY) {
            BlockPos p = pool.removeFirst();
            if (level.getFluidState(p).isSourceOfType(Fluids.WATER)) {
                drained.add(p);
                gain(1000);
            }
        }
        for (BlockPos p : drained) {
            if (!level.getBlockState(p).isAir()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        if (pool.isEmpty()) {
            drained.clear();
        }
    }

    /* Water sources joined to the open end, from its level to ABOVE higher and ACROSS to either side */
    private void survey(ServerLevel level, BlockPos end) {
        Map<BlockPos, Integer> depth = new HashMap<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        depth.put(end, 0);
        next.add(end);
        while (!next.isEmpty() && pool.size() < SURVEY) {
            BlockPos p = next.removeFirst();
            if (level.getFluidState(p).isSourceOfType(Fluids.WATER)) {
                pool.add(p);
            }
            int d = depth.get(p);
            for (Direction dir : Direction.values()) {
                BlockPos n = p.relative(dir);
                if (d < DEPTH && inside(n) && !depth.containsKey(n)
                        && level.getFluidState(n).isSourceOfType(Fluids.WATER)) {
                    depth.put(n, d + 1);
                    next.add(n);
                }
            }
        }
        pool.sort(Comparator.<BlockPos>comparingInt(p -> -p.getY())
                .thenComparingDouble(p -> p.distSqr(worldPosition)));
    }

    private boolean inside(BlockPos p) {
        return Math.abs(p.getX() - worldPosition.getX()) <= ACROSS && Math.abs(p.getZ() - worldPosition.getZ())
                <= ACROSS && p.getY() >= worldPosition.getY() && p.getY() <= worldPosition.getY() + ABOVE;
    }

    /* Pipes draw from it underneath */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == Direction.DOWN ? tank : null;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("amount", amount);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        amount = Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
