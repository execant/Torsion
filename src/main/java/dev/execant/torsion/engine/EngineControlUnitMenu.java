/*
 * Engine control unit screen's server side: the five settings and the
 * redstone switch
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Buttons 0 to 4 pick a setting; button 5 switches redstone control. */
public final class EngineControlUnitMenu extends AbstractContainerMenu {
    public static final int REDSTONE_BUTTON = 5;

    private final @Nullable EngineControlUnitBlockEntity be;
    private final ContainerData data;

    public EngineControlUnitMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(EngineControlUnitBlockEntity.DATA));
    }

    EngineControlUnitMenu(int id, @Nullable EngineControlUnitBlockEntity be, ContainerData data) {
        super(TorsionMenus.ENGINE_CONTROL_UNIT.get(), id);
        checkContainerDataCount(data, EngineControlUnitBlockEntity.DATA);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    public EngineControlUnitBlockEntity.Setting setting() {
        return EngineControlUnitBlockEntity.Setting.values()[data.get(EngineControlUnitBlockEntity.SETTING)];
    }

    public boolean redstone() {
        return data.get(EngineControlUnitBlockEntity.REDSTONE) != 0;
    }

    public int fuel() {
        return data.get(EngineControlUnitBlockEntity.FUEL);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        var settings = EngineControlUnitBlockEntity.Setting.values();
        if (id < 0 || id > REDSTONE_BUTTON) {
            return false;
        }
        if (be != null) {
            if (id == REDSTONE_BUTTON) {
                be.toggleRedstone();
            } else {
                be.select(settings[id]);
            }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved() && player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64;
    }
}
