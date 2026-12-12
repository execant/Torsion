/*
 * Engineering bench menu
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.bench;

import static dev.execant.torsion.bench.BenchBlockEntity.PATTERN;
import static dev.execant.torsion.bench.BenchBlockEntity.SIZE;
import static dev.execant.torsion.bench.BenchBlockEntity.TRAY;

import java.util.ArrayList;
import java.util.List;

import dev.execant.torsion.registry.TorsionMenus;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.tool.PatternSlot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class BenchMenu extends AbstractContainerMenu {
    public static final int TAKE_APART_BUTTON = 0;
    /** Menu index of the result preview, after the grid, the tray and the pattern. */
    public static final int RESULT = SIZE;

    private final Container container;
    private final Container result = new SimpleContainer(1);
    private final @Nullable BenchBlockEntity be;
    private final List<ItemStack> seen = new ArrayList<>();

    public BenchMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), null);
    }

    BenchMenu(int id, Inventory inv, BenchBlockEntity be) {
        this(id, inv, be, be);
    }

    private BenchMenu(int id, Inventory inv, Container container, @Nullable BenchBlockEntity be) {
        super(TorsionMenus.ENGINEERING_BENCH.get(), id);
        checkContainerSize(container, SIZE);
        this.container = container;
        this.be = be;
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                addSlot(new Slot(container, r * 3 + c, 8 + c * 18, 17 + r * 18));
            }
        }
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) {
                addSlot(new Tray(container, TRAY + r * 3 + c, 116 + c * 18, 17 + r * 18));
            }
        }
        addSlot(new PatternSlot(container, PATTERN, 90, 16, CraftingPattern.Mode.BENCH));
        addSlot(new Result(result, 0, 90, 35));
        addStandardInventorySlots(inv, 8, 84);
    }

    @Override
    public void broadcastChanges() {
        if (be != null && gridChanged()) {
            refresh();
        }
        super.broadcastChanges();
    }

    private boolean gridChanged() {
        boolean changed = seen.isEmpty();
        for (int i = 0; i < TRAY && !changed; i++) {
            changed = !ItemStack.matches(seen.get(i), container.getItem(i));
        }
        return changed;
    }

    private void refresh() {
        seen.clear();
        for (int i = 0; i < TRAY; i++) {
            seen.add(container.getItem(i).copy());
        }
        if (be.getLevel() instanceof ServerLevel level) {
            result.setItem(0, be.result(level));
        }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != TAKE_APART_BUTTON) {
            return false;
        }
        if (be != null && player.level() instanceof ServerLevel level) {
            be.takeApart(level);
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
        int playerStart = RESULT + 1;
        if (index <= RESULT) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            if (index == RESULT && !stack.isEmpty()) {
                /* The craft happens whole: what did not fit goes back or drops */
                player.getInventory().placeItemBackInInventory(stack.split(stack.getCount()));
            }
        } else if (!(PatternSlot.fits(stack, CraftingPattern.Mode.BENCH)
                && moveItemStackTo(stack, PATTERN, PATTERN + 1, false)) && !moveItemStackTo(stack, 0, TRAY, false)) {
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
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != result && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    private static final class Tray extends Slot {
        Tray(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }

    /** Shows what the grid makes; taking it crafts. */
    private final class Result extends Slot {
        Result(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public void onTake(Player player, ItemStack stack) {
            if (be != null && player.level() instanceof ServerLevel level) {
                be.craft(level);
                stack.onCraftedBy(player, stack.getCount());
                refresh();
            }
            super.onTake(player, stack);
        }
    }
}
