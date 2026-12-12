/*
 * Music box menu: how many notes each channel holds, and the edits its
 * screen sends
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import dev.execant.torsion.decor.MusicNote.Length;
import dev.execant.torsion.decor.MusicNote.Voice;
import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class MusicBoxMenu extends AbstractContainerMenu implements ValueMenu {
    /* Edits, each with its channel in the low four bits of the value */
    public static final int NOTE = 0;
    public static final int REST = 1;
    public static final int BACKSPACE = 2;
    public static final int CLEAR_CHANNEL = 3;
    public static final int CLEAR_ALL = 4;
    public static final int DEMO = 5;

    private final ContainerData data;
    private final @Nullable MusicBoxBlockEntity be;

    public MusicBoxMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainerData(MusicBoxBlockEntity.CHANNELS));
    }

    MusicBoxMenu(int id, Inventory inv, @Nullable MusicBoxBlockEntity be, ContainerData data) {
        super(TorsionMenus.MUSIC_BOX.get(), id);
        checkContainerDataCount(data, MusicBoxBlockEntity.CHANNELS);
        this.data = data;
        this.be = be;
        addDataSlots(data);
    }

    /** Value for a note, or with {@link #REST} a rest of its length. */
    public static int note(int channel, MusicNote n) {
        return n.pack() << 4 | channel;
    }

    /** Value for a rest of {@code length}. */
    public static int rest(int channel, Length length) {
        return note(channel, new MusicNote(length, MusicNote.REST, Voice.HARP));
    }

    public int notes(int channel) {
        return data.get(channel);
    }

    @Override
    public void setValue(int index, int value) {
        if (be == null || value < 0) {
            return;
        }
        int channel = value & 0xF;
        switch (index) {
            case NOTE, REST -> {
                MusicNote n = MusicNote.unpack(value >>> 4);
                if (n != null) {
                    be.add(channel, index == REST ? new MusicNote(n.length(), MusicNote.REST, Voice.HARP) : n);
                }
            }
            case BACKSPACE -> be.backspace(channel);
            case CLEAR_CHANNEL -> be.clear(channel);
            case CLEAR_ALL -> be.clearAll();
            case DEMO -> be.loadDemo();
            default -> {
            }
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || Container.stillValidBlockEntity(be, player);
    }
}
