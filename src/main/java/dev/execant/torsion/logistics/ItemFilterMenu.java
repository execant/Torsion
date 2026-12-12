/*
 * Item filter menu: template, buffer, blacklist and the rules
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

public final class ItemFilterMenu extends AbstractContainerMenu {
    public static final int BLACKLIST_Y = 104;
    public static final int INVENTORY_Y = 154;

    private static final int SIZE = ItemFilterBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;
    private final @Nullable ItemFilterBlockEntity be;

    public ItemFilterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(ItemFilterBlockEntity.DATA + 1), null);
    }

    ItemFilterMenu(int id, Inventory inv, ItemFilterBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private ItemFilterMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable ItemFilterBlockEntity be) {
        super(TorsionMenus.ITEM_FILTER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, ItemFilterBlockEntity.DATA + 1);
        this.container = container;
        this.data = data;
        this.be = be;
        addSlot(new Slot(container, ItemFilterBlockEntity.TEMPLATE, 8, 18));
        addSlot(new Slot(container, ItemFilterBlockEntity.BUFFER, 8, 54) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return container.canPlaceItem(ItemFilterBlockEntity.BUFFER, stack);
            }
        });
        for (int i = 0; i < ItemFilterBlockEntity.BLACKLIST_SLOTS; i++) {
            addSlot(new Slot(container, ItemFilterBlockEntity.BLACKLIST + i, 17 + i % 8 * 18,
                    BLACKLIST_Y + i / 8 * 18));
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public ItemFilterBlockEntity.Rule rule(int i) {
        return ItemFilterBlockEntity.Rule.values()[Math.clamp(data.get(i), 0, 2)];
    }

    public boolean powered() {
        return data.get(ItemFilterBlockEntity.POWERED) != 0;
    }

    public ItemStack template() {
        return slots.get(ItemFilterBlockEntity.TEMPLATE).getItem();
    }

    /* Button i steps menu data rule i on */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= ItemFilterBlockEntity.DATA) {
            return false;
        }
        if (be != null) {
            be.cycle(id);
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
                : moveItemStackTo(stack, ItemFilterBlockEntity.BUFFER, ItemFilterBlockEntity.BUFFER + 1, false);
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
