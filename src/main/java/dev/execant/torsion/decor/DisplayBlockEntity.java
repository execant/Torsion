/*
 * Display: while its tension coil has charge it holds up a screen five
 * blocks wide and three high over itself, showing the text of a written
 * book, in argon blue or the colour of a dye
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DisplayBlockEntity extends SpringBlockEntity {
    /* Ticks a plain coil runs on each turn of charge */
    private static final int DISCHARGE = 120;
    public static final int WIDTH = 5;
    public static final int HEIGHT = 3;
    public static final int MAX_LENGTH = 32768;

    private boolean on;
    private @Nullable DyeColor colour;
    private String message = "";

    public DisplayBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DISPLAY.get(), pos, state, 1);
    }

    public boolean on() {
        return on;
    }

    /** The dye the screen is coloured with, or null for argon blue. */
    public @Nullable DyeColor colour() {
        return colour;
    }

    public String message() {
        return message;
    }

    void colour(@Nullable DyeColor colour) {
        this.colour = colour;
        sync();
    }

    /* Pages run on into one another, a space between them where a page does not end in one */
    void write(List<Component> pages) {
        StringBuilder sb = new StringBuilder();
        for (Component page : pages) {
            String s = page.getString();
            if (!sb.isEmpty() && sb.charAt(sb.length() - 1) != ' ') {
                sb.append(' ');
            }
            sb.append(s);
        }
        message = sb.length() > MAX_LENGTH ? sb.substring(0, MAX_LENGTH) : sb.toString();
        sync();
    }

    /** Whether the space the screen fills is clear. */
    public boolean hasSpace() {
        Direction across = getBlockState().getValue(DisplayBlock.FACING).getClockWise();
        for (int i = -WIDTH / 2; i <= WIDTH / 2; i++) {
            for (int k = 1; k <= HEIGHT; k++) {
                if (!level.getBlockState(worldPosition.relative(across, i).above(k)).isAir()) {
                    return false;
                }
            }
        }
        return true;
    }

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

    private void sync() {
        setChanged();
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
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
        out.storeNullable("colour", DyeColor.CODEC, colour);
        out.putString("message", message);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        on = in.getBooleanOr("on", false);
        colour = in.read("colour", DyeColor.CODEC).orElse(null);
        message = in.getStringOr("message", "");
    }
}
