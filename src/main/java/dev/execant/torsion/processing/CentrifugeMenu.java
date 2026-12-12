/*
 * Centrifuge screen's server side: the input, nine outputs and the tank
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

public final class CentrifugeMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 26;
    public static final int INPUT_Y = 35;
    public static final int GRID_X = 80;
    public static final int GRID_Y = 17;

    private final Container container;
    private final ContainerData data;

    public CentrifugeMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(CentrifugeBlockEntity.SLOTS),
                new SimpleContainerData(CentrifugeBlockEntity.DATA));
    }

    CentrifugeMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.CENTRIFUGE.get(), id);
        checkContainerSize(container, CentrifugeBlockEntity.SLOTS);
        checkContainerDataCount(data, CentrifugeBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, CentrifugeBlockEntity.INPUT, INPUT_X, INPUT_Y));
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(container, CentrifugeBlockEntity.OUTPUTS + i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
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
        boolean moved = index < CentrifugeBlockEntity.SLOTS
                ? moveItemStackTo(stack, CentrifugeBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, CentrifugeBlockEntity.INPUT, CentrifugeBlockEntity.INPUT + 1, false);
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
