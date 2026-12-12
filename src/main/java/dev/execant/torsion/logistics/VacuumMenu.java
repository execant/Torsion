/*
 * Vacuum menu: six rows of slots and the experience kept
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import org.jspecify.annotations.Nullable;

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

public final class VacuumMenu extends AbstractContainerMenu {
    public static final int RELEASE_BUTTON = 0;
    public static final int COLUMNS = 9;
    public static final int INVENTORY_Y = 140;

    private static final int SIZE = VacuumBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;
    private final @Nullable VacuumBlockEntity be;

    public VacuumMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(VacuumBlockEntity.DATA), null);
    }

    VacuumMenu(int id, Inventory inv, VacuumBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private VacuumMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable VacuumBlockEntity be) {
        super(TorsionMenus.VACUUM.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, VacuumBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % COLUMNS * 18, 18 + i / COLUMNS * 18));
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public int experience() {
        return data.get(VacuumBlockEntity.EXPERIENCE);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != RELEASE_BUTTON) {
            return false;
        }
        if (be != null) {
            be.release();
        }
        return true;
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
                : moveItemStackTo(stack, 0, SIZE, false);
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
