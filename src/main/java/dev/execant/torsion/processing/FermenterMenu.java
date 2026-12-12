/*
 * Fermenter screen's server side: culture, feed, output and the gauges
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
import net.minecraft.world.item.Items;

public final class FermenterMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 44;
    public static final int CULTURE_Y = 17;
    public static final int FEED_Y = 53;
    public static final int OUTPUT_X = 104;
    public static final int OUTPUT_Y = 35;

    private final Container container;
    private final ContainerData data;

    public FermenterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(3), new SimpleContainerData(FermenterBlockEntity.DATA));
    }

    FermenterMenu(int id, Inventory inv, Container container, ContainerData data) {
        super(TorsionMenus.FERMENTER.get(), id);
        checkContainerSize(container, 3);
        checkContainerDataCount(data, FermenterBlockEntity.DATA);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, FermenterBlockEntity.CULTURE, INPUT_X, CULTURE_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.SUGAR) || stack.is(TorsionItems.YEAST.get());
            }
        });
        addSlot(new Slot(container, FermenterBlockEntity.FEED, INPUT_X, FEED_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.DIRT) || FermenterBlockEntity.sludge(stack) > 0;
            }
        });
        addSlot(new Slot(container, FermenterBlockEntity.OUTPUT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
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
        boolean moved;
        if (index <= FermenterBlockEntity.OUTPUT) {
            moved = moveItemStackTo(stack, 3, slots.size(), true);
        } else {
            moved = false;
            for (int i = FermenterBlockEntity.CULTURE; i <= FermenterBlockEntity.FEED && !moved; i++) {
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
