/*
 * Player detector menu: the range asked for, the range and reaction
 * time its drive gives, and whether it sees anyone
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.network.ValueMenu;
import dev.execant.torsion.registry.TorsionMenus;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/** Value 0 sets the range asked for. */
public final class PlayerDetectorMenu extends AbstractContainerMenu implements ValueMenu {
    public static final int RANGE_VALUE = 0;

    private final ContainerData data;
    private final @Nullable PlayerDetectorBlockEntity be;

    public PlayerDetectorMenu(int id, Inventory inv) {
        this(id, inv, null, new SimpleContainerData(PlayerDetectorBlockEntity.DATA));
    }

    PlayerDetectorMenu(int id, Inventory inv, @Nullable PlayerDetectorBlockEntity be, ContainerData data) {
        super(TorsionMenus.PLAYER_DETECTOR.get(), id);
        checkContainerDataCount(data, PlayerDetectorBlockEntity.DATA);
        this.data = data;
        this.be = be;
        addDataSlots(data);
    }

    public int set() {
        return data.get(PlayerDetectorBlockEntity.SET);
    }

    public int range() {
        return data.get(PlayerDetectorBlockEntity.RANGE);
    }

    public int reaction() {
        return data.get(PlayerDetectorBlockEntity.REACTION);
    }

    public boolean active() {
        return data.get(PlayerDetectorBlockEntity.ACTIVE) != 0;
    }

    @Override
    public void setValue(int index, int value) {
        if (be != null && index == RANGE_VALUE && value >= 0 && value <= PlayerDetectorBlockEntity.MAX_RANGE) {
            be.setRange(value);
        }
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
