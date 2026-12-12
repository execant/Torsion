/*
 * Particle emitter menu: its coil, which particle it puffs, and whether
 * it waits for a redstone signal
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.SpringBlockEntity;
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

public final class ParticleEmitterMenu extends AbstractContainerMenu {
    public static final int HEIGHT = 184;

    private final Container container;
    private final ContainerData data;
    private final @Nullable ParticleEmitterBlockEntity be;

    public ParticleEmitterMenu(int id, Inventory inv) {
        this(id, inv, new SimpleContainer(1), new SimpleContainerData(ParticleEmitterBlockEntity.DATA), null);
    }

    ParticleEmitterMenu(int id, Inventory inv, Container container, ContainerData data,
            @Nullable ParticleEmitterBlockEntity be) {
        super(TorsionMenus.PARTICLE_EMITTER.get(), id);
        checkContainerSize(container, 1);
        checkContainerDataCount(data, ParticleEmitterBlockEntity.DATA);
        this.container = container;
        this.data = data;
        this.be = be;
        addSlot(new Slot(container, 0, 152, 63) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SpringBlockEntity.coil(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        addStandardInventorySlots(inv, 8, HEIGHT - 82);
        addDataSlots(data);
    }

    public int type() {
        return data.get(ParticleEmitterBlockEntity.TYPE);
    }

    public boolean redstone() {
        return data.get(ParticleEmitterBlockEntity.SIGNAL) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > ParticleEmitterBlockEntity.REDSTONE) {
            return false;
        }
        if (be != null) {
            be.press(id);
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
        boolean moved = index == 0 ? moveItemStackTo(stack, 1, slots.size(), true)
                : SpringBlockEntity.coil(stack) && moveItemStackTo(stack, 0, 1, false);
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
