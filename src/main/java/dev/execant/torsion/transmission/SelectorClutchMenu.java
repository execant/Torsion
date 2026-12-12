/*
 * Selector clutch screen's server side: the face for each redstone level
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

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

/** Button i steps the face for redstone level i. */
public final class SelectorClutchMenu extends AbstractContainerMenu {
    private final @Nullable SelectorClutchBlockEntity be;
    private final ContainerData data;

    public SelectorClutchMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(SelectorClutchBlockEntity.LEVELS));
    }

    SelectorClutchMenu(int id, @Nullable SelectorClutchBlockEntity be, ContainerData data) {
        super(TorsionMenus.SELECTOR_CLUTCH.get(), id);
        checkContainerDataCount(data, SelectorClutchBlockEntity.LEVELS);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    public Direction side(int level) {
        return Direction.from3DDataValue(data.get(level));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= SelectorClutchBlockEntity.LEVELS) {
            return false;
        }
        if (be != null) {
            be.cycle(id);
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
