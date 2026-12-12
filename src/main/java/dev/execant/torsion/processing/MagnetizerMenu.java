/*
 * Magnetizer screen's server side: the core slot and the progress
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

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
import net.minecraft.world.phys.Vec3;

public final class MagnetizerMenu extends AbstractContainerMenu {
    public static final int SLOT_X = 80;
    public static final int SLOT_Y = 22;

    private final ContainerData data;
    private final @Nullable MagnetizerBlockEntity be;

    public MagnetizerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(MagnetizerBlockEntity.DATA), null);
    }

    MagnetizerMenu(int id, Inventory inv, MagnetizerBlockEntity be, ContainerData data) {
        this(id, inv, be.slot(), data, be);
    }

    private MagnetizerMenu(int id, Inventory inv, Container slot, ContainerData data,
            @Nullable MagnetizerBlockEntity be) {
        super(TorsionMenus.MAGNETIZER.get(), id);
        checkContainerSize(slot, 1);
        checkContainerDataCount(data, MagnetizerBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addSlot(new Slot(slot, 0, SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return MagnetizerBlockEntity.charges(stack);
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return container.getMaxStackSize(stack);
            }
        });
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int progress() {
        return data.get(MagnetizerBlockEntity.PROGRESS);
    }

    public int needed() {
        return data.get(MagnetizerBlockEntity.NEEDED);
    }

    public int core() {
        return data.get(MagnetizerBlockEntity.CORE);
    }

    /** Status line key: running, no core, too little power or a steady signal. */
    public String state() {
        return switch (data.get(MagnetizerBlockEntity.STATE)) {
            case MagnetizerBlockEntity.NO_CORE -> "no_core";
            case MagnetizerBlockEntity.NO_POWER -> "no_power";
            case MagnetizerBlockEntity.STEADY -> "steady";
            default -> "running";
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index == 0
                ? moveItemStackTo(stack, 1, slots.size(), true)
                : moveItemStackTo(stack, 0, 1, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved()
                && player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64;
    }
}
