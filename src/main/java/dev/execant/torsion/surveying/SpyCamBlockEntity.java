/*
 * Spy camera: a screen calling it opens a map of the ground and the
 * creatures on it for 24 blocks round, as seen from above
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.level.block.state.BlockState;

public final class SpyCamBlockEntity extends CameraBlockEntity implements Ranged {
    public static final int RANGE = 24;

    public SpyCamBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SPY_CAM.get(), pos, state);
    }

    @Override
    public void activate(ServerPlayer player, BlockPos screen) {
        Component title = getBlockState().getBlock().getName();
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new SpyCamMenu(id, inv, this, screen), title),
                buf -> buf.writeBlockPos(worldPosition));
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
