/*
 * Grinder screen's server side: input, output and the progress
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

public final class GrinderMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 56;
    public static final int OUTPUT_X = 116;
    public static final int SLOT_Y = 35;
    public static final int BUCKET_X = 152;
    public static final int BUCKET_Y = 53;

    private final Container container;
    private final ContainerData data;

    public GrinderMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(3), new SimpleContainerData(GrinderBlockEntity.DATA));
    }

    GrinderMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.GRINDER.get(), id);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, GrinderBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, GrinderBlockEntity.INPUT, INPUT_X, SLOT_Y));
        addSlot(new Slot(container, GrinderBlockEntity.OUTPUT, OUTPUT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new Slot(container, GrinderBlockEntity.BUCKET, BUCKET_X, BUCKET_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BUCKET);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int progress() {
        return data.get(GrinderBlockEntity.PROGRESS);
    }

    public int needed() {
        return data.get(GrinderBlockEntity.NEEDED);
    }

    public int lubricant() {
        return data.get(GrinderBlockEntity.LUBRICANT);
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
        if (index <= GrinderBlockEntity.BUCKET) {
            moved = moveItemStackTo(stack, 3, slots.size(), true);
        } else if (stack.is(Items.BUCKET)) {
            moved = moveItemStackTo(stack, GrinderBlockEntity.BUCKET, GrinderBlockEntity.BUCKET + 1, false);
        } else {
            moved = moveItemStackTo(stack, GrinderBlockEntity.INPUT, GrinderBlockEntity.INPUT + 1, false);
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
