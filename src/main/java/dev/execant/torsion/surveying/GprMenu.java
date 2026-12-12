/*
 * Ground-penetrating radar menu: where the GPR is, how far its slice
 * reaches and how far it has been moved; buttons move it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class GprMenu extends AbstractContainerMenu {
    public static final int FORWARD = 0;
    public static final int BACK = 1;
    public static final int CENTRE = 2;

    private final ContainerData data;
    private final @Nullable GprBlockEntity be;
    private final BlockPos pos;

    public GprMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readBlockPos(), new SimpleContainerData(3));
    }

    GprMenu(int id, Inventory inv, @Nullable GprBlockEntity be, BlockPos pos, ContainerData data) {
        super(TorsionMenus.GPR.get(), id);
        checkContainerDataCount(data, 3);
        this.data = data;
        this.be = be;
        this.pos = pos;
        addDataSlots(data);
    }

    public BlockPos pos() {
        return pos;
    }

    public int range() {
        return data.get(0);
    }

    public int offsetX() {
        return data.get(1);
    }

    public int offsetZ() {
        return data.get(2);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be == null || id < FORWARD || id > CENTRE) {
            return false;
        }
        be.shift(id == FORWARD ? 1 : id == BACK ? -1 : 0);
        return true;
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
