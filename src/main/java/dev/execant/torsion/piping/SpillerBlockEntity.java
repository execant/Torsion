/*
 * Liquid spiller: pours its liquid into the space below it a bucket at a
 * time, lowest and nearest first
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SpillerBlockEntity extends DriveBlockEntity implements FluidPort {
    static final long MIN_POWER = 1024;
    static final Duration DURATION = new Duration(22, 2);
    public static final int CAPACITY = 4000;
    static final int RANGE = 16;
    /* Most spaces gathered by one survey; the next survey reaches on from where it filled */
    static final int SURVEY = 4096;

    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int ticks;
    private final List<BlockPos> queue = new ArrayList<>();

    private final IntTank tank = IntTank.anyOf(SpillerBlockEntity::pours, () -> fluid, f -> fluid = f,
            () -> CAPACITY, () -> amount, this::setAmount, this::setChanged);

    public SpillerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SPILLER.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    public Fluid fluid() {
        return fluid;
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    /** Whether {@code f} can stand in the world as a block. */
    static boolean pours(Fluid f) {
        return f.isSource(f.defaultFluidState()) && f.defaultFluidState().createLegacyBlock().getBlock()
                instanceof LiquidBlock;
    }

    private int viscosity() {
        return fluid.getFluidType().getViscosity();
    }

    /* Thicker liquids need more power, at least 128 W and 512 W for water */
    long required() {
        return Math.max(MIN_POWER, Math.max(128, 512L * viscosity() / 1000));
    }

    /* ...and pour slower, within a quarter and four times the time for water */
    int duration(int omega) {
        int base = DURATION.ticks(omega);
        return (int) Math.clamp((long) base * viscosity() / 1000, base / 4, base * 4L);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (amount < 1000 || in.power() < required()) {
            return;
        }
        if (queue.isEmpty()) {
            survey(level);
        }
        if (++ticks < duration(in.omega()) || queue.isEmpty()) {
            return;
        }
        ticks = 0;
        BlockPos p = queue.removeFirst();
        if (open(level, p)) {
            level.setBlockAndUpdate(p, fluid.defaultFluidState().createLegacyBlock());
            level.playSound(null, p, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1,
                    0.5F + level.getRandom().nextFloat());
            setAmount(amount - 1000);
            setChanged();
        }
    }

    /* Air, or its own liquid still flowing */
    private boolean open(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.getFluidState().getType().isSame(fluid) && !s.getFluidState().isSource();
    }

    /* The open spaces joined to the one below it, within RANGE across and above the floor of the world */
    private void survey(ServerLevel level) {
        BlockPos start = worldPosition.below();
        if (!open(level, start)) {
            return;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        seen.add(start);
        next.add(start);
        while (!next.isEmpty() && queue.size() < SURVEY) {
            BlockPos p = next.removeFirst();
            queue.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (Math.abs(n.getX() - worldPosition.getX()) <= RANGE && Math.abs(n.getZ() - worldPosition.getZ())
                        <= RANGE && n.getY() < worldPosition.getY() && n.getY() > level.getMinY()
                        && seen.add(n) && open(level, n)) {
                    next.add(n);
                }
            }
        }
        queue.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY)
                .thenComparingDouble(p -> p.distSqr(worldPosition)));
    }

    /* Pipes join it anywhere but underneath */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == Direction.DOWN ? null : tank;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("ticks", ticks);
        if (amount > 0) {
            out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
            out.putInt("amount", amount);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
