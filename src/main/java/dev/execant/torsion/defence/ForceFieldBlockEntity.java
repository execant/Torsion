/*
 * Force field: 512 kW and up, one block of radius for each 32 kW
 * past that. Arrows anywhere inside drop dead; at its rim, the outer
 * three blocks, it bursts fireballs, skulls, potions, snowballs, eggs,
 * lit TNT and railgun rounds, turns monsters away and pushes other
 * players out. Each
 * level of Protection on it reaches 8 blocks further.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.Set;

import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.hurtingprojectile.Fireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownLingeringPotion;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ForceFieldBlockEntity extends DomeBlockEntity {
    static final long MIN_POWER = 524288;
    static final int FALLOFF = 32768;
    /* How deep its rim is, and how near that a player is put out */
    static final double RIM = 3;
    static final double PLAYER_RIM = 1.5;
    static final float SKULL_BLAST = 1;
    static final float FIREBALL_BLAST = 2;
    static final float TNT_BLAST = 4;
    static final double TURN = 0.1;
    static final double WOLF_TURN = 1.0 / 15;
    static final int CHICK_ODDS = 8;
    static final int BROOD_ODDS = 32;
    static final int BROOD = 4;
    static final int YAW_JITTER = 30;
    /* Blocks of reach each level of Protection adds */
    static final int PROTECTION_REACH = 8;

    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.PROTECTION));

    public ForceFieldBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FORCE_FIELD.get(), pos, state);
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
        return ParticleTypes.ENCHANTED_HIT;
    }

    @Override
    public int colour() {
        return 0xFF0080FF;
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    @Override
    int boost() {
        return PROTECTION_REACH * enchantments.level(Enchantments.PROTECTION);
    }

    @Override
    void guard(ServerLevel level, long power, int radius) {
        for (Entity e : level.getEntitiesOfClass(Entity.class, box(radius))) {
            double d = distance(e);
            if (e instanceof AbstractArrow arrow) {
                stop(level, arrow);
            } else if (d <= radius && d >= radius - RIM) {
                fend(level, e, d, radius);
            }
        }
    }

    /* Arrows lose their way inside and fall */
    private static void stop(ServerLevel level, AbstractArrow arrow) {
        Vec3 v = arrow.getDeltaMovement();
        if (v.x != 0 || v.z != 0) {
            level.playSound(null, arrow.getX(), arrow.getY(), arrow.getZ(), SoundEvents.ARROW_HIT, SoundSource.BLOCKS,
                    1, 1);
        }
        arrow.setXRot(-90);
        arrow.setDeltaMovement(0, Math.min(v.y, 0), 0);
        arrow.hurtMarked = true;
    }

    private void fend(ServerLevel level, Entity e, double d, int radius) {
        switch (e) {
            case WitherSkull skull -> burst(level, skull, SKULL_BLAST, Level.ExplosionInteraction.NONE);
            case Fireball ball -> fireball(level, ball);
            case AbstractHurtingProjectile shot -> shot.discard();
            case AbstractThrownPotion potion -> splash(level, potion);
            case Snowball ball -> {
                poof(level, ball);
                level.playSound(null, ball.getX(), ball.getY(), ball.getZ(), SoundEvents.SNOW_BREAK,
                        SoundSource.BLOCKS, 1, 1);
            }
            case ThrownEgg egg -> egg(level, egg);
            case PrimedTnt tnt -> burst(level, tnt, TNT_BLAST, Level.ExplosionInteraction.TNT);
            case RailgunShot shot when !shot.shell() -> {
                shot.burst(level);
                shot.discard();
            }
            case Player p -> putOut(p, radius);
            case Wolf wolf when wolf.isAngry() -> turn(level, wolf, -WOLF_TURN, true);
            case Enemy mob -> turn(level, (Entity) mob, TURN, false);
            default -> {
            }
        }
    }

    private static void burst(ServerLevel level, Entity e, float blast, Level.ExplosionInteraction kind) {
        e.discard();
        level.explode(null, e.getX(), e.getY(), e.getZ(), blast, kind);
    }

    /* A ghast's or a player's fireball goes off; a blaze's fizzles out */
    private static void fireball(ServerLevel level, Fireball ball) {
        Entity owner = ball.getOwner();
        if (owner instanceof Ghast || owner instanceof Player) {
            burst(level, ball, FIREBALL_BLAST, Level.ExplosionInteraction.TNT);
            return;
        }
        if (owner instanceof Blaze) {
            RandomSource rand = level.getRandom();
            level.sendParticles(ParticleTypes.FLAME, ball.getX(), ball.getY(), ball.getZ(), 6 + rand.nextInt(7), 0.2,
                    0.2, 0.2, 0);
            level.playSound(null, ball.getX(), ball.getY(), ball.getZ(), SoundEvents.FIRE_EXTINGUISH,
                    SoundSource.BLOCKS, 1, 1);
        }
        ball.discard();
    }

    /* Bursts where it is, as if it had struck there */
    private static void splash(ServerLevel level, AbstractThrownPotion potion) {
        BlockHitResult hit = new BlockHitResult(potion.position(), Direction.UP, potion.blockPosition(), false);
        PotionContents contents = potion.getItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        if (contents.hasEffects()) {
            switch (potion) {
                case ThrownSplashPotion s -> s.onHitAsPotion(level, potion.getItem(), hit);
                case ThrownLingeringPotion l -> l.onHitAsPotion(level, potion.getItem(), hit);
                default -> {
                }
            }
        }
        level.levelEvent(2002, potion.blockPosition(), contents.getColor());
        potion.discard();
    }

    private static void poof(ServerLevel level, Entity e) {
        level.sendParticles(ParticleTypes.ITEM_SNOWBALL, e.getX(), e.getY(), e.getZ(), 3 + level.getRandom().nextInt(3),
                0.2, 0.2, 0.2, 0);
        e.discard();
    }

    /* One egg in 8 still hatches, a brood of four one time in 32 */
    private static void egg(ServerLevel level, ThrownEgg egg) {
        poof(level, egg);
        level.playSound(null, egg.getX(), egg.getY(), egg.getZ(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1, 2);
        RandomSource rand = level.getRandom();
        if (rand.nextInt(CHICK_ODDS) != 0) {
            return;
        }
        int n = rand.nextInt(BROOD_ODDS) == 0 ? BROOD : 1;
        for (int i = 0; i < n; i++) {
            Chicken chick = EntityTypes.CHICKEN.create(level, EntitySpawnReason.TRIGGERED);
            if (chick != null) {
                chick.setAge(AgeableMob.BABY_START_AGE);
                chick.snapTo(egg.getX(), egg.getY(), egg.getZ(), egg.getYRot(), 0);
                level.addFreshEntity(chick);
            }
        }
    }

    /* Anyone but its placer near the rim is thrown out of it */
    private void putOut(Player p, int radius) {
        if (p.getUUID().equals(placer) || p.isSpectator()) {
            return;
        }
        Vec3 d = p.position().subtract(centre().add(0, 0.5, 0));
        if (d.length() >= radius - PLAYER_RIM) {
            p.setDeltaMovement(d.normalize());
            p.hurtMarked = true;
        }
    }

    /* Monsters are pushed back out, wandering off; angry wolves are drawn in */
    private void turn(ServerLevel level, Entity e, double speed, boolean anyYaw) {
        Vec3 d = e.position().subtract(Vec3.atLowerCornerOf(getBlockPos())).normalize().scale(speed);
        e.setDeltaMovement(d.x, e.onGround() ? d.y : e.getDeltaMovement().y, d.z);
        RandomSource rand = level.getRandom();
        e.setYRot(anyYaw ? rand.nextInt(360) : e.getYRot() - YAW_JITTER + rand.nextInt(2 * YAW_JITTER + 1));
        e.hurtMarked = true;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }
}
