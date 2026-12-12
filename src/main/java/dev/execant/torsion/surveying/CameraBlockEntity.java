/*
 * Base for the cameras a screen can reach: run off a tension coil, they
 * hold three dyes whose colours make the code a screen calls them by
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.SpringBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class CameraBlockEntity extends SpringBlockEntity {
    /* Ticks a plain coil runs on each turn of charge */
    static final int DISCHARGE = 120;
    public static final int SIZE = 4;
    public static final int CODE = 3;

    private boolean on;

    protected CameraBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, SIZE);
    }

    /** The colours of {@link #CODE} dyes from slot {@code from}, or null if any is missing. */
    public static @Nullable List<DyeColor> code(List<ItemStack> items, int from) {
        List<DyeColor> code = new ArrayList<>();
        for (int i = from; i < from + CODE; i++) {
            DyeColor c = items.get(i).get(DataComponents.DYE);
            if (c == null) {
                return null;
            }
            code.add(c);
        }
        return code;
    }

    public @Nullable List<DyeColor> code() {
        return code(items(), 1);
    }

    /** Whether its coil has charge left to run on. */
    public boolean on() {
        return on;
    }

    /** What the camera does for a player at a screen that calls it. */
    public abstract void activate(ServerPlayer player, BlockPos screen);

    @Override
    protected int discharge() {
        return DISCHARGE;
    }

    @Override
    protected void tick(ServerLevel level) {
        boolean now = unwind();
        if (now != on) {
            on = now;
            sync();
        }
    }

    protected void sync() {
        setChanged();
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == 0 ? coil(stack) : stack.has(DataComponents.DYE);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CameraMenu(id, inv, this);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("on", on);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        on = in.getBooleanOr("on", false);
    }
}
