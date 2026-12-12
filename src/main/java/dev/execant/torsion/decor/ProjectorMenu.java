/*
 * Projector menu: its 24 slots, the first holding the slide shown
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ProjectorMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 8;
    public static final int LEFT = 17;
    public static final int TOP = 18;

    private final Container container;

    public ProjectorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(ProjectorBlockEntity.SIZE));
    }

    ProjectorMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.PROJECTOR.get(), id);
        checkContainerSize(container, ProjectorBlockEntity.SIZE);
        this.container = container;
        for (int i = 0; i < ProjectorBlockEntity.SIZE; i++) {
            addSlot(new Slot(container, i, LEFT + 18 * (i % COLUMNS), TOP + 18 * (i / COLUMNS)) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ProjectorBlockEntity.picture(stack) != ProjectorBlockEntity.NONE;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int size = ProjectorBlockEntity.SIZE;
        boolean moved = index < size ? moveItemStackTo(stack, size, slots.size(), true)
                : ProjectorBlockEntity.picture(stack) != ProjectorBlockEntity.NONE
                        && moveItemStackTo(stack, 0, size, false);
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
