/*
 * Spawner controller menu: the delay, its least, and the switch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Button 0 silences or wakes the spawner; value 0 sets the delay. */
public final class SpawnerControllerMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int TOGGLE_BUTTON = 0;
    public static final int DELAY_VALUE = 0;
    public static final int MAX_DELAY = 9999;

    private final ContainerData data;
    private final @Nullable SpawnerControllerBlockEntity be;

    public SpawnerControllerMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainerData(SpawnerControllerBlockEntity.DATA));
    }

    SpawnerControllerMenu(int id, Inventory inv, @Nullable SpawnerControllerBlockEntity be, ContainerData data) {
        super(TorsionMenus.SPAWNER_CONTROLLER.get(), id);
        checkContainerDataCount(data, SpawnerControllerBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addDataSlots(data);
    }

    public int delay() {
        return data.get(SpawnerControllerBlockEntity.DELAY);
    }

    public int least() {
        return data.get(SpawnerControllerBlockEntity.LEAST);
    }

    public boolean disabled() {
        return data.get(SpawnerControllerBlockEntity.DISABLED) != 0;
    }

    public boolean powered() {
        return data.get(SpawnerControllerBlockEntity.POWERED) != 0;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id != TOGGLE_BUTTON) {
            return false;
        }
        if (be != null) {
            be.toggle();
        }
        return true;
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null && index == DELAY_VALUE && value >= 0 && value <= MAX_DELAY) {
            be.setDelay(value);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || Container.stillValidBlockEntity(be, player);
    }
}
