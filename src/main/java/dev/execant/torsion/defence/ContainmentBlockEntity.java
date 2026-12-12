/*
 * Containment field: 128 kW and up, one block of radius for each 8 kW
 * past that. Monsters inside are kept from wandering off or
 * despawning, drawn back in from within half a block of the edge. The
 * dragon is held with 2 MW and the wither with 512 kW, the wither
 * losing sight of whatever it hunts outside.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class ContainmentBlockEntity extends DomeBlockEntity {
    static final long MIN_POWER = 131072;
    static final int FALLOFF = 8192;
    static final long DRAGON_POWER = 2097152;
    static final long WITHER_POWER = 524288;
    static final double EDGE = 0.5;
    static final double BOSS_EDGE = 2;
    static final double PULL = 0.5;

    public ContainmentBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CONTAINMENT.get(), pos, state);
    }

    @Override
    long minPower() {
        return MIN_POWER;
    }

    @Override
    int falloff() {
        return FALLOFF;
    }

    @Override
    ParticleOptions spark() {
        return ParticleTypes.PORTAL;
    }

    @Override
    public int colour() {
        return 0xFF780096;
    }

    @Override
    void guard(ServerLevel level, long power, int radius) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box(radius))) {
            Vec3 out = e.position().subtract(centre());
            double d = out.length();
            switch (e) {
                case EnderDragon dragon when power >= DRAGON_POWER && d > radius - BOSS_EDGE ->
                        dragon.addDeltaMovement(out.scale(-1 / d));
                case WitherBoss wither when power >= WITHER_POWER -> hold(wither, out, d, radius);
                case EnderDragon dragon -> {
                }
                case WitherBoss wither -> {
                }
                case Enemy mob -> {
                    e.setNoActionTime(0);
                    if (d > radius - EDGE) {
                        e.setDeltaMovement(out.scale(-PULL / d));
                        e.hurtMarked = true;
                    }
                }
                default -> {
                }
            }
        }
    }

    private void hold(WitherBoss wither, Vec3 out, double d, int radius) {
        if (d > radius - BOSS_EDGE) {
            wither.addDeltaMovement(out.scale(-1 / d));
        }
        LivingEntity target = wither.getTarget();
        if (target != null && target.position().distanceTo(centre()) > radius) {
            wither.setTarget(null);
            wither.setAlternativeTarget(0, 0);
        }
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }
}
