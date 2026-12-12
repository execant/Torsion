/*
 * Coil winder screen's server side: the coil slot and the mode button
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.TensionCoilItem;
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

/** Button 0 switches between winding and unwinding. */
public final class WinderMenu extends AbstractContainerMenu {
    public static final int MODE_BUTTON = 0;
    public static final int SLOT_X = 80;
    public static final int SLOT_Y = 22;

    private final ContainerData data;
    private final @Nullable WinderBlockEntity be;

    public WinderMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(WinderBlockEntity.DATA), null);
    }

    WinderMenu(int id, Inventory inv, WinderBlockEntity be, ContainerData data) {
        this(id, inv, be.coil(), data, be);
    }

    private WinderMenu(int id, Inventory inv, Container coil, ContainerData data, @Nullable WinderBlockEntity be) {
        super(TorsionMenus.WINDER.get(), id);
        checkContainerSize(coil, 1);
        checkContainerDataCount(data, WinderBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addSlot(new Slot(coil, 0, SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.getItem() instanceof TensionCoilItem;
            }
        });
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public boolean winding() {
        return data.get(WinderBlockEntity.WINDING) != 0;
    }

    public int charge() {
        return data.get(WinderBlockEntity.CHARGE);
    }

    /** Turns the coil will take at the torque coming in. */
    public int limit() {
        return data.get(WinderBlockEntity.LIMIT);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != MODE_BUTTON) {
            return false;
        }
        if (be != null) {
            be.toggle();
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
