/*
 * CVT screen's server side: belt slots, control mode, ratio and target
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.network.ValueMenu;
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
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Buttons: 0 cycles the mode, 1 flips the manual ratio between speed and
 * torque, 2 and 3 step the unpowered and powered redstone states. Values:
 * 0 sets the size of the manual ratio, 1 the target torque.
 */
public final class CvtMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int MODE_BUTTON = 0;
    public static final int FLIP_BUTTON = 1;
    public static final int OFF_BUTTON = 2;
    public static final int ON_BUTTON = 3;
    public static final int RATIO_VALUE = 0;
    public static final int TARGET_VALUE = 1;
    public static final int INVENTORY_Y = 140;

    private final Container belts;
    private final ContainerData data;
    private final @Nullable CvtBlockEntity be;

    public CvtMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(CvtBlockEntity.BELTS), new SimpleContainerData(CvtBlockEntity.DATA), null);
    }

    CvtMenu(int id, Inventory inv, CvtBlockEntity be, ContainerData data) {
        this(id, inv, be.belts(), data, be);
    }

    private CvtMenu(int id, Inventory inv, Container belts, ContainerData data, @Nullable CvtBlockEntity be) {
        super(TorsionMenus.CVT.get(), id);
        checkContainerSize(belts, CvtBlockEntity.BELTS);
        checkContainerDataCount(data, CvtBlockEntity.DATA);
        this.belts = belts;
        this.data = data;
        this.be = be;
        for (int i = 0; i < CvtBlockEntity.BELTS; i++) {
            addSlot(new Belt(belts, i, 8 + i % 8 * 18, 18 + i / 8 * 18));
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public int ratio() {
        return (short) data.get(CvtBlockEntity.RATIO);
    }

    public CvtBlockEntity.Mode mode() {
        CvtBlockEntity.Mode[] modes = CvtBlockEntity.Mode.values();
        return modes[Math.clamp(data.get(CvtBlockEntity.MODE), 0, modes.length - 1)];
    }

    public int maxRatio() {
        return data.get(CvtBlockEntity.MAX);
    }

    public int state(boolean on) {
        return CvtBlockEntity.STATES[Math.clamp(data.get(on ? CvtBlockEntity.ON_STATE : CvtBlockEntity.OFF_STATE),
                0, CvtBlockEntity.STATES.length - 1)];
    }

    public int lubricant() {
        return data.get(CvtBlockEntity.LUBRICANT);
    }

    public int target() {
        return (data.get(CvtBlockEntity.TARGET + 1) & 0xFFFF) << 16 | data.get(CvtBlockEntity.TARGET) & 0xFFFF;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < MODE_BUTTON || id > ON_BUTTON) {
            return false;
        }
        if (be != null) {
            switch (id) {
                case MODE_BUTTON -> be.cycleMode();
                case FLIP_BUTTON -> be.flipRatio();
                default -> be.cycleState(id == ON_BUTTON);
            }
        }
        return true;
    }

    @Override
    public void setValue(int index, int value) {
        if (be == null || value < 1) {
            return;
        }
        if (index == RATIO_VALUE) {
            be.setRatio(be.ratio() < 0 ? -value : value);
        } else if (index == TARGET_VALUE) {
            be.setTarget(value);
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
        boolean moved = index < CvtBlockEntity.BELTS
                ? moveItemStackTo(stack, CvtBlockEntity.BELTS, slots.size(), true)
                : moveItemStackTo(stack, 0, CvtBlockEntity.BELTS, false);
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

    private static final class Belt extends Slot {
        Belt(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return stack.is(TorsionItems.DRIVE_BELT.get());
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
