/*
 * Vacuum: draws loose items the holder has room for, and experience,
 * from 8 blocks around; crouching, it empties the container looked at
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class VacuumItem extends ChargedToolItem {
    public static final double RANGE = 8;
    public static final double REACH = 5;

    public VacuumItem(Properties p) {
        super(p);
    }

    @Override
    protected boolean fire(ServerLevel level, Player player, ItemStack stack) {
        if (player.isShiftKeyDown()) {
            spill(level, player);
            drain(stack, 2);
            return true;
        }
        AABB box = player.getBoundingBox().inflate(RANGE);
        Inventory inv = player.getInventory();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (inv.getFreeSlot() >= 0 || inv.getSlotWithRemainingSpace(e.getItem()) >= 0) {
                pull(player, e);
            }
        }
        for (ExperienceOrb e : level.getEntitiesOfClass(ExperienceOrb.class, box)) {
            pull(player, e);
        }
        drain(stack, 1);
        return true;
    }

    /* Harder the nearer, as the inverse of the distance, and lifted when below the holder */
    private static void pull(Player player, Entity e) {
        Vec3 d = player.position().subtract(e.position());
        double r = Math.max(d.length(), 0.5);
        Vec3 v = d.scale(0.5 / (r * r));
        if (e.getY() < player.getY()) {
            v = v.add(0, 0.1, 0);
        }
        e.setDeltaMovement(e.getDeltaMovement().add(v));
        e.hurtMarked = true;
    }

    private static void spill(ServerLevel level, Player player) {
        HitResult hit = player.pick(REACH, 1, false);
        if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = b.getBlockPos();
            if (level.getBlockEntity(pos) instanceof Container c) {
                Containers.dropContents(level, pos, c);
            }
        }
    }
}
