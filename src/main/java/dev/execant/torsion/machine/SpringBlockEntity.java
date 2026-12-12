/*
 * Base for machines that run off a tension coil, a turn of charge at a
 * time, so long as it has one left
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.power.Gauged;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public abstract class SpringBlockEntity extends BlockEntity implements MachineContainer, MenuProvider, Gauged {
    private static final int[] SLOTS = {0};

    private final NonNullList<ItemStack> items;
    private int unwound;

    protected SpringBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        this(type, pos, state, 1);
    }

    /** With {@code size} slots, the coil's first. */
    protected SpringBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int size) {
        super(type, pos, state);
        items = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    /** Ticks a plain coil runs on each turn of charge; stiffer coils last as many times longer. */
    protected abstract int discharge();

    protected abstract void tick(ServerLevel level);

    public static void serverTick(Level level, BlockPos pos, BlockState state, SpringBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    public static boolean coil(ItemStack stack) {
        return stack.getItem() instanceof TensionCoilItem;
    }

    /** Runs the coil down a tick; whether it had charge to run on. */
    protected boolean unwind() {
        ItemStack stack = items.getFirst();
        if (!(stack.getItem() instanceof TensionCoilItem coil) || TensionCoilItem.charge(stack) <= 0) {
            return false;
        }
        if (++unwound >= discharge() * coil.stiffness()) {
            unwound = 0;
            TensionCoilItem.setCharge(stack, TensionCoilItem.charge(stack) - 1);
        }
        setChanged();
        return true;
    }

    /** Ticks the coil runs on before it is spent. */
    public int life() {
        ItemStack stack = items.getFirst();
        if (!(stack.getItem() instanceof TensionCoilItem coil)) {
            return 0;
        }
        return Math.max(0, TensionCoilItem.charge(stack) * discharge() * coil.stiffness() - unwound);
    }

    @Override
    public void gauge(Consumer<Component> out) {
        out.accept(PowerGaugeItem.line("spring", PowerGaugeItem.seconds(life())));
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return coil(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return coil(stack);
    }

    /* Only run-down coils come out, so a hopper under it swaps them for wound ones */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return TensionCoilItem.charge(stack) == 0;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CoilMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("unwound", unwound);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        unwound = Math.max(0, in.getIntOr("unwound", 0));
    }
}
