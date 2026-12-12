/*
 * Flak shot: flies at 6 blocks a tick for up to 4 seconds and bursts
 * where it strikes, or where it is when that runs out, dealing 2 damage
 * to every living thing within 4 blocks. Water puts it out.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionDamage;
import dev.execant.torsion.registry.TorsionEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FlakShot extends TurretShot {
    static final double SPEED = 6;
    static final double SPLASH = 4;
    public static final float DAMAGE = 2;
    static final int LIFE = 80;

    public FlakShot(EntityType<? extends FlakShot> type, Level level) {
        super(type, level);
    }

    FlakShot(ServerLevel level, BlockPos gun, Vec3 at, Vec3 velocity, @Nullable Entity owner) {
        this(TorsionEntities.FLAK_SHOT.get(), level);
        launch(gun, at, velocity, owner);
    }

    @Override
    Turret turret() {
        return Turret.ANTI_AIRCRAFT;
    }

    @Override
    int life() {
        return LIFE;
    }

    @Override
    boolean pass(ServerLevel level, BlockPos at) {
        return !isInWater();
    }

    @Override
    void burst(ServerLevel level) {
        DamageSource source = level.damageSources().source(TorsionDamage.FLAK, this, getOwner());
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(position(), position()).inflate(SPLASH))) {
            if (e.hurtServer(level, source, DAMAGE)) {
                level.playSound(null, e.blockPosition(), SoundEvents.GENERIC_HURT, SoundSource.HOSTILE, 2, 1);
            }
        }
        level.sendParticles(ParticleTypes.POOF, getX(), getY(), getZ(), 12, 0.4, 0.4, 0.4, 0.05);
    }
}
