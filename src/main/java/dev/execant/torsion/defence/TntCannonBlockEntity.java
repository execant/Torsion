/*
 * TNT cannon: 64 kW and up. It can be set as fast as the square root of
 * its power over 67.5, and as steep as twice the angle whose sine is its
 * torque over 32768 Nm, all the way up past that. Aimed at a point, it
 * reaches as far as its top speed carries at 45 degrees, sets a 50 tick
 * fuse, and helps its TNT keep its way in the air.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TntCannonBlockEntity extends LaunchCannonBlockEntity {
    static final double TORQUE_CAP = 32768;
    static final double POWER_PER_SPEED_SQUARED = 67.5;
    static final double GRAVITY = 9.81;
    static final int MIN_FUSE = 5;
    static final int AIMED_FUSE = 50;
    static final int AIM_START = 10;
    /* Fitted to how far its TNT carries: an effective gravity growing with the distance across and up */
    static final double FIT_G = 8.4695;
    static final double FIT_G_POWER = 0.2701;
    static final double FIT_RISE = 0.8951;
    static final double FIT_RISE_POWER = 0.0601;
    /* What TNT keeps of its sideways speed, given back to that in flight it fired */
    static final double DRAG = 0.8698;
    static final int HELP_RANGE = 256;

    public TntCannonBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.TNT_CANNON.get(), pos, state);
    }

    @Override
    int maxSpeed(Drive in) {
        return (int) Math.sqrt(in.power() / POWER_PER_SPEED_SQUARED);
    }

    @Override
    int maxElevation(Drive in) {
        if (in.torque() > TORQUE_CAP) {
            return MAX_ELEVATION;
        }
        return Math.min(MAX_ELEVATION, 2 * (int) Math.ceil(Math.toDegrees(Math.asin(in.torque() / TORQUE_CAP))));
    }

    @Override
    double reach(Drive in) {
        double up = maxSpeed(in) * Math.sin(Math.toRadians(45));
        return up * up / GRAVITY;
    }

    @Override
    boolean fused() {
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(Items.TNT);
    }

    @Override
    int loaded() {
        return first(s -> s.is(Items.TNT));
    }

    @Override
    public int signal() {
        return loaded() < 0 ? 15 : 0;
    }

    /* The slowest speed, from 11 up, at which the steeper of the two arcs reaches the target */
    @Override
    void aim(Drive in) {
        double dx = target.getX() - worldPosition.getX() - 0.5;
        double dy = target.getY() - worldPosition.getY() - 1;
        double dz = target.getZ() - worldPosition.getZ() - 0.5;
        double across = Math.sqrt(dx * dx + dz * dz);
        double g = FIT_G * Math.pow(across, FIT_G_POWER);
        if (dy > 0) {
            g *= FIT_RISE * Math.pow(dy, FIT_RISE_POWER);
        }
        speed = AIM_START;
        elevation = 0;
        while (elevation <= 0) {
            speed++;
            double v2 = (double) speed * speed;
            double root = Math.sqrt(v2 * v2 - g * (g * across * across + 2 * dy * v2));
            elevation = (int) Math.toDegrees(Math.atan((v2 + root) / (g * across)));
            azimuth = (int) Math.toDegrees(Math.atan2(dz, dx));
        }
    }

    @Override
    boolean fire(ServerLevel level, Drive in, int slot) {
        removeItem(slot, 1);
        RandomSource rand = level.getRandom();
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS,
                0.7F + 3.6F * rand.nextFloat(), 0.1F * rand.nextFloat());
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        Vec3 m = muzzle();
        PrimedTnt tnt = new PrimedTnt(level, m.x, m.y - 1.0 / 16, m.z, null);
        tnt.setFuse(aimed ? AIMED_FUSE : Math.max(MIN_FUSE, fuse));
        tnt.setDeltaMovement(velocity());
        level.addFreshEntity(tnt);
        return true;
    }

    /* Aimed, it takes back the air's drag from TNT still flying, and stops it sliding once down */
    @Override
    void volleyed(ServerLevel level) {
        if (!aimed) {
            return;
        }
        for (PrimedTnt tnt : level.getEntitiesOfClass(PrimedTnt.class, new AABB(worldPosition).inflate(HELP_RANGE))) {
            Vec3 v = tnt.getDeltaMovement();
            tnt.setDeltaMovement(tnt.onGround() ? new Vec3(0, v.y, 0) : new Vec3(v.x / DRAG, v.y, v.z / DRAG));
            tnt.hurtMarked = true;
        }
    }
}
