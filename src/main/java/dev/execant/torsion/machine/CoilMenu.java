/*
 * Coil menu: the one tension coil a spring machine runs off
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CoilMenu extends AbstractContainerMenu {
    private static final int SIZE = 1;

    private final Container container;

    public CoilMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE));
    }

    CoilMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.COIL.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 80, 35) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return SpringBlockEntity.coil(stack);
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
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
                : SpringBlockEntity.coil(stack) && moveItemStackTo(stack, 0, SIZE, false);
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
