/*
 * Filling station menu: the waiting, filling and finished items, the
 * fuel that tops the tank up, and the tank
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class FillingStationMenu extends AbstractContainerMenu {
    private static final int SIZE = FillingStationBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;

    public FillingStationMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(FillingStationBlockEntity.DATA));
    }

    FillingStationMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.FILLING_STATION.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, FillingStationBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Placed(container, FillingStationBlockEntity.INPUT, 44, 35));
        addSlot(new Placed(container, FillingStationBlockEntity.FILLING, 92, 35));
        addSlot(new Placed(container, FillingStationBlockEntity.OUTPUT, 140, 35));
        addSlot(new Placed(container, FillingStationBlockEntity.FUEL, 26, 53));
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    /* Each slot takes what the station would take there, and the filling and finished ones nothing */
    private static final class Placed extends Slot {
        Placed(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return FillingStationBlockEntity.accepts(getContainerSlot(), stack);
        }
    }

    public int amount() {
        return data.get(FillingStationBlockEntity.AMOUNT);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved;
        if (index < SIZE) {
            moved = moveItemStackTo(stack, SIZE, slots.size(), true);
        } else if (stack.getItem() instanceof FuelHolder) {
            moved = moveItemStackTo(stack, 0, 1, false);
        } else {
            moved = FillingStationBlockEntity.fuel(stack) && moveItemStackTo(stack, 3, 4, false);
        }
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
