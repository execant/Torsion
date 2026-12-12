/*
 * Splitter screen's server side: chooses how torque is shared
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Button i selects {@link SplitterBlockEntity#RATIOS}[i]. */
public final class SplitterMenu extends AbstractContainerMenu {
    private final @Nullable SplitterBlockEntity be;
    private final ContainerData data;

    public SplitterMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(1));
    }

    SplitterMenu(int id, @Nullable SplitterBlockEntity be, ContainerData data) {
        super(TorsionMenus.SPLITTER.get(), id);
        checkContainerDataCount(data, 1);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    public int ratio() {
        return data.get(0);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= SplitterBlockEntity.RATIOS.length) {
            return false;
        }
        if (be != null) {
            be.setRatio(SplitterBlockEntity.RATIOS[id]);
        }
        return true;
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
