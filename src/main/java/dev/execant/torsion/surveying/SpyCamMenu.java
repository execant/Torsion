/*
 * Spy camera menu: where the camera is; it stays open while the player
 * stands by the screen that called it and the camera runs
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SpyCamMenu extends AbstractContainerMenu {
    /* The reach of a player's hand, squared */
    private static final double REACH = 64;

    private final BlockPos pos;
    private final @Nullable SpyCamBlockEntity be;
    private final BlockPos screen;

    public SpyCamMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        super(TorsionMenus.SPY_CAM.get(), id);
        this.be = null;
        this.pos = buf.readBlockPos();
        this.screen = pos;
    }

    SpyCamMenu(int id, Inventory inv, SpyCamBlockEntity be, BlockPos screen) {
        super(TorsionMenus.SPY_CAM.get(), id);
        this.be = be;
        this.pos = be.getBlockPos();
        this.screen = screen;
    }

    /** Where the camera is. */
    public BlockPos pos() {
        return pos;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return be == null || !be.isRemoved() && be.on()
                && player.distanceToSqr(Vec3.atCenterOf(screen)) <= REACH;
    }
}
