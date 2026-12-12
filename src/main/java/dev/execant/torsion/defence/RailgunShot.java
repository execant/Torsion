/*
 * Railgun shot: flies at 4 blocks a tick for up to 4 seconds, popping
 * as it goes, clearing loose blocks such as tall grass within 4 blocks
 * of its path and exploding all the way through water. Where it
 * strikes it breaks or wears blocks round it by its class, then strips
 * every living thing within 6 blocks of its effects and, players aside,
 * of what it holds and wears, deals its damage and throws it along the
 * shot's path. An explosive shell neither pops nor clears its way, and
 * where it strikes it bursts at strength 8, setting fires.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionDamage;
import dev.execant.torsion.registry.TorsionEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

public final class RailgunShot extends TurretShot {
    public static final double SPEED = 4;
    /* The weight an explosive shell is fired as */
    public static final int SHELL = -1;
    static final int LIFE = 80;
    /* Blocks within this of the strike are hit, bar the far corners */
    private static final int REACH = 3;
    private static final double SPLASH = 6;
    private static final int LOOSE_REACH = 4;
    private static final int FLOOD = 5;
    private static final float WATER_BLAST = 3;
    private static final int DROP_DELAY = 300;
    private static final float SHELL_BLAST = 8;

    private int weight;

    public RailgunShot(EntityType<? extends RailgunShot> type, Level level) {
        super(type, level);
    }

    public RailgunShot(ServerLevel level, BlockPos gun, Vec3 at, Vec3 velocity, @Nullable Entity owner,
            int weight) {
        this(TorsionEntities.RAILGUN_SHOT.get(), level);
        this.weight = weight;
        launch(gun, at, velocity, owner);
    }

    boolean shell() {
        return weight == SHELL;
    }

    @Override
    Turret turret() {
        return Turret.RAILGUN;
    }

    @Override
    int life() {
        return LIFE;
    }

    @Override
    boolean pass(ServerLevel level, BlockPos at) {
        if (weight != SHELL) {
            if (loose(level.getBlockState(at))) {
                flood(level, at, LOOSE_REACH);
            }
            level.explode(this, getX(), getY(), getZ(), 0, Level.ExplosionInteraction.NONE);
        }
        if (isInWater()) {
            level.explode(this, getX(), getY(), getZ(), WATER_BLAST, Level.ExplosionInteraction.TNT);
            level.sendParticles(ParticleTypes.BUBBLE, getX(), getY(), getZ(), 4, 0.25, 0.25, 0.25, 0.1);
        }
        return true;
    }

    @Override
    void burst(ServerLevel level) {
        if (weight == SHELL) {
            level.explode(this, getX(), getY(), getZ(), SHELL_BLAST, true, Level.ExplosionInteraction.TNT);
            return;
        }
        BlockPos c = blockPosition();
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.LAVA, getX(), getY(), getZ(), 40, 2, 2, 2, 0);
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-REACH, -REACH, -REACH), c.offset(REACH, REACH, REACH))) {
            int dx = p.getX() - c.getX();
            int dy = p.getY() - c.getY();
            int dz = p.getZ() - c.getZ();
            if (Math.abs(dx * dy * dz) < 9) {
                strike(level, p.immutable());
            }
        }
        DamageSource source = level.damageSources().source(TorsionDamage.RAILGUN, this, getOwner());
        float damage = RailgunRound.damage(weight);
        for (Entity e : level.getEntities(this, new AABB(position(), position()).inflate(SPLASH))) {
            if (e instanceof LivingEntity living) {
                hit(level, living, source, damage);
            } else if (e instanceof EndCrystal || e instanceof HangingEntity) {
                e.hurtServer(level, level.damageSources().generic(), damage);
            }
        }
    }

    private void strike(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (loose(s)) {
            flood(level, p, FLOOD);
        }
        if (weight >= 1 && fragile(s) || weight >= 2 && brittle(s) || weight >= 3 && wooden(s)
                || weight >= 4 && granular(s)) {
            flood(level, p, FLOOD);
        }
        if (weight >= 3 && s.is(Blocks.GRASS_BLOCK)) {
            if (weight >= 5) {
                level.destroyBlock(p, true);
            } else {
                level.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState());
            }
        } else if (weight >= 3 && s.is(Blocks.DIRT)) {
            wear(level, p, 3, 10, null);
        } else if (weight >= 5 && s.is(Blocks.STONE)) {
            wear(level, p, 2, 11, weight <= 12 ? Blocks.COBBLESTONE : null);
        } else if (weight >= 5 && (s.is(Blocks.COBBLESTONE) || s.is(Blocks.MOSSY_COBBLESTONE)
                || s.is(Blocks.COBBLESTONE_WALL))) {
            wear(level, p, 3, 12, null);
        }
        if (weight >= RailgunRound.HEAVIEST - 1 && !s.isAir() && s.getFluidState().isEmpty()
                && s.getDestroySpeed(level, p) >= 0 && !isRailgun(s)) {
            flood(level, p, weight == RailgunRound.HEAVIEST ? 6 : 3);
        }
    }

    /*
     * Breaks the block once it has taken {@code most} hits before this one, fewer from heavier classes: none
     * from class {@code light} on. It leaves {@code rubble} behind, or nothing but its drops.
     */
    private void wear(ServerLevel level, BlockPos p, int most, int light, @Nullable Block rubble) {
        int needed = Math.min(most, Math.max(0, light - weight));
        if (RailgunWear.hit(level, p) < needed) {
            return;
        }
        if (rubble != null) {
            level.setBlockAndUpdate(p, rubble.defaultBlockState());
        } else {
            level.destroyBlock(p, true);
        }
    }

    /* Breaks the block at {@code from} and every one like it joined to it within {@code reach} */
    private static void flood(ServerLevel level, BlockPos from, int reach) {
        Block block = level.getBlockState(from).getBlock();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(from);
        seen.add(from);
        while (!next.isEmpty()) {
            BlockPos p = next.poll();
            if (!level.getBlockState(p).is(block)) {
                continue;
            }
            level.destroyBlock(p, true);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (n.distSqr(from) <= reach * reach && seen.add(n)) {
                    next.add(n);
                }
            }
        }
    }

    private void hit(ServerLevel level, LivingEntity e, DamageSource source, float damage) {
        FrozenEffect.thaw(e);
        e.removeAllEffects();
        if (!(e instanceof Player)) {
            disarm(level, e);
        }
        if (e instanceof EnderDragon dragon) {
            dragon.hurt(level, dragon.head, level.damageSources().explosion(this, getOwner()), damage);
        } else {
            e.hurtServer(level, source, damage);
        }
        e.setDeltaMovement(getDeltaMovement().scale(weight / 15.0));
        e.hurtMarked = true;
    }

    private static void disarm(ServerLevel level, LivingEntity e) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() != EquipmentSlot.Type.HAND && slot.getType() != EquipmentSlot.Type.HUMANOID_ARMOR) {
                continue;
            }
            ItemStack held = e.getItemBySlot(slot);
            if (held.isEmpty()) {
                continue;
            }
            e.setItemSlot(slot, ItemStack.EMPTY);
            ItemEntity item = new ItemEntity(level, e.getX(), e.getY(), e.getZ(), held);
            item.setDeltaMovement(level.getRandom().nextGaussian() * 0.2, level.getRandom().nextGaussian() * 0.2,
                    level.getRandom().nextGaussian() * 0.2);
            item.setPickUpDelay(DROP_DELAY);
            level.addFreshEntity(item);
        }
    }

    private static boolean isRailgun(BlockState s) {
        return s.getBlock() instanceof TurretBlock t && t.turret() == Turret.RAILGUN;
    }

    /* What gives way to anything: tall grass, snow, vines and the like, but not fluids */
    private static boolean loose(BlockState s) {
        return !s.isAir() && s.canBeReplaced() && s.getFluidState().isEmpty();
    }

    private static boolean fragile(BlockState s) {
        return s.is(BlockTags.LEAVES) || s.is(BlockTags.SMALL_FLOWERS) || s.is(Blocks.SUGAR_CANE)
                || s.is(Blocks.LILY_PAD) || s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.RED_MUSHROOM)
                || s.is(BlockItemTags.SAPLINGS.block()) || s.is(Blocks.COBWEB) || s.is(Blocks.CACTUS)
                || s.is(BlockTags.FLOWER_POTS);
    }

    private static boolean brittle(BlockState s) {
        return s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(Blocks.GLOWSTONE)
                || s.is(Blocks.BROWN_MUSHROOM_BLOCK) || s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.MUSHROOM_STEM)
                || s.is(Blocks.LADDER) || s.is(BlockTags.ALL_SIGNS);
    }

    private static boolean wooden(BlockState s) {
        return s.is(BlockTags.LOGS) || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOODEN_FENCES)
                || s.is(BlockTags.WOOL) || s.is(Blocks.CRAFTING_TABLE) || s.is(BlockTags.WOODEN_DOORS)
                || s.is(Blocks.NETHERRACK);
    }

    private static boolean granular(BlockState s) {
        return s.is(BlockTags.SAND) || s.is(Blocks.GRAVEL) || s.is(Blocks.CLAY) || s.is(Blocks.SOUL_SAND);
    }
}
