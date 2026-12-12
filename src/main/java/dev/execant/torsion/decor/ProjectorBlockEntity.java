/*
 * Projector: driven from behind at 512 W or more, it throws the picture
 * in its first slot onto a wall up to 13 blocks ahead, seven blocks wide
 * and five high. A redstone pulse moves the slides on by one.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.Collections;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ProjectorBlockEntity extends DriveBlockEntity implements Ranged, MachineContainer, MenuProvider {
    public static final int SIZE = 24;
    public static final long MIN_POWER = 512;
    /* Air it throws across before the wall, at most */
    public static final int REACH = 12;
    public static final int WIDE = 7;
    public static final int TALL = 5;
    public static final int NONE = -1;
    public static final int SECRET = -2;
    public static final int CLOCK = -3;
    /* Ticks between looks at the wall in front, for the comparator */
    private static final int LOOK_TICKS = 20;
    private static final int[] SLOTS = new int[SIZE];

    static {
        for (int i = 0; i < SIZE; i++) {
            SLOTS[i] = i;
        }
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private boolean on;
    private int shown = NONE;
    private int wall;
    private boolean pulsed;
    private int ticks;

    public ProjectorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PROJECTOR.get(), pos, state);
    }

    public boolean on() {
        return on;
    }

    /** The slide's picture in the first slot, or {@link #NONE}, {@link #SECRET} or {@link #CLOCK}. */
    public int shown() {
        return shown;
    }

    /** How far ahead the wall the picture falls on is, or 0 with no wall fit to take it. */
    public int wall() {
        return wall;
    }

    public static int picture(ItemStack stack) {
        if (stack.is(TorsionItems.SLIDE.get())) {
            return stack.getOrDefault(TorsionComponents.SLIDE.get(), 0);
        }
        return stack.is(Items.ENDER_EYE) ? SECRET : stack.is(Items.CLOCK) ? CLOCK : NONE;
    }

    /** Moves every slide up a slot, the first going to the back. */
    public void cycle() {
        Collections.rotate(items, -1);
        level.playSound(null, worldPosition, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 0.5F, 1.6F);
        setChanged();
    }

    /* The first block that is not air, up to REACH blocks of air ahead, must be the middle of a wall of
     * whole blocks seven wide and five high, with air all across the front of it */
    private int findWall(Direction front) {
        int d = 1;
        while (d <= REACH && level.getBlockState(worldPosition.relative(front, d)).isAir()) {
            d++;
        }
        if (d == 1) {
            return 0;
        }
        Direction across = front.getClockWise();
        for (int k = 0; k < TALL; k++) {
            for (int i = -WIDE / 2; i <= WIDE / 2; i++) {
                BlockPos at = worldPosition.relative(front, d).relative(across, i).above(k);
                if (!level.getBlockState(at).isSolidRender()
                        || !level.getBlockState(at.relative(front.getOpposite())).isAir()) {
                    return 0;
                }
            }
        }
        return d;
    }

    public int signal() {
        return wall > 0 ? 0 : 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction front = getBlockState().getValue(ProjectorBlock.FACING);
        setInput(DriveSource.read(level, worldPosition, front.getOpposite()));
        boolean signal = level.hasNeighborSignal(worldPosition);
        if (signal && !pulsed) {
            cycle();
        }
        pulsed = signal;
        boolean now = input().power() >= MIN_POWER;
        int picture = picture(items.get(0));
        int seen = wall;
        if (ticks-- <= 0) {
            ticks = LOOK_TICKS;
            seen = findWall(front);
        }
        if (now != on || picture != shown || seen != wall) {
            boolean comparator = (seen > 0) != (wall > 0);
            on = now;
            shown = picture;
            wall = seen;
            setChanged();
            sync();
            if (comparator) {
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
            }
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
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
        return picture(stack) != NONE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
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
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ProjectorMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putBoolean("on", on);
        out.putInt("shown", shown);
        out.putInt("wall", wall);
        out.putBoolean("pulsed", pulsed);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        on = in.getBooleanOr("on", false);
        shown = in.getIntOr("shown", NONE);
        wall = in.getIntOr("wall", 0);
        pulsed = in.getBooleanOr("pulsed", false);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int range() {
        return wall();
    }

    @Override
    public int maxRange() {
        return REACH;
    }
}
