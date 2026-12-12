/*
 * Crystallizer screen's server side: what it froze, its dry ice and its gauges
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import dev.execant.torsion.registry.TorsionItems;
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

public final class CrystallizerMenu extends AbstractContainerMenu {
    public static final int OUTPUT_X = 98;
    public static final int OUTPUT_Y = 35;
    public static final int COOLANT_X = 98;
    public static final int COOLANT_Y = 60;

    private final Container container;
    private final ContainerData data;

    public CrystallizerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(2), new SimpleContainerData(CrystallizerBlockEntity.DATA));
    }

    CrystallizerMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.CRYSTALLIZER.get(), id);
        checkContainerSize(container, 2);
        checkContainerDataCount(data, CrystallizerBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, CrystallizerBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new Slot(container, CrystallizerBlockEntity.COOLANT, COOLANT_X, COOLANT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(TorsionItems.DRY_ICE.get());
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
        boolean moved = index <= CrystallizerBlockEntity.COOLANT
                ? moveItemStackTo(stack, 2, slots.size(), true)
                : moveItemStackTo(stack, CrystallizerBlockEntity.COOLANT, CrystallizerBlockEntity.COOLANT + 1, false);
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
