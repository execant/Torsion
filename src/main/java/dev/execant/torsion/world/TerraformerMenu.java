/*
 * Terraformer menu: its seed stock, the biome under it, the one it is
 * set to make, and how much is left to change
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

public final class TerraformerMenu extends AbstractContainerMenu {
    public static final int HEIGHT = 240;
    public static final int SLOTS_Y = 90;
    private static final int SIZE = TerraformerBlockEntity.SIZE;

    private final Container container;
    private final ContainerData data;
    private final @Nullable TerraformerBlockEntity be;

    public TerraformerMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(SIZE), new SimpleContainerData(TerraformerBlockEntity.DATA), null);
    }

    TerraformerMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable TerraformerBlockEntity be) {
        super(TorsionMenus.TERRAFORMER.get(), id);
        checkContainerSize(container, SIZE);
        checkContainerDataCount(data, TerraformerBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        for (int i = 0; i < SIZE; i++) {
            addSlot(new Slot(container, i, 8 + i % 9 * 18, SLOTS_Y + i / 9 * 18));
        }
        addStandardInventorySlots(inv, 8, HEIGHT - 82);
        addDataSlots(data);
    }

    private static @Nullable ResourceKey<Biome> biome(int i) {
        return i >= 0 && i < Terraforms.BIOMES.size() ? Terraforms.BIOMES.get(i) : null;
    }

    /** The biome under it, or null for one it cannot change. */
    public @Nullable ResourceKey<Biome> central() {
        return biome(data.get(TerraformerBlockEntity.CENTRAL));
    }

    public @Nullable ResourceKey<Biome> target() {
        return biome(data.get(TerraformerBlockEntity.TARGET));
    }

    public int water() {
        return data.get(TerraformerBlockEntity.WATER);
    }

    public boolean signal() {
        return data.get(TerraformerBlockEntity.SIGNAL) != 0;
    }

    public int left() {
        return data.get(TerraformerBlockEntity.LEFT);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ResourceKey<Biome> to = biome(id);
        if (to == null) {
            return false;
        }
        if (be != null) {
            be.aim(to);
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
        boolean moved = index < SIZE ? moveItemStackTo(stack, SIZE, slots.size(), true)
                : moveItemStackTo(stack, 0, SIZE, false);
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
