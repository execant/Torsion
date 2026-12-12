/*
 * Sorting machine menu: three rows of filter slots that hold no items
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
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class SortingMenu extends AbstractContainerMenu {
    public static final int FILTERS = 3 * SortingBlockEntity.ROW;
    public static final int TOP = 20;

    private final Container filters;
    private final @Nullable SortingBlockEntity be;

    public SortingMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(FILTERS), null);
    }

    SortingMenu(int id, Inventory inv, Container filters, @Nullable SortingBlockEntity be) {
        super(TorsionMenus.SORTING.get(), id);
        checkContainerSize(filters, FILTERS);
        this.filters = filters;
        this.be = be;
        for (int i = 0; i < FILTERS; i++) {
            addSlot(new Slot(filters, i, 8 + i % SortingBlockEntity.ROW * 18, TOP + i / SortingBlockEntity.ROW * 22) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inv, 8, 100);
    }

    /* A click on a filter sets it to the carried item, or clears it with an empty hand */
    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (slot < 0 || slot >= FILTERS) {
            super.clicked(slot, button, input, player);
            return;
        }
        if (be != null) {
            be.setFilter(slot, getCarried());
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || be.getLevel() != null && be.getLevel().getBlockEntity(be.getBlockPos()) == be
                && player.isWithinBlockInteractionRange(be.getBlockPos(), 4);
    }
}
