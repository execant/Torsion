/*
 * Camera menu: the coil a camera runs off and the three dyes of its code
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import dev.execant.torsion.machine.SpringBlockEntity;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class CameraMenu extends AbstractContainerMenu {
    public static final int COIL_X = 26;
    public static final int CODE_X = 98;
    public static final int ROW_Y = 35;

    private final Container container;

    public CameraMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(CameraBlockEntity.SIZE));
    }

    CameraMenu(int id, Inventory inv, Container container) {
        super(TorsionMenus.CAMERA.get(), id);
        checkContainerSize(container, CameraBlockEntity.SIZE);
        this.container = container;
        addSlot(new Slot(container, 0, COIL_X, ROW_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SpringBlockEntity.coil(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int i = 0; i < CameraBlockEntity.CODE; i++) {
            addSlot(new DyeSlot(container, i + 1, CODE_X + 18 * i, ROW_Y));
        }
        addStandardInventorySlots(inv, 8, 84);
    }

    /** One dye of a code. */
    static final class DyeSlot extends Slot {
        DyeSlot(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.has(DataComponents.DYE);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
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
        int size = CameraBlockEntity.SIZE;
        boolean moved = index < size ? moveItemStackTo(stack, size, slots.size(), true)
                : SpringBlockEntity.coil(stack) ? moveItemStackTo(stack, 0, 1, false)
                : stack.has(DataComponents.DYE) && moveItemStackTo(stack, 1, size, false);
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
