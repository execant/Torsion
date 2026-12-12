/*
 * Smoke detector: while its coil has charge, sounds and gives a redstone
 * signal when there is fire within 8 blocks, and chirps now and then
 * once the coil runs low
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SmokeDetectorBlockEntity extends SpringBlockEntity implements Ranged {
    static final int DISCHARGE = 1200;
    static final int RANGE = 8;
    /* It looks for fire this often, in ticks */
    static final int CHECK = 10;
    /* Charge left at or below which it chirps */
    static final int LOW = 8;
    static final int ALARM_BEEP = 4;
    static final int LOW_BEEP = 600;

    private boolean alarm;
    private int beep;

    public SmokeDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SMOKE_DETECTOR.get(), pos, state);
    }

    public boolean alarm() {
        return alarm;
    }

    @Override
    protected int discharge() {
        return DISCHARGE;
    }

    @Override
    protected void tick(ServerLevel level) {
        boolean on = unwind();
        if (!on || level.getGameTime() % CHECK == 0) {
            sound(level, on && fire(level));
        }
        if (!on) {
            return;
        }
        int charge = TensionCoilItem.charge(items().getFirst());
        int every = alarm ? ALARM_BEEP : charge <= LOW ? LOW_BEEP : 0;
        if (every > 0 && ++beep >= every) {
            beep = 0;
            level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.BLOCKS, 0.5F,
                    alarm ? 2 : 1.5F);
        }
    }

    private boolean fire(ServerLevel level) {
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-RANGE, -RANGE, -RANGE),
                worldPosition.offset(RANGE, RANGE, RANGE))) {
            if (level.getBlockState(p).is(BlockTags.FIRE)) {
                return true;
            }
        }
        return false;
    }

    private void sound(ServerLevel level, boolean on) {
        if (on != alarm) {
            alarm = on;
            setChanged();
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("alarm", alarm);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        alarm = in.getBooleanOr("alarm", false);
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
