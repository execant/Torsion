/*
 * Shafts through portals: a shaft driving into a nether or end portal
 * drives the shaft that reads from the matching portal block on the far
 * side, and both keep their chunks loaded while they do
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.Torsion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.common.world.chunk.TicketHelper;

public final class PortalShafts {
    private static final TicketController ANCHORS =
            new TicketController(Torsion.id("portal_shaft"), PortalShafts::validate);

    public record Side(ServerLevel level, BlockPos portal) {
    }

    private PortalShafts() {
    }

    public static void register(RegisterTicketControllersEvent event) {
        event.register(ANCHORS);
    }

    static boolean isPortal(BlockState state) {
        return state.is(Blocks.NETHER_PORTAL) || state.is(Blocks.END_PORTAL);
    }

    /* Where the portal sends travellers: between the overworld and the nether or the end */
    private static @Nullable ResourceKey<Level> destination(Level level, BlockState portal) {
        ResourceKey<Level> far = portal.is(Blocks.NETHER_PORTAL) ? Level.NETHER
                : portal.is(Blocks.END_PORTAL) ? Level.END : null;
        if (far == null) {
            return null;
        }
        return level.dimension() == far ? Level.OVERWORLD : far;
    }

    /** Horizontal coordinate {@code c} carried from a dimension of scale {@code from} to one of {@code to}. */
    static int scale(int c, double from, double to) {
        return Mth.floor(c * from / to);
    }

    /** The loaded portal block on the far side of the one at {@code pos} that leads back, or null. */
    static @Nullable Side far(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        ResourceKey<Level> key = destination(level, state);
        ServerLevel to = key == null ? null : level.getServer().getLevel(key);
        if (to == null) {
            return null;
        }
        double a = level.dimensionType().coordinateScale();
        double b = to.dimensionType().coordinateScale();
        BlockPos p = new BlockPos(scale(pos.getX(), a, b), pos.getY(), scale(pos.getZ(), a, b));
        if (!to.isLoaded(p)) {
            return null;
        }
        BlockState there = to.getBlockState(p);
        return there.is(state.getBlock()) && destination(to, there) == level.dimension() ? new Side(to, p) : null;
    }

    static void anchor(ServerLevel level, BlockPos pos, boolean add) {
        ANCHORS.forceChunk(level, pos, SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ()), add, false);
    }

    /* A shaft still there drops its own anchor once it stops carrying power through a portal */
    private static void validate(ServerLevel level, TicketHelper tickets) {
        for (BlockPos owner : List.copyOf(tickets.getBlockTickets().keySet())) {
            if (!(level.getBlockState(owner).getBlock() instanceof ShaftBlock)) {
                tickets.removeAllTickets(owner);
            }
        }
    }
}
