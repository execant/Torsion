/*
 * Container behaviour for block entities that keep their items in a list
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Implement on a block entity: hoppers and menus then see its items. Sided
 * access defaults to every slot from every face; machines narrow it.
 */
public interface MachineContainer extends WorldlyContainer {
    NonNullList<ItemStack> items();

    @Override
    default int getContainerSize() {
        return items().size();
    }

    @Override
    default boolean isEmpty() {
        return items().stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    default ItemStack getItem(int slot) {
        return items().get(slot);
    }

    @Override
    default ItemStack removeItem(int slot, int count) {
        ItemStack out = ContainerHelper.removeItem(items(), slot, count);
        if (!out.isEmpty()) {
            setChanged();
        }
        return out;
    }

    @Override
    default ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items(), slot);
    }

    @Override
    default void setItem(int slot, ItemStack stack) {
        items().set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    default void clearContent() {
        items().clear();
    }

    @Override
    default boolean stillValid(Player player) {
        return this instanceof BlockEntity be && Container.stillValidBlockEntity(be, player);
    }
}
