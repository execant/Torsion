/*
 * Drop processor screen's server side: blocks in, drops out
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

public final class DropProcessorMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 56;
    public static final int OUTPUT_X = 116;
    public static final int SLOT_Y = 35;

    private final Container container;
    private final ContainerData data;

    public DropProcessorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(2), new SimpleContainerData(DropProcessorBlockEntity.DATA));
    }

    DropProcessorMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.DROP_PROCESSOR.get(), id);
        checkContainerSize(container, 2);
        checkContainerDataCount(data, DropProcessorBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, DropProcessorBlockEntity.INPUT, INPUT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return DropProcessorBlockEntity.breaks(stack);
            }
        });
        addSlot(new Slot(container, DropProcessorBlockEntity.OUTPUT, OUTPUT_X, SLOT_Y) {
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
        ItemStack copy = stack.copy();
        boolean moved = index <= DropProcessorBlockEntity.OUTPUT ? moveItemStackTo(stack, 2, slots.size(), true)
                : DropProcessorBlockEntity.breaks(stack) && moveItemStackTo(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
