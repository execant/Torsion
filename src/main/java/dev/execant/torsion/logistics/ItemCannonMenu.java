/*
 * Item cannon menu: its nine slots and where it aims
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ItemCannonMenu extends AbstractContainerMenu implements ValueMenu {
    /** Values the screen sets: x, y and z of the aim, then the world. */
    public static final int WORLD_VALUE = 3;

    private static final int SIZE = ItemCannonBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;
    private final @Nullable ItemCannonBlockEntity be;

    public ItemCannonMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(ItemCannonBlockEntity.DATA), null);
    }

    ItemCannonMenu(int id, Inventory inv, ItemCannonBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private ItemCannonMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable ItemCannonBlockEntity be) {
        super(TorsionMenus.ITEM_CANNON.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, ItemCannonBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % 3 * 18, 17 + i / 3 * 18));
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    private int coordinate(int i) {
        return data.get(i) & 0xFFFF | data.get(i + 1) << 16;
    }

    public BlockPos target() {
        return new BlockPos(coordinate(ItemCannonBlockEntity.X), coordinate(ItemCannonBlockEntity.Y),
                coordinate(ItemCannonBlockEntity.Z));
    }

    public int world() {
        return data.get(ItemCannonBlockEntity.WORLD);
    }

    public boolean linked() {
        return data.get(ItemCannonBlockEntity.LINKED) != 0;
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null && index >= 0 && index <= WORLD_VALUE) {
            be.setAim(index, value);
        }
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
                : moveItemStackTo(stack, 0, SIZE, false);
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
