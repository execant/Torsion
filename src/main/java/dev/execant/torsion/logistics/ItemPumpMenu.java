/*
 * Item pump menu: two rows of filter slots that hold no items, and the
 * filter's three switches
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
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ItemPumpMenu extends AbstractContainerMenu {
    public static final int TOP = 60;

    private static final int FILTERS = ItemPumpBlockEntity.FILTERS;

    private final ContainerData data;
    private final @Nullable ItemPumpBlockEntity be;

    public ItemPumpMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(FILTERS), new SimpleContainerData(ItemPumpBlockEntity.DATA), null);
    }

    ItemPumpMenu(int id, Inventory inv, Container filters, ContainerData data, @Nullable ItemPumpBlockEntity be) {
        super(TorsionMenus.ITEM_PUMP.get(), id);
        checkContainerSize(filters, FILTERS);
        checkContainerDataCount(data, ItemPumpBlockEntity.DATA);
        this.data = data;
        this.be = be;
        for (int i = 0; i < FILTERS; i++) {
            addSlot(new Slot(filters, i, 8 + i % 9 * 18, TOP + i / 9 * 18) {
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
        addStandardInventorySlots(inv, 8, 110);
        addDataSlots(data);
    }

    public boolean on(int i) {
        return data.get(i) != 0;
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
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= ItemPumpBlockEntity.DATA) {
            return false;
        }
        if (be != null) {
            be.toggle(id);
        }
        return true;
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
