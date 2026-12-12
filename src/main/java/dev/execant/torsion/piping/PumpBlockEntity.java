/*
 * Pump: draws the pool of liquid under it, source by source, furthest
 * first, and gives it to pipes at its sides
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class PumpBlockEntity extends DriveBlockEntity implements Cycled, FluidPort, Gauged {
    static final int MIN_TORQUE = 8;
    static final long MIN_POWER = 1024;
    static final Duration DURATION = new Duration(300, 30);
    public static final int CAPACITY = 24000;
    /** How far out, and down, it reaches for the pool's sources. */
    private static final int REACH = 16;
    private static final int DEPTH = 2;
    /** Creatures caught in the intake that wreck it. */
    public static final int WRECKED = 400;
    private static final float INTAKE_DAMAGE = 5;

    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int ticks;
    private int wear;
    /* Sources left to draw, furthest first; found again when it runs out */
    private final Deque<BlockPos> pool = new ArrayDeque<>();

    private final IntTank tank = IntTank.output(() -> fluid, () -> CAPACITY, () -> amount, this::setAmount,
            this::setChanged);

    public PumpBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PUMP.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(PumpBlock.FACING);
    }

    public Fluid fluid() {
        return fluid;
    }

    public int amount() {
        return amount;
    }

    public boolean wrecked() {
        return wear >= WRECKED;
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    /**
     * Water it draws from a source at {@code power}: a bucket, doubled at 16,
     * 64, 256, 1024 and 4096 times the least.
     */
    public static int waterYield(double power) {
        double over = power / MIN_POWER;
        int n = 1000;
        for (int step = 16; step <= 4096 && over >= step; step *= 4) {
            n *= 2;
        }
        return n;
    }

    /* Out at the sides, to whatever pipe carries it */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() && side != facing() ? tank : null;
    }

    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return side.getAxis().isHorizontal() && side != facing();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        boolean running = !wrecked() && in.torque() >= MIN_TORQUE && in.power() >= MIN_POWER;
        if (!running) {
            ticks = 0;
            return;
        }
        intake(level);
        FluidState below = level.getFluidState(worldPosition.below());
        if (below.isEmpty()) {
            return;
        }
        if (pool.isEmpty()) {
            survey(level, below.getType());
        }
        if (pool.isEmpty() || amount >= CAPACITY || ++ticks < DURATION.ticks(in.omega())) {
            return;
        }
        ticks = 0;
        draw(level, pool.removeFirst(), in.power());
    }

    /* The pool's sources in reach, joined to the one below, furthest first */
    private void survey(ServerLevel level, Fluid f) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        BlockPos start = worldPosition.below();
        open.add(start);
        seen.add(start);
        while (!open.isEmpty()) {
            BlockPos p = open.removeFirst();
            found.add(p);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (Math.abs(q.getX() - start.getX()) > REACH || Math.abs(q.getZ() - start.getZ()) > REACH
                        || q.getY() > start.getY() || q.getY() <= start.getY() - DEPTH || !seen.add(q)) {
                    continue;
                }
                if (level.getFluidState(q).getType().isSame(f)) {
                    open.add(q);
                }
            }
        }
        for (int i = found.size() - 1; i >= 0; i--) {
            pool.add(found.get(i));
        }
    }

    private void draw(ServerLevel level, BlockPos p, double power) {
        FluidState s = level.getFluidState(p);
        if (!s.isSource() || amount > 0 && !s.getType().isSame(fluid)) {
            return;
        }
        Fluid f = s.getType() == Fluids.FLOWING_WATER ? Fluids.WATER : s.getType();
        int n = f.isSame(Fluids.WATER) ? waterYield(power) : 1000;
        if (amount + n > CAPACITY) {
            n = CAPACITY - amount;
        }
        BlockState block = level.getBlockState(p);
        if (block.getBlock() instanceof LiquidBlock || !(block.getBlock() instanceof BucketPickup pickup)) {
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        } else {
            pickup.pickupBlock(null, level, p, block);
        }
        fluid = f;
        amount += n;
        setChanged();
    }

    /* Whatever stands in the intake is hurt, and wears the pump down while it lives */
    private void intake(ServerLevel level) {
        List<LivingEntity> caught = level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition.below()));
        boolean alive = false;
        for (LivingEntity e : caught) {
            e.hurtServer(level, level.damageSources().generic(), INTAKE_DAMAGE);
            alive |= e.isAlive();
        }
        if (alive && ++wear == WRECKED) {
            level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, 1, 1);
        }
        if (alive) {
            setChanged();
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing() ? MIN_TORQUE : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("wear", wear);
        if (amount > 0) {
            out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
            out.putInt("amount", amount);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        wear = Math.max(0, in.getIntOr("wear", 0));
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }

    @Override
    public void gauge(Consumer<Component> out) {
        Drive in = input();
        int n = waterYield(in.power()) / 1000;
        if (fluid() == Fluids.WATER && in.torque() >= MIN_TORQUE && in.power() >= MIN_POWER && n > 1) {
            out.accept(PowerGaugeItem.line("duplicating", n));
        }
    }
}
