/*
 * Dome menu: the radius a protection dome is set to, and how far its
 * power lets it reach
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class DomeMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int RANGE_VALUE = 0;

    private final ContainerData data;
    private final @Nullable DomeBlockEntity be;

    public DomeMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainerData(DomeBlockEntity.DATA));
    }

    DomeMenu(int id, Inventory inv, @Nullable DomeBlockEntity be, ContainerData data) {
        super(TorsionMenus.DOME.get(), id);
        checkContainerDataCount(data, DomeBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addDataSlots(data);
    }

    public int set() {
        return data.get(DomeBlockEntity.SET);
    }

    public int reach() {
        return data.get(DomeBlockEntity.REACH);
    }

    public boolean clear() {
        return data.get(DomeBlockEntity.CLEAR) != 0;
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null && index == RANGE_VALUE && value >= 0 && value <= DomeBlockEntity.MAX_RANGE) {
            be.setRange(value);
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
