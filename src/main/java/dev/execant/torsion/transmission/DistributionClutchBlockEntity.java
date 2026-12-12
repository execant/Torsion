/*
 * Distribution clutch: each enabled side output takes up to its requested
 * torque from the input, and the in-line output gets what is left
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.function.Consumer;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class DistributionClutchBlockEntity extends DriveBlockEntity implements MenuProvider, Gauged {
    /** Sides are served in this order when the input runs short. */
    static final Direction[] ORDER = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};

    /* Menu data: [enabled mask, redstone, input face, 4 requests, input torque, input speed]; each int
     * travels as two shorts */
    static final int MASK = 0;
    static final int REDSTONE = 1;
    static final int INPUT_FACE = 2;
    static final int REQUESTS = 3;
    static final int IN_TORQUE = 7;
    static final int IN_SPEED = 8;
    static final int VALUES = 9;

    private final boolean[] enabled = new boolean[4];
    private final int[] request = new int[4];
    private final Drive[] out = {Drive.NONE, Drive.NONE, Drive.NONE, Drive.NONE};
    private boolean redstone;
    private int active;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            int v = value(i / 2);
            return i % 2 == 0 ? v & 0xFFFF : v >>> 16;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return VALUES * 2;
        }
    };

    public DistributionClutchBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DISTRIBUTION_CLUTCH.get(), pos, state);
    }

    private int value(int i) {
        if (i >= REQUESTS && i < REQUESTS + 4) {
            return request[i - REQUESTS];
        }
        return switch (i) {
            case MASK -> mask();
            case REDSTONE -> redstone ? 1 : 0;
            case INPUT_FACE -> inFace().get2DDataValue();
            case IN_TORQUE -> input().torque();
            case IN_SPEED -> input().omega();
            default -> 0;
        };
    }

    public Direction inFace() {
        return getBlockState().getValue(DistributionClutchBlock.INPUT);
    }

    public boolean redstone() {
        return redstone;
    }

    /** Whether {@code side} carries power, as last synced to the client. */
    public boolean active(Direction side) {
        return side.getAxis().isHorizontal() && (active & 1 << side.get2DDataValue()) != 0;
    }

    public void toggleRedstone() {
        redstone = !redstone;
        setChanged();
    }

    public void toggle(Direction side) {
        if (!redstone && side.getAxis().isHorizontal()) {
            enabled[side.get2DDataValue()] ^= true;
            setChanged();
        }
    }

    public void setRequest(Direction side, int torque) {
        request[side.get2DDataValue()] = Math.max(0, torque);
        setChanged();
    }

    /* Sides enabled in screen mode, with the in-line output always on */
    private int mask() {
        int m = 0;
        for (Direction d : ORDER) {
            if (enabled[d.get2DDataValue()] || d == inFace().getOpposite()) {
                m |= 1 << d.get2DDataValue();
            }
        }
        return m & ~(1 << inFace().get2DDataValue());
    }

    /* Bits 1, 2, 4 and 8 of the level enable north, east, south and west */
    private int redstoneMask(int level) {
        int m = 0;
        Direction[] bits = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int b = 0; b < 4; b++) {
            if ((level & 1 << b) != 0) {
                m |= 1 << bits[b].get2DDataValue();
            }
        }
        return m & ~(1 << inFace().get2DDataValue());
    }

    private static Drive drive(int torque, int omega) {
        return torque > 0 && omega > 0 ? new Drive(torque, omega) : Drive.NONE;
    }

    /* Each side it drives: what it asked for, or the rest in line */
    @Override
    public void gauge(Consumer<Component> lines) {
        for (Direction d : ORDER) {
            Drive o = out[d.get2DDataValue()];
            if (o.isZero()) {
                continue;
            }
            lines.accept(d == inFace().getOpposite() ? PowerGaugeItem.side("side.rest", d, o)
                    : PowerGaugeItem.line("side.asked", PowerGaugeItem.side(d), o.torque(), o.omega(),
                            PowerGaugeItem.formatPower(o.power()), request[d.get2DDataValue()]));
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, inFace());
        setInput(in);
        int on = redstone ? redstoneMask(level.getDirectSignalTo(worldPosition)) : mask();
        Direction line = inFace().getOpposite();
        int left = in.torque();
        int now = 0;
        for (Direction d : ORDER) {
            int i = d.get2DDataValue();
            out[i] = Drive.NONE;
            if (d == line || (on & 1 << i) == 0) {
                continue;
            }
            int amt = Math.min(request[i], left);
            left -= amt;
            out[i] = drive(amt, in.omega());
        }
        if ((on & 1 << line.get2DDataValue()) != 0) {
            out[line.get2DDataValue()] = drive(left, in.omega());
        }
        for (Direction d : ORDER) {
            if (!out[d.get2DDataValue()].isZero()) {
                now |= 1 << d.get2DDataValue();
            }
        }
        setOutput(out[line.get2DDataValue()]);
        if (now != active) {
            active = now;
            setChanged();
            sync();
        }
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != inFace()) {
            return 0;
        }
        double sum = 0;
        for (Direction d : ORDER) {
            if (!out[d.get2DDataValue()].isZero()) {
                sum += walk.next(level, worldPosition, d);
            }
        }
        return sum;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (!driveAt(face).isZero()) {
            walk.next(level, worldPosition, inFace());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face.getAxis().isHorizontal() && face != inFace() ? out[face.get2DDataValue()] : Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.torsion.distribution_clutch");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new DistributionClutchMenu(id, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        int m = 0;
        for (int i = 0; i < 4; i++) {
            m |= enabled[i] ? 1 << i : 0;
        }
        o.putInt("enabled", m);
        o.putIntArray("requests", request);
        o.putBoolean("redstone", redstone);
        o.putInt("active", active);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int m = in.getIntOr("enabled", 0);
        int[] saved = in.getIntArray("requests").orElse(new int[0]);
        for (int i = 0; i < 4; i++) {
            enabled[i] = (m & 1 << i) != 0;
            request[i] = i < saved.length ? Math.max(0, saved[i]) : 0;
        }
        redstone = in.getBooleanOr("redstone", false);
        active = in.getIntOr("active", 0);
    }
}
