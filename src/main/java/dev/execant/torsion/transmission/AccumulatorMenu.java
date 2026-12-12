/*
 * Spring accumulator screen's server side: stored energy and the torque
 * and speed it lets out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Value 0 sets the release torque, value 1 the release speed. */
public final class AccumulatorMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int TORQUE_VALUE = 0;
    public static final int SPEED_VALUE = 1;

    private final @Nullable AccumulatorBlockEntity be;
    private final ContainerData data;

    public AccumulatorMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(AccumulatorBlockEntity.DATA));
    }

    AccumulatorMenu(int id, @Nullable AccumulatorBlockEntity be, ContainerData data) {
        super(TorsionMenus.ACCUMULATOR.get(), id);
        checkContainerDataCount(data, AccumulatorBlockEntity.DATA);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    private int get(int i) {
        return (data.get(i + 1) & 0xFFFF) << 16 | data.get(i) & 0xFFFF;
    }

    /** Stored energy in joules. */
    public long joules() {
        long e = 0;
        for (int i = 3; i >= 0; i--) {
            e = e << 16 | data.get(AccumulatorBlockEntity.ENERGY + i) & 0xFFFF;
        }
        return e / 20;
    }

    public int minTorque() {
        return get(AccumulatorBlockEntity.MIN_TORQUE);
    }

    public int minPower() {
        return get(AccumulatorBlockEntity.MIN_POWER);
    }

    public int torqueCap() {
        return get(AccumulatorBlockEntity.TORQUE_CAP);
    }

    public int releaseTorque() {
        return get(AccumulatorBlockEntity.RELEASE_TORQUE);
    }

    public int releaseSpeed() {
        return get(AccumulatorBlockEntity.RELEASE_SPEED);
    }

    public int emissionCap() {
        return get(AccumulatorBlockEntity.EMISSION_CAP);
    }

    @Override
    public void setValue(int index, int value) {
        if (be == null || value < 0) {
            return;
        }
        if (index == TORQUE_VALUE) {
            be.setRelease(value, be.releaseSpeed());
        } else if (index == SPEED_VALUE) {
            be.setRelease(be.releaseTorque(), value);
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
