/*
 * Pipe contents: one fluid at a time, flowing a quarter of the difference
 * toward emptier neighbours every tick
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class FluidPipeBlockEntity extends BlockEntity {
    /* Keeps the amount far from overflow */
    private static final int CAPACITY_LIMIT = 1_000_000_000;
    private static final int ATMOSPHERE = 101_300;
    /* What a pipe always keeps back when it gives to a machine or another pipe */
    private static final int RESIDUE = 5;
    /* Pipes that melt together at most */
    private static final int MELT_LIMIT = 4096;
    private static final int BOILING = 100;

    private Fluid fluid = Fluids.EMPTY;
    private int amount;

    public FluidPipeBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PIPE.get(), pos, state);
    }

    public PipeKind kind() {
        return ((FluidPipeBlock) getBlockState().getBlock()).kind();
    }

    public Fluid fluid() {
        return fluid;
    }

    public int amount() {
        return amount;
    }

    /** Adds {@code n} mB of {@code f}; false if the pipe holds another fluid or does not take it. */
    public boolean fill(Fluid f, int n) {
        if (!canTake(f)) {
            return false;
        }
        set(f, amount + n);
        return true;
    }

    /* Drawn off by a pipe pump */
    void take(int n) {
        set(fluid, amount - n);
    }

    public boolean canTake(Fluid f) {
        return f != Fluids.EMPTY && kind().accepts(f) && (fluid == Fluids.EMPTY || amount == 0 || fluid.isSame(f));
    }

    /** Pressure in pascals: 24 Pa per mB of liquid, or by heat and density for a gas. */
    public int pressure() {
        if (fluid == Fluids.EMPTY || amount <= 0) {
            return ATMOSPHERE;
        }
        var type = fluid.getFluidType();
        /* A gas presses by p = ρRT, roughly */
        long p = type.isLighterThanAir()
                ? ATMOSPHERE + 128L * (int) (amount / 1000.0 * type.getTemperature() * Math.abs(type.getDensity())
                        / 1000)
                : ATMOSPHERE + 24L * amount;
        return (int) Math.min(Integer.MAX_VALUE, p);
    }

    /** Temperature in °C of the contents, or the ambient one when empty. */
    public int temperature() {
        if (fluid == Fluids.EMPTY) {
            return Ambient.celsius(level, worldPosition);
        }
        int kelvin = fluid.getFluidType().getTemperature();
        return kelvin > 750 ? kelvin - 425 : kelvin - 273;
    }

    private void set(Fluid f, int n) {
        Fluid before = fluid;
        amount = n;
        fluid = n > 0 ? f : Fluids.EMPTY;
        setChanged();
        if (fluid != before && level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FluidPipeBlockEntity be) {
        be.tick((ServerLevel) level, state);
    }

    /* Whether it gives to a pipe on {@code side}, which for a separator follows redstone */
    private boolean emits(Direction side) {
        return kind().emits(side, kind() == PipeKind.SEPARATOR && level.hasNeighborSignal(worldPosition));
    }

    private void tick(ServerLevel level, BlockState state) {
        boolean draws = kind().draws(kind() == PipeKind.VALVE && level.hasNeighborSignal(worldPosition));
        for (Direction d : Direction.values()) {
            if (state.getValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(d))) {
                intake(level, d, draws);
            }
        }
        for (Direction d : Direction.values()) {
            if (amount > 1 && state.getValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(d))) {
                dump(level, d);
            }
        }
        if (amount <= 0 && fluid != Fluids.EMPTY) {
            set(Fluids.EMPTY, 0);
        }
        if (pressure() > kind().maxPressure()) {
            burst(level);
            return;
        }
        int t = temperature();
        if (t > kind().maxTemperature()) {
            melt(level);
        } else if (t >= BOILING && level.getRandom().nextInt(60) == 0) {
            for (Direction d : Direction.values()) {
                Scorch.heat(level, worldPosition.relative(d), t);
            }
        }
    }

    private @Nullable ResourceHandler<FluidResource> handler(ServerLevel level, Direction d) {
        if (level.getBlockEntity(worldPosition.relative(d)) instanceof FluidPort port) {
            return port.handler(d.getOpposite());
        }
        return level.getCapability(Capabilities.Fluid.BLOCK, worldPosition.relative(d), d.getOpposite());
    }

    /* Other mods' machines feed pipes from above and below and are fed from the sides */
    private boolean foreign(ServerLevel level, Direction d) {
        return !(level.getBlockEntity(worldPosition.relative(d)) instanceof FluidPort);
    }

    private void intake(ServerLevel level, Direction d, boolean draws) {
        BlockEntity next = level.getBlockEntity(worldPosition.relative(d));
        if (next instanceof FluidPipeBlockEntity pipe) {
            if (kind().receives(d) && pipe.emits(d.getOpposite()) && pipe.fluid != Fluids.EMPTY
                    && canTake(pipe.fluid)) {
                int n = Math.min(CAPACITY_LIMIT - amount, (pipe.amount - amount) / 4);
                if (n > 0) {
                    set(pipe.fluid, amount + n);
                    pipe.set(pipe.fluid, pipe.amount - n);
                }
            }
            return;
        }
        ResourceHandler<FluidResource> h = draws ? handler(level, d) : null;
        if (h == null || foreign(level, d) && d.getAxis().isHorizontal()) {
            return;
        }
        for (int i = 0; i < h.size(); i++) {
            FluidResource r = h.getResource(i);
            if (r.isEmpty() || !canTake(r.getFluid())) {
                continue;
            }
            int n = (int) Math.min(CAPACITY_LIMIT - amount, (h.getAmountAsLong(i) - amount) / 4);
            if (n <= 0) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int got = h.extract(i, r, n, tx);
                tx.commit();
                if (got > 0) {
                    set(r.getFluid(), amount + got);
                }
            }
            return;
        }
    }

    private void dump(ServerLevel level, Direction d) {
        BlockEntity next = level.getBlockEntity(worldPosition.relative(d));
        if (next instanceof FluidPipeBlockEntity pipe) {
            if (emits(d) && pipe.kind().receives(d.getOpposite()) && pipe.canTake(fluid)) {
                int n = Math.min((amount - pipe.amount) / 4, amount - RESIDUE);
                if (n > 0) {
                    pipe.set(fluid, pipe.amount + n);
                    set(fluid, amount - n);
                }
            }
            return;
        }
        ResourceHandler<FluidResource> h = kind().feeds() ? handler(level, d) : null;
        if (h == null || foreign(level, d) && d.getAxis().isVertical()) {
            return;
        }
        int n = Math.min(amount / 4, amount - RESIDUE);
        if (n <= 0) {
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int put = h.insert(FluidResource.of(fluid), n, tx);
            tx.commit();
            if (put > 0) {
                set(fluid, amount - put);
            }
        }
    }

    /* Too much pressure: the pipe gives way and spills what it can */
    private void burst(ServerLevel level) {
        BlockState spill = fluid.defaultFluidState().createLegacyBlock();
        level.setBlockAndUpdate(worldPosition, spill.isAir() ? Blocks.AIR.defaultBlockState() : spill);
    }

    /* Contents hotter than the walls: the whole run of pipe turns to lava */
    private void melt(ServerLevel level) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        Block block = getBlockState().getBlock();
        todo.add(worldPosition);
        seen.add(worldPosition);
        while (!todo.isEmpty() && seen.size() < MELT_LIMIT) {
            BlockPos p = todo.poll();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (level.getBlockState(n).is(block) && seen.add(n)) {
                    todo.add(n);
                }
            }
            level.playSound(null, p, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 1);
            level.setBlockAndUpdate(p, Blocks.LAVA.defaultBlockState());
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (fluid != Fluids.EMPTY) {
            out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
            out.putInt("amount", amount);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY_LIMIT);
        if (amount == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
