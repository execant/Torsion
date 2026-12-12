/*
 * Area igniter menu: two rows of fuel and its temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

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

public final class AreaIgniterMenu extends AbstractContainerMenu {
    private static final int SIZE = AreaIgniterBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;

    public AreaIgniterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(AreaIgniterBlockEntity.DATA));
    }

    AreaIgniterMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.AREA_IGNITER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, AreaIgniterBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % 9 * 18, 34 + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return AreaIgniterBlockEntity.burns(stack);
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int temperature() {
        return (short) data.get(0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SIZE ? moveItemStackTo(stack, SIZE, slots.size(), true)
                : AreaIgniterBlockEntity.burns(stack) && moveItemStackTo(stack, 0, SIZE, false);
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
