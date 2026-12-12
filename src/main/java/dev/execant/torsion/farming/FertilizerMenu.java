/*
 * Fertilizer menu: three rows of bone meal or compost and the water tank
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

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

public final class FertilizerMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 6;
    public static final int SLOTS_X = 26;
    public static final int SLOTS_Y = 18;

    private static final int SIZE = FertilizerBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;

    public FertilizerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(FertilizerBlockEntity.DATA));
    }

    FertilizerMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.FERTILIZER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, FertilizerBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, SLOTS_X + i % COLUMNS * 18, SLOTS_Y + i / COLUMNS * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return FertilizerBlockEntity.feeds(stack);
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
        boolean moved = index < SIZE ? moveItemStackTo(stack, SIZE, slots.size(), true)
                : FertilizerBlockEntity.feeds(stack) && moveItemStackTo(stack, 0, SIZE, false);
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
