/*
 * Power bus screen's server side: a gear slot per side and its mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.Direction;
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

/** Slots and buttons are numbered by {@link Direction#get2DDataValue()}; button i switches side i's mode. */
public final class PowerBusMenu extends AbstractContainerMenu {
    /* Slot positions, south, west, north, east, laid out like a compass */
    public static final int[][] SLOTS = {{80, 54}, {56, 35}, {80, 16}, {104, 35}};
    public static final int INVENTORY_Y = 94;

    private final ContainerData data;
    private final @Nullable PowerBusBlockEntity be;

    public PowerBusMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(4), new SimpleContainerData(PowerBusBlockEntity.DATA), null);
    }

    PowerBusMenu(int id, Inventory inv, PowerBusBlockEntity be, ContainerData data) {
        this(id, inv, be.gears(), data, be);
    }

    private PowerBusMenu(int id, Inventory inv, Container gears, ContainerData data,
            @Nullable PowerBusBlockEntity be) {
        super(TorsionMenus.POWER_BUS.get(), id);
        checkContainerSize(gears, 4);
        checkContainerDataCount(data, PowerBusBlockEntity.DATA);
        this.data = data;
        this.be = be;
        for (int i = 0; i < 4; i++) {
            addSlot(new Slot(gears, i, SLOTS[i][0], SLOTS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return PowerBusBlockEntity.gear(stack) != null;
                }

                @Override
                public int getMaxStackSize() {
                    return 1;
                }
            });
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public boolean speedMode(int side) {
        return (data.get(PowerBusBlockEntity.MODES) >> side & 1) != 0;
    }

    /** Output sides over the whole bus; 0 when no controller drives it. */
    public int sides() {
        return data.get(PowerBusBlockEntity.SIDES);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > 3) {
            return false;
        }
        if (be != null) {
            be.toggleMode(Direction.from2DDataValue(id));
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
        boolean moved = index < 4
                ? moveItemStackTo(stack, 4, slots.size(), true)
                : moveItemStackTo(stack, 0, 4, false);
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
