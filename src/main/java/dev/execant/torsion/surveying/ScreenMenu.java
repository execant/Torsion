/*
 * Screen menu: the three dyes that pick the camera a screen calls
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ScreenMenu extends AbstractContainerMenu {
    public static final int CODE_X = 62;
    public static final int ROW_Y = 35;

    private final Container container;

    public ScreenMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(CameraBlockEntity.CODE));
    }

    ScreenMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.SCREEN.get(), id);
        checkContainerSize(container, CameraBlockEntity.CODE);
        this.container = container;
        for (int i = 0; i < CameraBlockEntity.CODE; i++) {
            addSlot(new CameraMenu.DyeSlot(container, i, CODE_X + 18 * i, ROW_Y));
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
        int size = CameraBlockEntity.CODE;
        boolean moved = index < size ? moveItemStackTo(stack, size, slots.size(), true)
                : stack.has(DataComponents.DYE) && moveItemStackTo(stack, 0, size, false);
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
