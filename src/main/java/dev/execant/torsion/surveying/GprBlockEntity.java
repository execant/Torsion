/*
 * Ground-penetrating radar: driven from any side with 32768 W or more,
 * it shows a slice of the ground 96 blocks deep under it, reaching out
 * further the more power it is given
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import java.util.Locale;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GprBlockEntity extends DriveBlockEntity implements Ranged, MenuProvider, Gauged {
    public static final long MIN_POWER = 32768;
    public static final int DEPTH = 96;
    public static final int MAX_RANGE = 40;
    /* Further off than this the client holds no blocks to show */
    public static final int MAX_OFFSET = 512;
    public static final int UNPOWERED = -1;

    private int range = UNPOWERED;
    private int offsetX;
    private int offsetZ;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> range;
                case 1 -> offsetX;
                default -> offsetZ;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public GprBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.GPR.get(), pos, state);
    }

    /** Blocks the slice reaches out on either side, or {@link #UNPOWERED}. */
    public static int range(long power) {
        if (power < MIN_POWER) {
            return UNPOWERED;
        }
        long over = power - MIN_POWER;
        return over < 2 ? 0 : Math.min(MAX_RANGE, 2 * (63 - Long.numberOfLeadingZeros(over)));
    }

    @Override
    public int range() {
        return range;
    }

    /**
     * The block {@code across} blocks along a slice running on {@code axis} and {@code depth} blocks
     * under the GPR at {@code pos}, its slice moved {@code offsetX} and {@code offsetZ} blocks off.
     */
    public static BlockPos cell(BlockPos pos, Axis axis, int offsetX, int offsetZ, int across, int depth) {
        return pos.offset(offsetX + (axis == Axis.X ? across : 0), -depth, offsetZ + (axis == Axis.Z ? across : 0));
    }

    public BlockPos cell(int across, int depth) {
        return cell(worldPosition, getBlockState().getValue(GprBlock.AXIS), offsetX, offsetZ, across, depth);
    }

    /** Moves the slice {@code blocks} across its face, or back under the GPR for 0. */
    void shift(int blocks) {
        if (blocks == 0) {
            offsetX = 0;
            offsetZ = 0;
        } else if (getBlockState().getValue(GprBlock.AXIS) == Axis.X) {
            offsetZ = Mth.clamp(offsetZ + blocks, -MAX_OFFSET, MAX_OFFSET);
        } else {
            offsetX = Mth.clamp(offsetX + blocks, -MAX_OFFSET, MAX_OFFSET);
        }
        setChanged();
    }

    /* Share of the column under it, as wide as its range and as deep as its picture, that is open */
    private double hollow() {
        int open = 0;
        int all = 0;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-range, -DEPTH, -range),
                worldPosition.offset(range, -1, range))) {
            BlockState s = level.getBlockState(p);
            all++;
            if (s.isAir() || !s.getFluidState().isEmpty() || s.is(Blocks.COBWEB)) {
                open++;
            }
        }
        return 100.0 * open / all;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        if (range > 0) {
            out.accept(PowerGaugeItem.line("hollow", String.format(Locale.ROOT, "%.1f", hollow())));
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        range = range(in.power());
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GprMenu(id, inv, this, worldPosition, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("offset_x", offsetX);
        out.putInt("offset_z", offsetZ);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        offsetX = in.getIntOr("offset_x", 0);
        offsetZ = in.getIntOr("offset_z", 0);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
