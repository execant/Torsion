/*
 * Distribution clutch screen's server side: side switches, torque requests
 * and the control mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Buttons 0-3 switch the side with that 2D data value, button 4 the control
 * mode; value i is the torque requested on the side with 2D data value i.
 */
public final class DistributionClutchMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int MODE_BUTTON = 4;

    private final @Nullable DistributionClutchBlockEntity be;
    private final ContainerData data;

    public DistributionClutchMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(DistributionClutchBlockEntity.VALUES * 2));
    }

    DistributionClutchMenu(int id, @Nullable DistributionClutchBlockEntity be, ContainerData data) {
        super(TorsionMenus.DISTRIBUTION_CLUTCH.get(), id);
        checkContainerDataCount(data, DistributionClutchBlockEntity.VALUES * 2);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    private int get(int i) {
        return (data.get(2 * i + 1) & 0xFFFF) << 16 | data.get(2 * i) & 0xFFFF;
    }

    public boolean enabled(Direction side) {
        return (get(DistributionClutchBlockEntity.MASK) & 1 << side.get2DDataValue()) != 0;
    }

    public boolean redstone() {
        return get(DistributionClutchBlockEntity.REDSTONE) != 0;
    }

    public Direction inFace() {
        return Direction.from2DDataValue(get(DistributionClutchBlockEntity.INPUT_FACE));
    }

    public int request(Direction side) {
        return get(DistributionClutchBlockEntity.REQUESTS + side.get2DDataValue());
    }

    public int inputTorque() {
        return get(DistributionClutchBlockEntity.IN_TORQUE);
    }

    public int inputSpeed() {
        return get(DistributionClutchBlockEntity.IN_SPEED);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id > MODE_BUTTON) {
            return false;
        }
        if (be != null) {
            if (id == MODE_BUTTON) {
                be.toggleRedstone();
            } else {
                be.toggle(Direction.from2DDataValue(id));
            }
        }
        return true;
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null && index >= 0 && index < 4 && value >= 0) {
            be.setRequest(Direction.from2DDataValue(index), value);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved()
                && player.distanceToSqr(Vec3.atCenterOf(be.getBlockPos())) <= 64;
    }
}
