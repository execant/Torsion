/*
 * Defoliator menu: the poison potion going in, the bottles coming out
 * and the tank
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

public final class DefoliatorMenu extends AbstractContainerMenu {
    public static final int POTION_X = 62;
    public static final int BOTTLES_X = 98;
    public static final int SLOT_Y = 35;

    private final Container container;
    private final ContainerData data;

    public DefoliatorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(2), new SimpleContainerData(DefoliatorBlockEntity.DATA));
    }

    DefoliatorMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.DEFOLIATOR.get(), id);
        checkContainerSize(container, 2);
        checkContainerDataCount(data, DefoliatorBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, DefoliatorBlockEntity.POTION, POTION_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return DefoliatorBlockEntity.poisonous(stack);
            }
        });
        addSlot(new Slot(container, DefoliatorBlockEntity.BOTTLES, BOTTLES_X, SLOT_Y) {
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
        boolean moved = index <= DefoliatorBlockEntity.BOTTLES ? moveItemStackTo(stack, 2, slots.size(), true)
                : DefoliatorBlockEntity.poisonous(stack) && moveItemStackTo(stack, 0, 1, false);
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
