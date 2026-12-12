/*
 * Bus controller: every 10 ticks finds the power bus blocks joined to it,
 * and while lubricated hands its input to them to share
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class BusControllerBlockEntity extends DriveBlockEntity implements FluidPort {
    public static final int CAPACITY = 8000;
    /* Bus blocks one controller drives at most */
    static final int MAX_BLOCKS = 4096;
    private static final int SCAN_TICKS = 10;
    private static final int LUBRICANT_TICKS = 100;

    private int lubricant;
    private final IntTank lubricantTank = new IntTank(TorsionFluids.LUBRICANT.source(), () -> CAPACITY, () -> lubricant,
            n -> lubricant = n, this::setChanged);
    private int timer;
    private Set<BlockPos> members = Set.of();
    private int sides;

    public BusControllerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BUS_CONTROLLER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(BusControllerBlock.FACING);
    }

    public int lubricant() {
        return lubricant;
    }

    /* Hoses fill it from above and below */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? null : lubricantTank;
    }

    public boolean addLubricant(int amount) {
        if (lubricant + amount > CAPACITY) {
            return false;
        }
        lubricant += amount;
        setChanged();
        return true;
    }

    boolean drives(BlockPos bus) {
        return !isRemoved() && members.contains(bus);
    }

    /** Output sides over the whole bus, at least 1. */
    public int sides() {
        return Math.max(sides, 1);
    }

    public int size() {
        return members.size();
    }

    Component status() {
        return Component.translatable("message.torsion.bus_controller", input().torque(), input().omega(),
                sides, members.size(), lubricant);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        setOutput(lubricant > 0 ? in : Drive.NONE);
        if (level.getGameTime() % SCAN_TICKS == 0) {
            scan(level);
        }
        if (++timer >= LUBRICANT_TICKS) {
            timer = 0;
            if (!output().isZero()) {
                double use = HighRatioGearboxBlockEntity.usage(level.getDifficulty()) * 2 * members.size() + sides;
                lubricant = Math.max(0, lubricant - Math.max(1, (int) use));
                setChanged();
            }
        }
    }

    /* Bus blocks reached from the controller's sides, each with the face it was reached through */
    private void scan(ServerLevel level) {
        Map<BlockPos, Direction> found = new LinkedHashMap<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        for (Direction d : Direction.Plane.HORIZONTAL) {
            visit(level, worldPosition.relative(d), d.getOpposite(), found, queue);
        }
        while (!queue.isEmpty() && found.size() < MAX_BLOCKS) {
            BlockPos p = queue.poll();
            for (Direction d : Direction.values()) {
                visit(level, p.relative(d), d.getOpposite(), found, queue);
            }
        }
        for (BlockPos p : members) {
            if (!found.containsKey(p) && level.getBlockEntity(p) instanceof PowerBusBlockEntity bus) {
                bus.leave(worldPosition);
            }
        }
        int n = 0;
        for (Map.Entry<BlockPos, Direction> e : found.entrySet()) {
            PowerBusBlockEntity bus = (PowerBusBlockEntity) level.getBlockEntity(e.getKey());
            bus.join(worldPosition, e.getValue());
            n += bus.outputSides();
        }
        members = new HashSet<>(found.keySet());
        sides = n;
    }

    private void visit(ServerLevel level, BlockPos p, Direction back, Map<BlockPos, Direction> found,
            Deque<BlockPos> queue) {
        if (found.size() >= MAX_BLOCKS || found.containsKey(p) || !level.isLoaded(p)
                || !(level.getBlockEntity(p) instanceof PowerBusBlockEntity bus) || bus.claimedByOther(worldPosition)) {
            return;
        }
        found.put(p.immutable(), back);
        queue.add(p.immutable());
    }

    /* Power leaves only through the bus blocks */
    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != facing()) {
            return 0;
        }
        double sum = 0;
        for (BlockPos p : members) {
            if (level.getBlockEntity(p) instanceof PowerBusBlockEntity bus) {
                sum += bus.load(walk);
            }
        }
        return sum;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("lubricant", lubricant);
        out.putInt("timer", timer);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lubricant = Math.clamp(in.getIntOr("lubricant", 0), 0, CAPACITY);
        timer = Math.max(0, in.getIntOr("timer", 0));
    }
}
