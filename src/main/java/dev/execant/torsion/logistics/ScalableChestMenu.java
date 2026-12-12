/*
 * Scalable chest menu: one page of 54 slots at a time, and as many pages
 * as its power gives it room for
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ScalableChestMenu extends AbstractContainerMenu {
    public static final int PREVIOUS_BUTTON = 0;
    public static final int NEXT_BUTTON = 1;
    public static final int INVENTORY_Y = 140;

    public static final int PAGE_SLOTS = ScalableChestBlockEntity.PAGE;
    private static final int PAGE = PAGE_SLOTS;
    private static final int SLOTS = 0;
    private static final int PAGE_INDEX = 1;

    private final Container view;
    private final ContainerData data;
    private final @Nullable ScalableChestBlockEntity be;
    private int page;

    public ScalableChestMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(PAGE), new SimpleContainerData(2), null);
    }

    ScalableChestMenu(int id, Inventory inv, ScalableChestBlockEntity be) {
        this(id, inv, null, null, be);
    }

    private ScalableChestMenu(int id, Inventory inv, @Nullable Container client, @Nullable ContainerData clientData,
            @Nullable ScalableChestBlockEntity be) {
        super(TorsionMenus.SCALABLE_CHEST.get(), id);
        this.be = be;
        this.view = be != null ? new View(be) : client;
        this.data = be != null ? new ContainerData() {
            @Override
            public int get(int i) {
                return i == SLOTS ? be.slots() : page;
            }

            @Override
            public void set(int i, int value) {
            }

            @Override
            public int getCount() {
                return 2;
            }
        } : clientData;
        view.startOpen(inv.player);
        for (int i = 0; i < PAGE; i++) {
            int n = i;
            addSlot(new Slot(view, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override
                public boolean isActive() {
                    return page() * PAGE + n < slots();
                }

                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isActive();
                }
            });
        }
        addStandardInventorySlots(inv, 8, INVENTORY_Y);
        addDataSlots(data);
    }

    public int slots() {
        return data.get(SLOTS);
    }

    public int page() {
        return data.get(PAGE_INDEX);
    }

    public int pages() {
        return Math.max(1, (slots() + PAGE - 1) / PAGE);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        int to = id == PREVIOUS_BUTTON ? page - 1 : id == NEXT_BUTTON ? page + 1 : -1;
        if (to < 0 || to >= pages()) {
            return false;
        }
        page = to;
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
        boolean moved = index < PAGE ? moveItemStackTo(stack, PAGE, slots.size(), true)
                : moveItemStackTo(stack, 0, PAGE, false);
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
    public void removed(Player player) {
        super.removed(player);
        view.stopOpen(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return view.stillValid(player);
    }

    /* The page of the chest this menu shows, moved along as the page turns */
    private final class View implements Container {
        private final ScalableChestBlockEntity chest;

        View(ScalableChestBlockEntity chest) {
            this.chest = chest;
        }

        private int at(int i) {
            return page * PAGE + i;
        }

        @Override
        public int getContainerSize() {
            return PAGE;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < PAGE; i++) {
                if (!getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int i) {
            return chest.getItem(at(i));
        }

        @Override
        public ItemStack removeItem(int i, int count) {
            return chest.removeItem(at(i), count);
        }

        @Override
        public ItemStack removeItemNoUpdate(int i) {
            return chest.removeItemNoUpdate(at(i));
        }

        @Override
        public void setItem(int i, ItemStack stack) {
            chest.setItem(at(i), stack);
        }

        @Override
        public void setChanged() {
            chest.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return chest.stillValid(player);
        }

        @Override
        public void startOpen(ContainerUser user) {
            chest.startOpen(user);
        }

        @Override
        public void stopOpen(ContainerUser user) {
            chest.stopOpen(user);
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < PAGE; i++) {
                setItem(i, ItemStack.EMPTY);
            }
        }
    }
}
