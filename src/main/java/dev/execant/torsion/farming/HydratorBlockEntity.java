/*
 * Hydrator: a tub of piped water that keeps the farmland round it wet
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class HydratorBlockEntity extends BlockEntity implements FluidPort {
    public static final int CAPACITY = 1000;
    /* Water it takes to soak one block of farmland */
    public static final int PER_BLOCK = 25;
    public static final int RANGE = 6;

    /*
     * Odds of each spot in its 13 by 13 square being the one it tries: falling off from 9 beside it to 1 at the
     * corners, and none on itself
     */
    private static final int[] WEIGHTS = new int[(2 * RANGE + 1) * (2 * RANGE + 1)];
    private static final int TOTAL;

    static {
        int sum = 0;
        for (int i = 0; i < WEIGHTS.length; i++) {
            int dx = i % (2 * RANGE + 1) - RANGE;
            int dz = i / (2 * RANGE + 1) - RANGE;
            double d = Math.sqrt(dx * dx + dz * dz);
            WEIGHTS[i] = d == 0 ? 0 : Math.max(1, (int) Math.round(10 - 1.4 * d));
            sum += WEIGHTS[i];
        }
        TOTAL = sum;
    }

    private int water;
    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);

    public HydratorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.HYDRATOR.get(), pos, state);
    }

    public int water() {
        return water;
    }

    @Override
    public IntTank tank(@Nullable Direction side) {
        return tank;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HydratorBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    /* Every other tick or so, one spot on its own level: dry farmland there is soaked */
    private void tick(ServerLevel level) {
        RandomSource r = level.getRandom();
        if (water < PER_BLOCK || r.nextBoolean()) {
            return;
        }
        BlockPos p = spot(r);
        BlockState s = level.getBlockState(p);
        if (s.getBlock() instanceof FarmlandBlock && s.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
            level.setBlock(p, s.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE), Block.UPDATE_CLIENTS);
            water -= PER_BLOCK;
            setChanged();
        }
    }

    private BlockPos spot(RandomSource r) {
        int n = r.nextInt(TOTAL);
        int i = 0;
        while (n >= WEIGHTS[i]) {
            n -= WEIGHTS[i++];
        }
        return worldPosition.offset(i % (2 * RANGE + 1) - RANGE, 0, i / (2 * RANGE + 1) - RANGE);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("water", water);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
    }
}
