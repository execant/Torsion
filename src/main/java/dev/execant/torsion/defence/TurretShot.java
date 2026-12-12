/*
 * Turret shot: flies straight on with no drop, and is spent once
 * something living comes within a block of it or it meets something
 * solid other than a gun of its own kind, where it strikes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public abstract class TurretShot extends Projectile {
    /* Things count as in its path within this much of it */
    private static final double GRAZE = 0.3;

    /* Not saved: a shot left over from before a reload has no gun and is gone */
    protected @Nullable BlockPos gun;

    protected TurretShot(EntityType<? extends TurretShot> type, Level level) {
        super(type, level);
    }

    protected void launch(BlockPos from, Vec3 at, Vec3 velocity, @Nullable Entity owner) {
        gun = from;
        setPos(at);
        setDeltaMovement(velocity);
        setOwner(owner);
    }

    abstract Turret turret();

    /** Where it is spent, at its own position. */
    abstract void burst(ServerLevel level);

    /** Each tick in flight, before it looks for anything to strike; false puts it out. */
    boolean pass(ServerLevel level, BlockPos at) {
        return true;
    }

    /** Ticks it flies before bursting where it is. */
    int life() {
        return Integer.MAX_VALUE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        if (level() instanceof ServerLevel level && !fly(level, from, to)) {
            discard();
            return;
        }
        setPos(to);
    }

    /* False once it is spent */
    private boolean fly(ServerLevel level, Vec3 from, Vec3 to) {
        BlockPos at = blockPosition();
        if (gun == null || !level.isLoaded(at)) {
            return false;
        }
        if (!pass(level, at)) {
            return false;
        }
        if (!level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1)).isEmpty()
                || solid(level, at) || tickCount > life()) {
            burst(level);
            return false;
        }
        BlockHitResult block = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        Vec3 end = block.getType() == HitResult.Type.MISS ? to : block.getLocation();
        Vec3 struck = struck(level, from, end);
        if (struck == null && block.getType() == HitResult.Type.MISS) {
            return true;
        }
        if (struck != null || !ownKind(level.getBlockState(block.getBlockPos()))) {
            setPos(struck != null ? struck : end);
            burst(level);
        }
        return false;
    }

    /* Where its path first meets something in the way, if it does before {@code end} */
    private @Nullable Vec3 struck(ServerLevel level, Vec3 from, Vec3 end) {
        Vec3 first = null;
        for (Entity e : level.getEntities(this, getBoundingBox().expandTowards(getDeltaMovement()).inflate(1),
                e -> e.isPickable() && !ownedBy(e))) {
            Vec3 at = e.getBoundingBox().inflate(GRAZE).clip(from, end).orElse(null);
            if (at != null && (first == null || at.distanceToSqr(from) < first.distanceToSqr(from))) {
                first = at;
            }
        }
        return first;
    }

    private boolean ownKind(BlockState state) {
        return state.getBlock() instanceof TurretBlock t && t.turret() == turret();
    }

    private boolean solid(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        return !ownKind(state) && !state.getCollisionShape(level, at).isEmpty();
    }
}
