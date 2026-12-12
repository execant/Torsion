/*
 * Sonic weapon menu: the volume it is set to, and the loudest its
 * torque allows
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

public final class SonicWeaponMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int DECIBELS_VALUE = 0;

    private final ContainerData data;
    private final @Nullable SonicWeaponBlockEntity be;

    public SonicWeaponMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainerData(SonicWeaponBlockEntity.DATA));
    }

    SonicWeaponMenu(int id, Inventory inv, @Nullable SonicWeaponBlockEntity be, ContainerData data) {
        super(TorsionMenus.SONIC_WEAPON.get(), id);
        checkContainerDataCount(data, SonicWeaponBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addDataSlots(data);
    }

    public int decibels() {
        return data.get(SonicWeaponBlockEntity.DECIBELS);
    }

    public int loudest() {
        return data.get(SonicWeaponBlockEntity.LOUDEST);
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null && index == DECIBELS_VALUE && value >= 0 && value <= SonicWeaponBlockEntity.MAX_DECIBELS) {
            be.setDecibels(value);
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
