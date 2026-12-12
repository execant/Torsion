/*
 * Launch cannon menu: the cannon's eleven slots and its aim, set either
 * by angles and speed or by a point to hit
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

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

public final class LaunchCannonMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int WIDTH = 212;
    public static final int INVENTORY_Y = 116;
    private static final int SIZE = LaunchCannonBlockEntity.SIZE;
    private static final int COLUMNS = 4;

    private final Container container;
    private final ContainerData data;
    private final @Nullable LaunchCannonBlockEntity be;

    public LaunchCannonMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(LaunchCannonBlockEntity.DATA), null);
    }

    LaunchCannonMenu(int id, Inventory inv, LaunchCannonBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private LaunchCannonMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable LaunchCannonBlockEntity be) {
        super(TorsionMenus.LAUNCH_CANNON.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, LaunchCannonBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % COLUMNS * 18, 18 + i / COLUMNS * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return container.canPlaceItem(getContainerSlot(), stack);
                }
            });
        }
        addStandardInventorySlots(inv, (WIDTH - 162) / 2, INVENTORY_Y);
        addDataSlots(data);
    }

    public int get(int index) {
        return data.get(index);
    }

    /* A value sent in two halves, low first */
    public int wide(int index) {
        return data.get(index + 1) << 16 | data.get(index) & 0xFFFF;
    }

    public boolean aimed() {
        return data.get(LaunchCannonBlockEntity.AIMED) != 0;
    }

    public boolean fused() {
        return data.get(LaunchCannonBlockEntity.FUSED) != 0;
    }

    public boolean loaded() {
        return data.get(LaunchCannonBlockEntity.LOADED) != 0;
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null) {
            be.set(index, value);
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
        boolean moved = index < SIZE ? moveItemStackTo(stack, SIZE, slots.size(), true)
                : container.canPlaceItem(0, stack) && moveItemStackTo(stack, 0, SIZE, false);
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
