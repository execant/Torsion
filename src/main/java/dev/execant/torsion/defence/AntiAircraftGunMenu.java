/*
 * Anti-aircraft gun menu: its store of scrap, three rows of nine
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

public final class AntiAircraftGunMenu extends AbstractContainerMenu {
    private static final int SIZE = AntiAircraftGunBlockEntity.SIZE;
    private static final int COLUMNS = 9;

    private final Container container;

    public AntiAircraftGunMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE));
    }

    AntiAircraftGunMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.ANTI_AIRCRAFT_GUN.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % COLUMNS * 18, 18 + i / COLUMNS * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return AntiAircraftGunBlockEntity.isAmmo(stack);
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
                : AntiAircraftGunBlockEntity.isAmmo(stack) && moveItemStackTo(stack, 0, SIZE, false);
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
