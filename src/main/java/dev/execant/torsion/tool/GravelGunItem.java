/*
 * Gravel gun: fires gravel from the inventory at what is nearest along
 * its holder's gaze, far harder the further its spring is wound
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import java.util.List;

import dev.execant.torsion.gear.BedrockArmourItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.registry.TorsionDamage;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.phys.Vec3;

public final class GravelGunItem extends ChargedToolItem {
    public static final double REACH = 128;
    /* However well armoured, a creature loses this much of a shot, or all of a weaker one */
    private static final float SURE_DAMAGE = 10;
    /* What each piece of bedrock armour on a player lets through */
    private static final float BEDROCK_PASSES = 0.75F;

    public GravelGunItem(Properties p) {
        super(p);
    }

    /** The damage of a shot from a spring wound to {@code charge} kJ, climbing steeply past a few thousand. */
    public static float damage(int charge) {
        if (charge <= 1) {
            return Math.max(charge, 0);
        }
        double base = 1.0001 + Math.pow(charge, 0.1875) / 150000;
        return (float) (1 + 1.5 * Math.log(charge / 2) / Math.log(2) * Math.pow(base, charge));
    }

    /** The kJ a shot takes: one for each doubling of what the spring holds. */
    public static int cost(int charge) {
        return Math.max(1, 31 - Integer.numberOfLeadingZeros(1 + charge));
    }

    @Override
    protected boolean fire(ServerLevel level, Player player, ItemStack stack) {
        if (!player.hasInfiniteMaterials() && !player.getInventory().contains(s -> s.is(Items.GRAVEL))) {
            level.levelEvent(LevelEvent.SOUND_DISPENSER_FAIL, player.blockPosition(), 0);
            return false;
        }
        List<Entity> hit = nearestInSight(level, player, REACH, Entity.class, e -> target(player, e));
        if (hit.isEmpty()) {
            return false;
        }
        int charge = TensionCoilItem.charge(stack);
        for (Entity e : hit) {
            trace(level, player, e);
            strike(level, player, e, damage(charge));
        }
        if (!player.hasInfiniteMaterials()) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.GRAVEL), 1,
                    player.inventoryMenu.getCraftSlots());
        }
        drain(stack, cost(charge));
        return true;
    }

    /* Creatures, and players where they may be harmed; end crystals too, though not dragon parts */
    private static boolean target(Player player, Entity e) {
        if (e instanceof Player other) {
            return player.canHarmPlayer(other);
        }
        return e instanceof LivingEntity || e instanceof EndCrystal;
    }

    private static void trace(ServerLevel level, Player player, Entity e) {
        Vec3 from = player.getEyePosition().add(player.getLookAngle());
        Vec3 d = e.getBoundingBox().getCenter().subtract(from).normalize();
        ItemParticleOption flint = new ItemParticleOption(ParticleTypes.ITEM, Items.FLINT);
        for (float t = 0.1F; t < 2; t += 0.1F) {
            level.sendParticles(ParticleTypes.CRIT, from.x, from.y, from.z, 0, d.x, d.y, d.z, t);
            level.sendParticles(flint, from.x, from.y, from.z, 0, d.x, d.y, d.z, t);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GRAVEL_BREAK,
                SoundSource.PLAYERS, 1.5F, 2);
    }

    private static void strike(ServerLevel level, Player player, Entity e, float dmg) {
        DamageSource source = level.damageSources().source(TorsionDamage.GRAVEL_GUN, player);
        if (!(e instanceof LivingEntity l)) {
            e.hurtServer(level, source, dmg);
            return;
        }
        if (l instanceof Player) {
            dmg *= (float) Math.pow(BEDROCK_PASSES, BedrockArmourItem.pieces(l));
        }
        float floor = l.getHealth() - Math.min(SURE_DAMAGE, dmg);
        /* A creature the shot cannot touch at all, such as one in creative, is spared the sure damage */
        if (!l.hurtServer(level, source, dmg) || l.isDeadOrDying() || l.getHealth() <= floor) {
            return;
        }
        if (floor > 0) {
            l.setHealth(floor);
            return;
        }
        /* Left a sliver of health by its armour, it takes a second shot so the kill is the holder's */
        l.setHealth(0.01F);
        l.invulnerableTime = 0;
        l.hurtServer(level, source, dmg);
    }
}
