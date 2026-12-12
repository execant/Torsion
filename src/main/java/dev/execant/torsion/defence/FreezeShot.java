/*
 * Freeze gun shot: flies at 3 blocks a tick for up to 4 seconds and
 * bursts where it strikes, or where it is when that runs out, freezing
 * every living thing within 2 blocks for 50 minutes. Creative players
 * are let be. Water puts it out.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionEffects;
import dev.execant.torsion.registry.TorsionEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FreezeShot extends TurretShot {
    static final double SPEED = 3;
    static final double SPLASH = 2;
    static final int LIFE = 80;
    public static final int FROZEN_TICKS = 60000;

    public FreezeShot(EntityType<? extends FreezeShot> type, Level level) {
        super(type, level);
    }

    FreezeShot(ServerLevel level, BlockPos gun, Vec3 at, Vec3 velocity, @Nullable Entity owner) {
        this(TorsionEntities.FREEZE_SHOT.get(), level);
        launch(gun, at, velocity, owner);
    }

    @Override
    Turret turret() {
        return Turret.FREEZE;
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
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(position(), position()).inflate(SPLASH), e -> !(e instanceof Player p && p.isCreative()))) {
            e.addEffect(new MobEffectInstance(TorsionEffects.FROZEN, FROZEN_TICKS), getOwner());
        }
    }
}
