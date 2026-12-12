/*
 * Flame turret shot: a gob of burning fuel that falls as it flies and
 * passes through anything living. Where it meets a block it sets fire
 * to the air there and beside it, and burns everything living within
 * 1.5 blocks, by its fuel. Water puts it out, and it burns away after
 * 12 seconds.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionDamage;
import dev.execant.torsion.registry.TorsionEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class FlameShot extends Projectile {
    static final double GRAVITY = 0.005;
    static final int LIFE = 240;
    /* It flies this long before a block it is inside of stops it */
    private static final int CLEAR = 5;
    private static final double SPLASH = 1.5;
    private static final float DAMAGE = 5;

    /* Not saved: a shot left over from before a reload has no fuel and is gone */
    private FlameTurretBlockEntity.@Nullable Flame flame;

    public FlameShot(EntityType<? extends FlameShot> type, Level level) {
        super(type, level);
    }

    FlameShot(ServerLevel level, BlockPos gun, Vec3 at, Vec3 velocity, @Nullable Entity owner,
            FlameTurretBlockEntity.Flame flame) {
        this(TorsionEntities.FLAME_SHOT.get(), level);
        this.flame = flame;
        setPos(at);
        setDeltaMovement(velocity);
        setOwner(owner);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(getDeltaMovement().subtract(0, GRAVITY, 0));
        Vec3 from = position();
        Vec3 to = from.add(getDeltaMovement());
        if (!(level() instanceof ServerLevel level)) {
            level().addParticle(ParticleTypes.FLAME, getX(), getY(), getZ(), 0, 0, 0);
            setPos(to);
            return;
        }
        if (!fly(level, from, to)) {
            discard();
            return;
        }
        setPos(to);
        if (isInWater()) {
            if (random.nextInt(6) == 0) {
                playSound(SoundEvents.FIRE_EXTINGUISH, 0.4F, random.nextFloat() * 0.5F + 0.5F);
            }
            discard();
        }
    }

    /* False once it is spent */
    private boolean fly(ServerLevel level, Vec3 from, Vec3 to) {
        BlockPos at = blockPosition();
        if (flame == null || tickCount > LIFE || !level.isLoaded(at)) {
            return false;
        }
        BlockState inside = level.getBlockState(at);
        if (tickCount > CLEAR && !isTurret(inside) && !inside.getCollisionShape(level, at).isEmpty()) {
            burst(level);
            return false;
        }
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.MISS || isTurret(level.getBlockState(hit.getBlockPos()))) {
            return true;
        }
        setPos(hit.getLocation());
        burst(level);
        return false;
    }

    private static boolean isTurret(BlockState s) {
        return s.getBlock() instanceof TurretBlock t && t.turret() == Turret.FLAME;
    }

    private void burst(ServerLevel level) {
        BlockPos at = blockPosition();
        ignite(level, at);
        for (Direction d : Direction.values()) {
            ignite(level, at.relative(d));
        }
        DamageSource source = level.damageSources().source(TorsionDamage.FLAME, this, getOwner());
        float damage = Math.round(DAMAGE * flame.damage());
        for (Entity e : level.getEntities(this, new AABB(position(), position()).inflate(SPLASH))) {
            if (e instanceof LivingEntity living) {
                living.hurtServer(level, source, damage);
                living.igniteForSeconds(flame.burn());
            } else if (e instanceof EndCrystal || e instanceof HangingEntity) {
                e.hurtServer(level, level.damageSources().generic(), damage);
            }
        }
        level.playSound(null, at, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.5F, 1);
    }

    /* Fire in the air at {@code p}, already aged by the fuel so it dies down sooner */
    private void ignite(ServerLevel level, BlockPos p) {
        if (!level.getBlockState(p).isAir()) {
            return;
        }
        BlockState fire = BaseFireBlock.getState(level, p);
        if (!fire.canSurvive(level, p)) {
            return;
        }
        if (fire.hasProperty(FireBlock.AGE)) {
            fire = fire.setValue(FireBlock.AGE, flame.age());
        }
        level.setBlockAndUpdate(p, fire);
    }
}
