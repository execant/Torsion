/*
 * Extractor screen's server side: a column for each stage, the bonus
 * flakes and the water
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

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

public final class ExtractorMenu extends AbstractContainerMenu {
    /** Left edge of stage i's column is COLUMN_X + i * COLUMN_STEP. */
    public static final int COLUMN_X = 17;
    public static final int COLUMN_STEP = 32;
    public static final int INPUT_Y = 17;
    public static final int OUTPUT_Y = 53;
    public static final int BONUS_X = 148;
    public static final int BONUS_Y = 53;
    private static final int SLOTS = ExtractorBlockEntity.BONUS + 1;

    private final Container container;
    private final ContainerData data;

    public ExtractorMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SLOTS), new SimpleContainerData(ExtractorBlockEntity.DATA));
    }

    ExtractorMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.EXTRACTOR.get(), id);
        checkContainerSize(container, SLOTS);
        checkContainerDataCount(data, ExtractorBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < ExtractorBlockEntity.STAGES; i++) {
            int stage = i;
            addSlot(new Slot(container, i, COLUMN_X + i * COLUMN_STEP, INPUT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ExtractorBlockEntity.ore(stack, stage) != null;
                }
            });
        }
        for (int i = 0; i < ExtractorBlockEntity.STAGES; i++) {
            addSlot(new Taken(container, ExtractorBlockEntity.OUTPUTS + i, COLUMN_X + i * COLUMN_STEP, OUTPUT_Y));
        }
        addSlot(new Taken(container, ExtractorBlockEntity.BONUS, BONUS_X, BONUS_Y));
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    private static final class Taken extends Slot {
        Taken(Container container, int slot, int x, int y) {
            super(container, slot, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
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
        boolean moved = false;
        if (index < SLOTS) {
            moved = moveItemStackTo(stack, SLOTS, slots.size(), true);
        } else {
            for (int i = 0; i < ExtractorBlockEntity.STAGES && !moved; i++) {
                moved = slots.get(i).mayPlace(stack) && moveItemStackTo(stack, i, i + 1, false);
            }
        }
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
