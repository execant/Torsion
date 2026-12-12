/*
 * Line builder: rams a block from its store into the space in front,
 * pushing the solid line already there one block further each stroke
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class LineBuilderBlockEntity extends DriveBlockEntity
        implements Ranged, Cycled, MachineContainer, MenuProvider {
    static final int SIZE = 9;
    static final int MIN_TORQUE = 1024;
    static final long MIN_POWER = 131072;
    static final Duration DURATION = new Duration(40, 2);
    static final int MIN_TICKS = 3;
    /* Longest line it moves, counting the block it adds */
    static final int RANGE = 512;
    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int ticks;

    public LineBuilderBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.LINE_BUILDER.get(), pos, state);
    }

    private Direction facing() {
        return getBlockState().getValue(LineBuilderBlock.FACING);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (in.power() < MIN_POWER || in.torque() < MIN_TORQUE) {
            return;
        }
        if (++ticks < Math.max(MIN_TICKS, DURATION.ticks(in.omega()))) {
            return;
        }
        ticks = 0;
        level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 0.6F);
        int len = line(level);
        ItemStack stack = next();
        if (len < 0 || stack.isEmpty()) {
            return;
        }
        Direction dir = facing();
        for (int i = len; i > 0; i--) {
            BlockPos from = worldPosition.relative(dir, i);
            level.setBlockAndUpdate(from.relative(dir), level.getBlockState(from));
        }
        BlockPos front = worldPosition.relative(dir);
        level.setBlockAndUpdate(front, ((BlockItem) stack.getItem()).getBlock().defaultBlockState());
        level.playSound(null, front, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.6F, 0.6F);
        stack.shrink(1);
        setChanged();
    }

    private ItemStack next() {
        for (ItemStack s : items) {
            if (BlockFillerBlockEntity.placeable(s)) {
                return s;
            }
        }
        return ItemStack.EMPTY;
    }

    /*
     * Solid blocks in a row in front, ending in a soft one it can push into; -1 where the row is too
     * long, runs into an unloaded chunk, or holds a block that cannot move
     */
    private int line(ServerLevel level) {
        Direction dir = facing();
        for (int i = 1; i <= RANGE; i++) {
            BlockPos p = worldPosition.relative(dir, i);
            if (!level.isLoaded(p) || level.isOutsideBuildHeight(p)) {
                return -1;
            }
            BlockState s = level.getBlockState(p);
            if (s.canBeReplaced()) {
                return i - 1;
            }
            if (s.getDestroySpeed(level, p) < 0 || s.hasBlockEntity()) {
                return -1;
            }
        }
        return -1;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return Math.max(MIN_TICKS, DURATION.ticks(input().omega()));
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return BlockFillerBlockEntity.placeable(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return BlockFillerBlockEntity.placeable(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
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
        return new LineBuilderMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public int range() {
        return level instanceof ServerLevel s ? Math.max(0, line(s)) : 0;
    }

    @Override
    public int maxRange() {
        return RANGE;
    }
}
