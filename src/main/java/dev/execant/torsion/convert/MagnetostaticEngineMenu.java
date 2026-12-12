/*
 * Magnetostatic engine screen's server side: speed up and down, and the
 * redstone mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.convert;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.convert.MagnetostaticEngineBlockEntity.Mode;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class MagnetostaticEngineMenu extends AbstractContainerMenu {
    public static final int SLOWER = 0;
    public static final int FASTER = 1;
    public static final int MODE = 2;

    private final @Nullable MagnetostaticEngineBlockEntity be;
    private final ContainerData data;

    public MagnetostaticEngineMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(MagnetostaticEngineBlockEntity.DATA));
    }

    MagnetostaticEngineMenu(int id, @Nullable MagnetostaticEngineBlockEntity be, ContainerData data) {
        super(TorsionMenus.MAGNETOSTATIC_ENGINE.get(), id);
        checkContainerDataCount(data, MagnetostaticEngineBlockEntity.DATA);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    public int energy() {
        return data.get(MagnetostaticEngineBlockEntity.ENERGY_LOW) & 0xFFFF
                | data.get(MagnetostaticEngineBlockEntity.ENERGY_HIGH) << 16;
    }

    public int tier() {
        return data.get(MagnetostaticEngineBlockEntity.TIER);
    }

    /** Speed setting, -1 for stopped. */
    public int speed() {
        return data.get(MagnetostaticEngineBlockEntity.SPEED);
    }

    /** Coolant held, in tens of mB. */
    public int coolant() {
        return data.get(MagnetostaticEngineBlockEntity.COOLANT);
    }

    public int temperature() {
        return data.get(MagnetostaticEngineBlockEntity.TEMPERATURE);
    }

    public Mode mode() {
        return Mode.values()[data.get(MagnetostaticEngineBlockEntity.MODE)];
    }

    public boolean efficient() {
        return data.get(MagnetostaticEngineBlockEntity.EFFICIENT) != 0;
    }

    public int gear() {
        return data.get(MagnetostaticEngineBlockEntity.GEAR);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < SLOWER || id > MODE) {
            return false;
        }
        if (be != null) {
            switch (id) {
                case SLOWER -> be.slower();
                case FASTER -> be.faster();
                default -> be.nextMode();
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
