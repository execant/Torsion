/*
 * Aggregator screen's server side: its water, temperature and rate
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class AggregatorMenu extends AbstractContainerMenu {
    private final @Nullable AggregatorBlockEntity be;
    private final ContainerData data;

    public AggregatorMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(AggregatorBlockEntity.DATA));
    }

    AggregatorMenu(int id, @Nullable AggregatorBlockEntity be, ContainerData data) {
        super(TorsionMenus.AGGREGATOR.get(), id);
        checkContainerDataCount(data, AggregatorBlockEntity.DATA);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    public int get(int i) {
        return data.get(i);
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
