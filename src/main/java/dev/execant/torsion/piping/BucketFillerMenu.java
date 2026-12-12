/*
 * Bucket filler menu: eighteen container slots, the tank and the mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import org.jspecify.annotations.Nullable;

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

public final class BucketFillerMenu extends AbstractContainerMenu {
    public static final int MODE_BUTTON = 0;
    public static final int COLUMNS = 6;

    private static final int SIZE = BucketFillerBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;
    private final @Nullable BucketFillerBlockEntity be;

    public BucketFillerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(BucketFillerBlockEntity.DATA), null);
    }

    BucketFillerMenu(int id, Inventory inv, BucketFillerBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private BucketFillerMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable BucketFillerBlockEntity be) {
        super(TorsionMenus.BUCKET_FILLER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, BucketFillerBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % COLUMNS * 18, 17 + i / COLUMNS * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return BucketFillerBlockEntity.holdsFluid(stack);
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int amount() {
        return data.get(BucketFillerBlockEntity.AMOUNT);
    }

    public boolean filling() {
        return data.get(BucketFillerBlockEntity.FILLING) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != MODE_BUTTON) {
            return false;
        }
        if (be != null) {
            be.toggleMode();
        }
        return true;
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
                : BucketFillerBlockEntity.holdsFluid(stack) && moveItemStackTo(stack, 0, SIZE, false);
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
