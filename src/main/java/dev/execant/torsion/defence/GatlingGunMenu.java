/*
 * Gatling gun menu: its belt, four rows of nine fed from the top left,
 * and the clip it ends in, with how far a reload has to go
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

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

public final class GatlingGunMenu extends AbstractContainerMenu {
    public static final int CLIP_X = 188;
    public static final int BELT_Y = 18;
    public static final int INVENTORY_Y = 102;
    private static final int SIZE = GatlingGunBlockEntity.SIZE;
    private static final int CLIP = GatlingGunBlockEntity.CLIP;
    private static final int COLUMNS = 9;

    private final Container container;
    private final ContainerData data;

    public GatlingGunMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(1));
    }

    GatlingGunMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.GATLING_GUN.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, 1);
        this.container = container;
        this.data = data;
        for (int i = 0; i < CLIP; i++) {
            addSlot(new Slot(container, i, 8 + i % COLUMNS * 18, BELT_Y + i / COLUMNS * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return getContainerSlot() == 0 && GatlingGunBlockEntity.isAmmo(stack);
                }
            });
        }
        addSlot(new Slot(container, CLIP, CLIP_X, BELT_Y + 27) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addStandardInventorySlots(inv, 26, INVENTORY_Y);
        addDataSlots(data);
    }

    /** Ticks a reload still has to run, or 0. */
    public int reload() {
        return data.get(0);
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
                : GatlingGunBlockEntity.isAmmo(stack) && moveItemStackTo(stack, 0, 1, false);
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
