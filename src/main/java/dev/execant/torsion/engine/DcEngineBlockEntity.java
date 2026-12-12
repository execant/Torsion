/*
 * DC electric engine: runs while it has a redstone signal, or always with
 * a redstone upgrade
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DcEngineBlockEntity extends EngineBlockEntity {
    private boolean clock;

    public DcEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DC_ENGINE.get(), pos, state);
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        return clock || level.hasNeighborSignal(worldPosition);
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (!upgrade.is(TorsionItems.REDSTONE_UPGRADE)) {
            return super.upgrade(level, upgrade);
        }
        if (clock) {
            return false;
        }
        clock = true;
        setChanged();
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (clock) {
            Upgradeable.drop(level, pos, TorsionItems.REDSTONE_UPGRADE);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("clock", clock);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        clock = in.getBooleanOr("clock", false);
    }
}
