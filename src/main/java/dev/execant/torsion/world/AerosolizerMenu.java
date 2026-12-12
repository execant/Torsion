/*
 * Aerosolizer menu: a row of potion slots under their chambers
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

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
import net.minecraft.world.item.Items;

public final class AerosolizerMenu extends AbstractContainerMenu {
    public static final int SLOTS_Y = 54;

    private static final int SIZE = AerosolizerBlockEntity.CHAMBERS;

    private final Container container;
    private final ContainerData data;

    public AerosolizerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(AerosolizerBlockEntity.DATA));
    }

    AerosolizerMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.AEROSOLIZER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, AerosolizerBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i * 18, SLOTS_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.is(Items.POTION);
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int doses(int chamber) {
        return data.get(chamber);
    }

    /** The registry id of the chamber's effect plus one, or 0 when it is empty. */
    public int effect(int chamber) {
        return data.get(SIZE + chamber);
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
                : stack.is(Items.POTION) && moveItemStackTo(stack, 0, SIZE, false);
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
