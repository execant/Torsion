/*
 * Bevel gear screen's server side: picks the input side, then an output
 * side that turns from it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class BevelGearMenu extends AbstractContainerMenu {
    /** Buttons 0 to 5 pick the input side, 6 to 11 the output, by direction ordinal. */
    public static final int OUTPUTS = 6;

    private final @Nullable BevelGearBlockEntity be;
    private final ContainerData data;

    public BevelGearMenu(int id, Inventory inv) {
        this(id, null, new SimpleContainerData(BevelGearBlockEntity.DATA));
    }

    BevelGearMenu(int id, @Nullable BevelGearBlockEntity be, ContainerData data) {
        super(TorsionMenus.BEVEL_GEARS.get(), id);
        checkContainerDataCount(data, BevelGearBlockEntity.DATA);
        this.be = be;
        this.data = data;
        addDataSlots(data);
    }

    public Direction input() {
        return Direction.from3DDataValue(data.get(BevelGearBlockEntity.INPUT));
    }

    public Direction output() {
        return Direction.from3DDataValue(data.get(BevelGearBlockEntity.OUTPUT));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= 2 * OUTPUTS) {
            return false;
        }
        if (be != null) {
            be.choose(Direction.from3DDataValue(id % OUTPUTS), id >= OUTPUTS);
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
