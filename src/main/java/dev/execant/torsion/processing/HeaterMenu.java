/*
 * Heater screen's server side: eighteen fuel slots and the set temperature
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.network.ValueMenu;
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

/** Value 0 is the set temperature. */
public final class HeaterMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int GRID_X = 8;
    public static final int GRID_Y = 18;
    public static final int TARGET_VALUE = 0;

    private final Container container;
    private final ContainerData data;
    private final @Nullable HeaterBlockEntity be;

    public HeaterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(HeaterBlockEntity.SLOTS), new SimpleContainerData(HeaterBlockEntity.DATA),
                null);
    }

    HeaterMenu(int id, Inventory inv, HeaterBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private HeaterMenu(int id, Inventory inv, Container container, ContainerData data, @Nullable HeaterBlockEntity be) {
        super(TorsionMenus.HEATER.get(), id);
        checkContainerSize(container, HeaterBlockEntity.SLOTS);
        checkContainerDataCount(data, HeaterBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < HeaterBlockEntity.SLOTS; i++) {
            addSlot(new Slot(container, i, GRID_X + i % 9 * 18, GRID_Y + i / 9 * 18));
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int temperature() {
        return data.get(HeaterBlockEntity.TEMPERATURE);
    }

    public int target() {
        return data.get(HeaterBlockEntity.TARGET);
    }

    @Override
    public void setValue(int index, int value) {
        if (index == TARGET_VALUE && be != null) {
            be.setTarget(value);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < HeaterBlockEntity.SLOTS
                ? moveItemStackTo(stack, HeaterBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, HeaterBlockEntity.SLOTS, false);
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
