/*
 * Auto crafter menu: two rows of patterns, each over its output
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import static dev.execant.torsion.processing.AutoCrafterBlockEntity.OUTPUTS;
import static dev.execant.torsion.processing.AutoCrafterBlockEntity.PATTERNS;
import static dev.execant.torsion.processing.AutoCrafterBlockEntity.SIZE;

import dev.execant.torsion.registry.TorsionMenus;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.tool.PatternSlot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class AutoCrafterMenu extends AbstractContainerMenu {
    /** Buttons 0 to 17 ask for a craft from that pattern; this one switches the mode. */
    public static final int MODE_BUTTON = PATTERNS;
    /** Top of each row's request strip; the patterns sit just below it, the outputs below them. */
    public static final int[] ROWS = {14, 58};
    public static final int INVENTORY_Y = 140;

    private final Container container;
    private final ContainerData data;
    private final @Nullable AutoCrafterBlockEntity be;

    public AutoCrafterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(AutoCrafterBlockEntity.DATA), null);
    }

    AutoCrafterMenu(int id, Inventory inv, AutoCrafterBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private AutoCrafterMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable AutoCrafterBlockEntity be) {
        super(TorsionMenus.AUTO_CRAFTER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, AutoCrafterBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < PATTERNS; i++) {
            addSlot(new Pattern(container, i, x(i), y(i)));
        }
        for (int i = 0; i < PATTERNS; i++) {
            addSlot(new Output(container, OUTPUTS + i, x(i), y(i) + 18));
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public static int x(int pattern) {
        return 8 + pattern % 9 * 18;
    }

    public static int y(int pattern) {
        return ROWS[pattern / 9] + 5;
    }

    public boolean continuous() {
        return data.get(0) != 0;
    }

    public boolean powered() {
        return data.get(1) != 0;
    }

    public boolean flashing(int pattern) {
        return (data.get(2 + pattern / 9) >> pattern % 9 & 1) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > MODE_BUTTON) {
            return false;
        }
        if (be != null && player.level() instanceof ServerLevel level) {
            if (id == MODE_BUTTON) {
                be.toggleMode();
            } else {
                be.request(level, id);
            }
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
        int machine = 2 * PATTERNS;
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, PATTERNS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    private static final class Pattern extends Slot {
        Pattern(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return PatternSlot.fits(stack, CraftingPattern.Mode.CRAFTING) && AutoCrafterBlockEntity.usable(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

    private static final class Output extends Slot {
        Output(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
