/*
 * Sorting machine: sends each item from the inventory above it, or lying
 * on top of it, out of the side its filter names, or down
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import java.util.List;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class SortingBlockEntity extends DriveBlockEntity implements MenuProvider {
    static final long MIN_POWER = 1024;
    /** Filter slots for each of the three sides it sorts to. */
    public static final int ROW = 9;

    /* Ghost items naming what goes where: row 0 to the left of the shaft, 1 opposite it, 2 to its right */
    private final SimpleContainer filters = new SimpleContainer(3 * ROW) {
        @Override
        public void setChanged() {
            super.setChanged();
            SortingBlockEntity.this.setChanged();
        }
    };

    public SortingBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SORTING.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(SortingBlock.FACING);
    }

    /** The side filter row {@code row} sends to. */
    public static Direction side(Direction facing, int row) {
        return switch (row) {
            case 0 -> facing.getCounterClockWise();
            case 1 -> facing.getOpposite();
            default -> facing.getClockWise();
        };
    }

    /** Sets filter {@code slot} to one of {@code stack}, or clears it; an item names one slot at most. */
    public boolean setFilter(int slot, ItemStack stack) {
        for (int i = 0; i < filters.getContainerSize(); i++) {
            if (!stack.isEmpty() && i != slot && ItemStack.isSameItem(filters.getItem(i), stack)) {
                return false;
            }
        }
        filters.setItem(slot, stack.copyWithCount(1));
        return true;
    }

    public ItemStack filter(int slot) {
        return filters.getItem(slot);
    }

    Direction sideFor(ItemStack stack) {
        for (int i = 0; i < filters.getContainerSize(); i++) {
            if (ItemStack.isSameItem(filters.getItem(i), stack)) {
                return side(facing(), i / ROW);
            }
        }
        return Direction.DOWN;
    }

    /* Items a tick from each stack, by how many times the least power it has */
    static int perTick(long power) {
        long n = power / MIN_POWER;
        return n >= 16 ? 64 : n >= 12 ? 32 : n >= 8 ? 16 : n >= 4 ? 4 : n >= 2 ? 2 : 1;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        int n = perTick(in.power());
        ResourceHandler<ItemResource> above = level.getCapability(Capabilities.Item.BLOCK, worldPosition.above(),
                Direction.DOWN);
        if (above != null) {
            for (int i = 0; i < above.size(); i++) {
                sortSlot(level, above, i, n);
            }
            return;
        }
        AABB top = new AABB(worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(),
                worldPosition.getX() + 1, worldPosition.getY() + 1.25, worldPosition.getZ() + 1);
        List<ItemEntity> lying = level.getEntitiesOfClass(ItemEntity.class, top, ItemEntity::isAlive);
        for (ItemEntity e : lying) {
            ItemStack s = e.getItem().copy();
            for (int k = 0; k < n && !s.isEmpty(); k++) {
                send(level, s.split(1));
            }
            if (s.isEmpty()) {
                e.discard();
            } else {
                e.setItem(s);
            }
        }
    }

    private void sortSlot(ServerLevel level, ResourceHandler<ItemResource> from, int slot, int n) {
        ItemResource r = from.getResource(slot);
        for (int k = 0; k < n && !r.isEmpty(); k++) {
            try (Transaction tx = Transaction.openRoot()) {
                if (from.extract(slot, r, 1, tx) == 0) {
                    return;
                }
                tx.commit();
            }
            send(level, r.toStack());
        }
    }

    /* Into the inventory on its side, else thrown out that way */
    private void send(ServerLevel level, ItemStack one) {
        Direction d = sideFor(one);
        ResourceHandler<ItemResource> to = level.getCapability(Capabilities.Item.BLOCK, worldPosition.relative(d),
                d.getOpposite());
        if (to != null) {
            try (Transaction tx = Transaction.openRoot()) {
                if (to.insert(ItemResource.of(one), 1, tx) == 1) {
                    tx.commit();
                    return;
                }
            }
        }
        Vec3 at = Vec3.atCenterOf(worldPosition).add(d.getStepX() * 0.75, d.getStepY() * 0.75, d.getStepZ() * 0.75);
        ItemEntity e = new ItemEntity(level, at.x, at.y, at.z, one);
        e.setDeltaMovement(d.getStepX() * 0.1, d.getStepY() * 0.1, d.getStepZ() * 0.1);
        level.addFreshEntity(e);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SortingMenu(id, inv, filters, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, filters.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        filters.clearContent();
        ContainerHelper.loadAllItems(in, filters.getItems());
    }
}
