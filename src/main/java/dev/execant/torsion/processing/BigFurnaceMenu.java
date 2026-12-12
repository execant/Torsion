/*
 * Lava furnace screen's server side: two rows in, two rows out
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

public final class BigFurnaceMenu extends AbstractContainerMenu {
    public static final int INPUT_Y = 18;
    public static final int OUTPUT_Y = 64;
    public static final int INVENTORY_Y = 114;

    private final Container container;
    private final ContainerData data;

    public BigFurnaceMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(2 * BigFurnaceBlockEntity.INPUTS),
                new SimpleContainerData(BigFurnaceBlockEntity.DATA));
    }

    BigFurnaceMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.BIG_FURNACE.get(), id);
        checkContainerSize(container, 2 * BigFurnaceBlockEntity.INPUTS);
        checkContainerDataCount(data, BigFurnaceBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < BigFurnaceBlockEntity.INPUTS; i++) {
            addSlot(new Slot(container, i, 8 + 18 * (i % 9), INPUT_Y + 18 * (i / 9)));
        }
        for (int i = 0; i < BigFurnaceBlockEntity.INPUTS; i++) {
            int x = 8 + 18 * (i % 9);
            int y = OUTPUT_Y + 18 * (i / 9);
            addSlot(new Slot(container, BigFurnaceBlockEntity.INPUTS + i, x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public void onTake(Player player, ItemStack stack) {
                    if (container instanceof BigFurnaceBlockEntity be) {
                        be.awardXp(player);
                    }
                    super.onTake(player, stack);
                }
            });
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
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
        int machine = 2 * BigFurnaceBlockEntity.INPUTS;
        boolean moved = index < machine ? moveItemStackTo(stack, machine, slots.size(), true)
                : moveItemStackTo(stack, 0, BigFurnaceBlockEntity.INPUTS, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
