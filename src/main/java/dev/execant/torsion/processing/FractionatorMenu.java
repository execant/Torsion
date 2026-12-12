/*
 * Fractionator screen's server side: ingredients, solvent and the tanks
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
import net.minecraft.world.item.Items;

public final class FractionatorMenu extends AbstractContainerMenu {
    public static final int GRID_X = 17;
    public static final int GRID_Y = 17;
    public static final int SOLVENT_X = 62;
    public static final int SOLVENT_Y = 53;
    private static final int SLOTS = FractionatorBlockEntity.SOLVENT + 1;

    private final Container container;
    private final ContainerData data;

    public FractionatorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SLOTS), new SimpleContainerData(FractionatorBlockEntity.DATA));
    }

    FractionatorMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.FRACTIONATOR.get(), id);
        checkContainerSize(container, SLOTS);
        checkContainerDataCount(data, FractionatorBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < FractionatorBlockEntity.INGREDIENTS; i++) {
            addSlot(new Slot(container, i, GRID_X + i / 3 * 18, GRID_Y + i % 3 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return FractionatorBlockEntity.weight(stack) > 0;
                }
            });
        }
        addSlot(new Slot(container, FractionatorBlockEntity.SOLVENT, SOLVENT_X, SOLVENT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.GHAST_TEAR);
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
        boolean moved;
        if (index < SLOTS) {
            moved = moveItemStackTo(stack, SLOTS, slots.size(), true);
        } else {
            moved = false;
            for (int i = 0; i < SLOTS && !moved; i++) {
                moved = container.canPlaceItem(i, stack) && moveItemStackTo(stack, i, i + 1, false);
            }
        }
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
