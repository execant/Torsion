/*
 * Obsidian maker screen's server side: nine slots of what it makes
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

public final class ObsidianMakerMenu extends AbstractContainerMenu {
    public static final int GRID_X = 62;
    public static final int GRID_Y = 17;

    private final Container container;
    private final ContainerData data;

    public ObsidianMakerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(ObsidianMakerBlockEntity.SLOTS),
                new SimpleContainerData(ObsidianMakerBlockEntity.DATA));
    }

    ObsidianMakerMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.OBSIDIAN_MAKER.get(), id);
        checkContainerSize(container, ObsidianMakerBlockEntity.SLOTS);
        checkContainerDataCount(data, ObsidianMakerBlockEntity.DATA);
        this.container = container;
        this.data = data;
        for (int i = 0; i < ObsidianMakerBlockEntity.SLOTS; i++) {
            addSlot(new Slot(container, i, GRID_X + i % 3 * 18, GRID_Y + i / 3 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addStandardInventorySlots(inv, 8, 84);
        addDataSlots(data);
    }

    public int get(int i) {
        return data.get(i);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index >= ObsidianMakerBlockEntity.SLOTS || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (!moveItemStackTo(stack, ObsidianMakerBlockEntity.SLOTS, slots.size(), true)) {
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
