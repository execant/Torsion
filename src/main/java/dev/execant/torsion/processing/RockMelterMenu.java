/*
 * Rock melter screen's server side: nine slots of what it melts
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

public final class RockMelterMenu extends AbstractContainerMenu {
    public static final int GRID_X = 62;
    public static final int GRID_Y = 17;

    private final Container container;
    private final ContainerData data;

    public RockMelterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(RockMelterBlockEntity.SLOTS),
                new SimpleContainerData(RockMelterBlockEntity.DATA));
    }

    RockMelterMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.ROCK_MELTER.get(), id);
        checkContainerSize(container, RockMelterBlockEntity.SLOTS);
        checkContainerDataCount(data, RockMelterBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < RockMelterBlockEntity.SLOTS; i++) {
            addSlot(new Slot(container, i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18));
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
        boolean moved = index < RockMelterBlockEntity.SLOTS
                ? moveItemStackTo(stack, RockMelterBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, 0, RockMelterBlockEntity.SLOTS, false);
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
