/*
 * Foundry menu
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.foundry;

import static dev.execant.torsion.foundry.FoundryBlockEntity.ADDITIVES;
import static dev.execant.torsion.foundry.FoundryBlockEntity.OUTPUTS;
import static dev.execant.torsion.foundry.FoundryBlockEntity.PATTERN;
import static dev.execant.torsion.foundry.FoundryBlockEntity.SIZE;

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

public final class FoundryMenu extends AbstractContainerMenu {
    public static final int KEEP_LAST_BUTTON = 0;
    /** Button {@code LOCK_BUTTONS + slot} toggles that slot's lock. */
    public static final int LOCK_BUTTONS = 1;

    private final Container container;
    private final ContainerData data;
    private final @Nullable FoundryBlockEntity be;

    public FoundryMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(FoundryBlockEntity.DATA_COUNT), null);
    }

    FoundryMenu(int id, Inventory inv, FoundryBlockEntity be, ContainerData data) {
        this(id, inv, be, data, be);
    }

    private FoundryMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable FoundryBlockEntity be) {
        super(TorsionMenus.FOUNDRY.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, FoundryBlockEntity.DATA_COUNT);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                addSlot(new Slot(container, r * 3 + c, 34 + c * 18, 17 + r * 18));
            }
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new Slot(container, ADDITIVES + i, 8, 17 + i * 18));
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new Product(container, OUTPUTS + i, 120, 17 + i * 18));
        }
        addSlot(new PatternSlot(container, PATTERN, 96, 53, CraftingPattern.Mode.FOUNDRY));
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int temperature() {
        return data.get(0);
    }

    public int progress() {
        return data.get(1);
    }

    public int duration() {
        return data.get(2);
    }

    public boolean keepLast() {
        return data.get(3) != 0;
    }

    public boolean isLocked(int slot) {
        return (data.get(4) & 1 << slot) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null) {
            return id >= KEEP_LAST_BUTTON && id < LOCK_BUTTONS + OUTPUTS;
        }
        if (id == KEEP_LAST_BUTTON) {
            be.toggleKeepLast();
        } else if (id >= LOCK_BUTTONS && id < LOCK_BUTTONS + OUTPUTS) {
            be.toggleLock(id - LOCK_BUTTONS);
        } else {
            return false;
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
        if (index < SIZE) {
            if (!moveItemStackTo(stack, SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveIntoMachine(stack)) {
            boolean fromHotbar = index >= slots.size() - 9;
            int from = fromHotbar ? SIZE : slots.size() - 9;
            int to = fromHotbar ? slots.size() - 9 : slots.size();
            if (!moveItemStackTo(stack, from, to, false)) {
                return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return before;
    }

    /** Shift-clicked stacks follow the same routing as hoppers. */
    private boolean moveIntoMachine(ItemStack stack) {
        if (be == null) {
            return false;
        }
        if (PatternSlot.fits(stack, CraftingPattern.Mode.FOUNDRY)
                && moveItemStackTo(stack, PATTERN, PATTERN + 1, false)) {
            return true;
        }
        boolean moved = false;
        for (int i = ADDITIVES; i < OUTPUTS && !stack.isEmpty(); i++) {
            moved |= be.canPlaceItem(i, stack) && moveItemStackTo(stack, i, i + 1, false);
        }
        for (int i = 0; i < ADDITIVES && !stack.isEmpty(); i++) {
            moved |= be.canPlaceItem(i, stack) && moveItemStackTo(stack, i, i + 1, false);
        }
        return moved;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    private final class Product extends Slot {
        Product(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (be != null && player.level() instanceof ServerLevel level) {
                be.releaseExperience(level, player.position());
            }
            super.onTake(player, stack);
        }
    }
}
