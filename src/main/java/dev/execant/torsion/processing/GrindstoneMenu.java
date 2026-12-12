/*
 * Grindstone screen's server side: the tool on the wheel and its water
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

public final class GrindstoneMenu extends AbstractContainerMenu {
    public static final int TOOL_X = 80;
    public static final int TOOL_Y = 35;

    private final Container container;
    private final ContainerData data;

    public GrindstoneMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(GrindstoneBlockEntity.DATA));
    }

    GrindstoneMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.GRINDSTONE.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, GrindstoneBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, TOOL_X, TOOL_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GrindstoneBlockEntity.hones(stack);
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
        ItemStack copy = stack.copy();
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : GrindstoneBlockEntity.hones(stack) && moveItemStackTo(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
