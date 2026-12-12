/*
 * Item refresher: keeps loose items around it from despawning, and sets
 * them hopping so they are seen to be kept
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RefresherBlockEntity extends DriveBlockEntity implements Ranged {
    static final long MIN_POWER = 16384;
    /* Range grows a block for each FALLOFF watts past the least, from 4 up to MAX_RANGE */
    static final int RANGE = 4;
    static final long FALLOFF = 1024;
    static final int MAX_RANGE = 128;
    /* Items are held this many ticks short of despawning */
    static final int MARGIN = 20;
    static final double HOP = 0.4;

    public RefresherBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ITEM_REFRESHER.get(), pos, state);
    }

    static int range(long power) {
        return (int) Math.min(RANGE + (power - MIN_POWER) / FALLOFF, MAX_RANGE);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        AABB box = new AABB(worldPosition).inflate(range(in.power()));
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box, ItemEntity::isAlive)) {
            /* Age cannot be set back, so the lifespan is pushed on ahead of it instead */
            if (e.getAge() > e.lifespan - MARGIN) {
                e.lifespan = e.getAge() + MARGIN;
            }
            if (e.onGround()) {
                Vec3 v = e.getDeltaMovement();
                e.setDeltaMovement(v.x, HOP, v.z);
                e.hurtMarked = true;
            }
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int range() {
        return input().power() < MIN_POWER ? 0 : range(input().power());
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
