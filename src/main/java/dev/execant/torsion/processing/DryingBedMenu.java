/*
 * Drying bed screen's server side: what it dried and its gauges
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

public final class DryingBedMenu extends AbstractContainerMenu {
    public static final int OUTPUT_X = 98;
    public static final int OUTPUT_Y = 35;

    private final Container container;
    private final ContainerData data;

    public DryingBedMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(DryingBedBlockEntity.DATA));
    }

    DryingBedMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.DRYING_BED.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, DryingBedBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, OUTPUT_X, OUTPUT_Y) {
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
        if (index != 0 || !moveItemStackTo(stack, 1, slots.size(), true)) {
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
