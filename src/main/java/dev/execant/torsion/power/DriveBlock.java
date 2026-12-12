/*
 * Base block for anything that holds a DriveBlockEntity
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class DriveBlock extends BaseEntityBlock {
    private final Supplier<? extends BlockEntityType<? extends DriveBlockEntity>> type;

    protected DriveBlock(Properties props, Supplier<? extends BlockEntityType<? extends DriveBlockEntity>> type) {
        super(props);
        this.type = type;
    }

    /**
     * Output face for a block placed by {@code ctx}: power flows toward the
     * player. Pitches steeper than 60 degrees give a vertical block.
     */
    protected static Direction outputToward(BlockPlaceContext ctx, boolean vertical) {
        Player p = ctx.getPlayer();
        if (vertical && p != null && Math.abs(p.getXRot()) >= 60) {
            return p.getXRot() > 0 ? Direction.UP : Direction.DOWN;
        }
        return ctx.getHorizontalDirection().getOpposite();
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return type.get().create(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> beType) {
        return createTickerHelper(beType, type.get(),
                level.isClientSide() ? DriveBlockEntity::clientTick : DriveBlockEntity::serverTick);
    }
}
