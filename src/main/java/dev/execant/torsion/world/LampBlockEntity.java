/*
 * Lamp: lights the air along the six axes out to 12 blocks, and along
 * the diagonals at every second block out to 9, for as long as its coil
 * lasts and no redstone signal holds it off
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.ArrayList;
import java.util.List;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class LampBlockEntity extends SpringBlockEntity implements Ranged {
    static final int RANGE = 12;
    static final int DISCHARGE = 120;
    /* Lights put out by a block placed and broken again come back this often */
    static final int REFRESH = 20;

    private static final BlockState LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);

    private boolean lit;
    private int refresh;

    public LampBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.LAMP.get(), pos, state);
    }

    public boolean lit() {
        return lit;
    }

    @Override
    protected int discharge() {
        return DISCHARGE;
    }

    /* Out along the six axes, and every second block along the twelve diagonals out to 0.8 of the range */
    static List<BlockPos> reach(BlockPos pos) {
        List<BlockPos> out = new ArrayList<>();
        for (int i = 1; i <= RANGE; i++) {
            for (Direction d : Direction.values()) {
                out.add(pos.relative(d, i));
            }
        }
        for (int r = 2; r <= RANGE * 4 / 5; r += 2) {
            for (int dx = -r; dx <= r; dx += 2 * r) {
                for (int dz = -r; dz <= r; dz += 2 * r) {
                    for (int dy = -r; dy <= r; dy += r) {
                        out.add(pos.offset(dx, dy, dz));
                    }
                }
            }
        }
        return out;
    }

    @Override
    protected void tick(ServerLevel level) {
        boolean on = !level.hasNeighborSignal(worldPosition) && unwind();
        if (on != lit) {
            lit = on;
            refresh = 0;
            setChanged();
        }
        if (lit && refresh-- <= 0) {
            refresh = REFRESH;
            for (BlockPos p : reach(worldPosition)) {
                if (level.isEmptyBlock(p) && level.isLoaded(p)) {
                    level.setBlockAndUpdate(p, LIGHT);
                }
            }
        } else if (!lit && refresh == 0) {
            refresh = -1;
            darken(level, worldPosition);
        }
    }

    private static void darken(Level level, BlockPos pos) {
        for (BlockPos p : reach(pos)) {
            if (level.isLoaded(p) && level.getBlockState(p) == LIGHT) {
                level.removeBlock(p, false);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        darken(level, pos);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("lit", lit);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lit = in.getBooleanOr("lit", false);
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    public int maxRange() {
        return RANGE;
    }
}
