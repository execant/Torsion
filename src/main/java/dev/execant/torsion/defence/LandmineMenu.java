/*
 * Landmine menu: the coil, four slots of gunpowder and four of
 * modifiers
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class LandmineMenu extends AbstractContainerMenu {
    private static final int SIZE = LandmineBlockEntity.SIZE;

    private final Container container;

    public LandmineMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE));
    }

    LandmineMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.LANDMINE.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        slot(0, 26, 35);
        for (int i = 0; i < 4; i++) {
            slot(LandmineBlockEntity.POWDER + i, 71 + 18 * i, 20);
            slot(LandmineBlockEntity.MODIFIERS + i, 71 + 18 * i, 50);
        }
        addStandardInventorySlots(inv, 8, 84);
    }

    private void slot(int index, int x, int y) {
        addSlot(new Slot(container, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return LandmineBlockEntity.fits(index, stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SIZE ? moveItemStackTo(stack, SIZE, slots.size(), true) : into(stack);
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

    /* One item into the first empty slot that takes it */
    private boolean into(ItemStack stack) {
        for (int i = 0; i < SIZE; i++) {
            Slot s = slots.get(i);
            if (!s.hasItem() && s.mayPlace(stack)) {
                s.setByPlayer(stack.split(1));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
