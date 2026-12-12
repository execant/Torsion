/*
 * Compactor screen's server side: four inputs, the output, pressure and heat
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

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

public final class CompactorMenu extends AbstractContainerMenu {
    public static final int GRID_X = 44;
    public static final int GRID_Y = 26;
    public static final int OUTPUT_X = 116;
    public static final int OUTPUT_Y = 35;
    private static final int SLOTS = CompactorBlockEntity.INPUTS + 1;

    private final Container container;
    private final ContainerData data;

    public CompactorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SLOTS), new SimpleContainerData(CompactorBlockEntity.DATA));
    }

    CompactorMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.COMPACTOR.get(), id);
        checkContainerSize(container, SLOTS);
        checkContainerDataCount(data, CompactorBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < CompactorBlockEntity.INPUTS; i++) {
            addSlot(new Slot(container, i, GRID_X + i % 2 * 18, GRID_Y + i / 2 * 18));
        }
        addSlot(new Slot(container, CompactorBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int get(int i) {
        return data.get(i);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < SLOTS
                ? moveItemStackTo(stack, SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, CompactorBlockEntity.INPUTS, false);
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
