/*
 * Borer menu: the cells of the face it cuts, whether it keeps what it
 * digs, and what the face in front of it needs
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class BorerMenu extends AbstractContainerMenu {
    public static final int HEIGHT = 222;

    private final ContainerData data;
    private final @Nullable BorerBlockEntity be;

    public BorerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainerData(BorerBlockEntity.DATA), null);
    }

    BorerMenu(int id, Inventory inv, ContainerData data, @Nullable BorerBlockEntity be) {
        super(TorsionMenus.BORER.get(), id);
        checkContainerDataCount(data, BorerBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addStandardInventorySlots(inv, 8, HEIGHT - 82);
        addDataSlots(data);
    }

    public boolean cuts(int column, int row) {
        int bit = BorerBlockEntity.COLUMNS * row + column;
        return (data.get(BorerBlockEntity.CUT + bit / 16) >>> bit % 16 & 1) != 0;
    }

    public boolean keeps() {
        return data.get(BorerBlockEntity.KEEP) != 0;
    }

    public boolean jammed() {
        return data.get(BorerBlockEntity.JAMMED) != 0;
    }

    public long power() {
        long p = 0;
        for (int i = 3; i >= 0; i--) {
            p = p << 16 | data.get(BorerBlockEntity.POWER + i) & 0xFFFF;
        }
        return p;
    }

    public int torque() {
        return data.get(BorerBlockEntity.TORQUE) & 0xFFFF | data.get(BorerBlockEntity.TORQUE + 1) << 16;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > BorerBlockEntity.RESET) {
            return false;
        }
        if (be != null) {
            be.press(id);
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || be.getLevel() != null && be.getLevel().getBlockEntity(be.getBlockPos()) == be
                && player.isWithinBlockInteractionRange(be.getBlockPos(), 4);
    }
}
