/*
 * Chunk loader: spun from below past 2^21 rad/s it keeps its own chunk
 * loaded, and the chunks round it to a radius its spare power buys
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.Map;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;
import net.neoforged.neoforge.common.world.chunk.TicketSet;

public final class ChunkLoaderBlockEntity extends DriveBlockEntity implements Ranged {
    public static final int MIN_SPEED = 2097152;
    /* Each chunk of radius costs this much power past the minimum speed's own figure */
    static final long RADIUS_POWER = 524288;
    public static final int MAX_RADIUS = 8;

    static final TicketController TICKETS = new TicketController(Torsion.id("chunk_loader"),
            ChunkLoaderBlockEntity::validate);

    /* Chunks kept loaded each way round its own, or -1 for none */
    private int radius = -1;
    /* The world saves tickets apart from this block, so the first tick drops whatever they hold */
    private boolean settled;

    public ChunkLoaderBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CHUNK_LOADER.get(), pos, state);
    }

    public static void register(RegisterTicketControllersEvent event) {
        event.register(TICKETS);
    }

    /* Tickets saved with the world whose loader has gone in the meantime are dropped */
    private static void validate(ServerLevel level, TicketHelper tickets) {
        for (Map.Entry<BlockPos, TicketSet> e : Map.copyOf(tickets.getBlockTickets()).entrySet()) {
            if (!level.getBlockState(e.getKey()).is(TorsionBlocks.CHUNK_LOADER.get())) {
                tickets.removeAllTickets(e.getKey());
            }
        }
    }

    public int radius() {
        return radius;
    }

    static int radius(Drive in) {
        if (in.omega() < MIN_SPEED) {
            return -1;
        }
        return Math.clamp((in.power() - MIN_SPEED) / RADIUS_POWER, 0, MAX_RADIUS);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        int r = radius(in);
        if (!settled) {
            force(level, MAX_RADIUS, false);
            radius = -1;
            settled = true;
        }
        if (r != radius) {
            force(level, radius, false);
            force(level, r, true);
            radius = r;
            setChanged();
        }
    }

    private void force(ServerLevel level, int r, boolean add) {
        ChunkPos c = ChunkPos.containing(worldPosition);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                TICKETS.forceChunk(level, worldPosition, c.x() + dx, c.z() + dz, add, false);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) {
            force(server, radius, false);
            radius = -1;
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == Direction.DOWN ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, 0);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("radius", radius);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        radius = Math.clamp(in.getIntOr("radius", -1), -1, MAX_RADIUS);
    }

    @Override
    public int range() {
        return Math.max(0, radius()) * 16;
    }

    @Override
    public int maxRange() {
        return MAX_RADIUS * 16;
    }
}
