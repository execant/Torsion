/*
 * Mob radar menu: where the radar is and how far it reaches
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

public final class MobRadarMenu extends AbstractContainerMenu {
    private final ContainerData data;
    private final @Nullable MobRadarBlockEntity be;
    private final BlockPos pos;

    public MobRadarMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, null, buf.readBlockPos(), new SimpleContainerData(1));
    }

    MobRadarMenu(int id, Inventory inv, @Nullable MobRadarBlockEntity be, BlockPos pos, ContainerData data) {
        super(TorsionMenus.MOB_RADAR.get(), id);
        checkContainerDataCount(data, 1);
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

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || Container.stillValidBlockEntity(be, player);
    }
}
