/*
 * Weather controller menu: two rows of seeding charges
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
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class WeatherControllerMenu extends AbstractContainerMenu {
    private static final int SIZE = WeatherControllerBlockEntity.SIZE;

    private final Container container;

    public WeatherControllerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE));
    }

    WeatherControllerMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.WEATHER_CONTROLLER.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % 9 * 18, 26 + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return WeatherControllerBlockEntity.charge(stack);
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
                : WeatherControllerBlockEntity.charge(stack) && moveItemStackTo(stack, 0, SIZE, false);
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
