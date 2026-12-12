/*
 * Gatling round: flies straight on at a block and a half a tick, with
 * no drop, shattering glass and ice it passes within a block of. It
 * bursts once something living comes within a block of it, or it meets
 * something solid other than a gatling gun, hurting every living thing
 * within a block and a half by 1 and nudging it away from the gun.
 * Slimes take an eighth of that, are thrown back harder and keep the
 * round; paintings, item frames and end crystals are knocked down.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionDamage;
import dev.execant.torsion.registry.TorsionEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.Slime;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

public final class GatlingRound extends TurretShot {
    static final double SPEED = 1.5;
    static final double SPLASH = 1.5;
    static final float DAMAGE = 1;
    private static final float SLIME_DAMAGE = DAMAGE / 8;
    private static final double PUSH = 0.0625;
    private static final double SLIME_PUSH = 1;
    /* Rounds a slime has taken; a tenth of them come back out as ball bearings when it dies */
    public static final String TAKEN = "torsion_gatling_rounds";

    public GatlingRound(EntityType<? extends GatlingRound> type, Level level) {
        super(type, level);
    }

    GatlingRound(ServerLevel level, BlockPos gun, Vec3 at, Vec3 velocity, @Nullable Entity owner) {
        this(TorsionEntities.GATLING_ROUND.get(), level);
        launch(gun, at, velocity, owner);
    }

    @Override
    Turret turret() {
        return Turret.GATLING;
    }

    /* Glass and ice within a block of it shatter */
    @Override
    boolean pass(ServerLevel level, BlockPos at) {
        for (BlockPos p : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 1, 1))) {
            BlockState s = level.getBlockState(p);
            if (s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(Blocks.ICE)
                    || s.is(Blocks.FROSTED_ICE)) {
                level.destroyBlock(p, false);
            }
        }
        return true;
    }

    @Override
    void burst(ServerLevel level) {
        DamageSource source = level.damageSources().source(TorsionDamage.TURRET, this, getOwner());
        for (Entity e : level.getEntities(this, new AABB(position(), position()).inflate(SPLASH))) {
            if (e instanceof LivingEntity living) {
                hit(level, living, source);
            } else if (e instanceof HangingEntity || e instanceof EndCrystal) {
                e.hurtServer(level, source, DAMAGE);
            }
        }
    }

    private void hit(ServerLevel level, LivingEntity e, DamageSource source) {
        boolean slime = e instanceof Slime;
        if (slime) {
            e.getPersistentData().putInt(TAKEN, e.getPersistentData().getIntOr(TAKEN, 0) + 1);
        }
        Vec3 away = e.position().subtract(Vec3.atCenterOf(gun)).normalize().scale(slime ? SLIME_PUSH : PUSH);
        e.push(away);
        e.hurtMarked = true;
        e.hurtServer(level, source, slime ? SLIME_DAMAGE : DAMAGE);
        e.invulnerableTime = 0;
    }

    /** A slime full of rounds gives a tenth of them back as ball bearings. */
    public static void dropRounds(LivingDropsEvent event) {
        LivingEntity e = event.getEntity();
        int taken = e.getPersistentData().getIntOr(TAKEN, 0);
        if (!(e instanceof Slime) || taken == 0) {
            return;
        }
        int left = (int) (taken * GatlingGunBlockEntity.SPENT);
        while (left > 0) {
            int n = Math.min(64, left);
            event.getDrops().add(new ItemEntity(e.level(), e.getX(), e.getY(), e.getZ(),
                    new ItemStack(TorsionItems.named("ball_bearing"), n)));
            left -= n;
        }
    }
}
