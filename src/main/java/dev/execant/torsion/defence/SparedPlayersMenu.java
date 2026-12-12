/*
 * List of the players a turret spares, as its placer sees it through the
 * cannon key: button n lets the n-th of them off the list
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SparedPlayersMenu extends AbstractContainerMenu {
    private final @Nullable TurretBlockEntity be;
    private final List<String> names;

    public SparedPlayersMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        super(TorsionMenus.SPARED_PLAYERS.get(), id);
        be = null;
        names = buf.readList(FriendlyByteBuf::readUtf);
    }

    /** On the server, over {@code be}'s list. */
    public SparedPlayersMenu(int id, TurretBlockEntity be) {
        super(TorsionMenus.SPARED_PLAYERS.get(), id);
        this.be = be;
        names = new ArrayList<>(be.sparedNames());
    }

    /** The names listed, in the turret's order; the screen drops one as it asks the server to. */
    public List<String> names() {
        return names;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= names.size()) {
            return false;
        }
        names.remove(id);
        if (be != null) {
            be.forgive(id);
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
