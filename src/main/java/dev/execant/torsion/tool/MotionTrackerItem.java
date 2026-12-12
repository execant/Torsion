/*
 * Motion tracker: names each creature along the holder's line of sight
 * within 32 blocks, the wither and the dragon at any range, and warns of
 * those hunting the holder, for 1 kJ a sweep
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class MotionTrackerItem extends ChargedToolItem {
    public static final double SWEEP = 128;
    public static final double RANGE = 32;
    private static final double STEP = 0.5;

    public MotionTrackerItem(Properties p) {
        super(p);
    }

    @Override
    protected boolean fire(ServerLevel level, Player player, ItemStack stack) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Set<LivingEntity> seen = new LinkedHashSet<>();
        for (double d = 1; d <= SWEEP; d += STEP) {
            Vec3 at = eye.add(look.scale(d));
            seen.addAll(level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 1, 1, 1)));
        }
        for (LivingEntity e : seen) {
            double dist = e.getEyePosition().distanceTo(eye);
            boolean boss = e instanceof WitherBoss || e instanceof EnderDragon;
            if (e instanceof Player || dist > RANGE && !boss) {
                continue;
            }
            Component name = e.getName().copy().withStyle(colour(e));
            player.sendSystemMessage(Component.translatable("message.torsion.motion_tracker", name,
                    String.format("%.2f", dist)));
            if (e instanceof Mob m && m.getTarget() == player) {
                player.sendSystemMessage(Component.translatable("message.torsion.motion_tracker.hunting")
                        .withStyle(ChatFormatting.RED));
            }
        }
        drain(stack, 1);
        return true;
    }

    private static ChatFormatting colour(LivingEntity e) {
        if (e instanceof EnderDragon) {
            return ChatFormatting.DARK_PURPLE;
        }
        if (e instanceof WitherBoss) {
            return ChatFormatting.DARK_GRAY;
        }
        if (e instanceof EnderMan || e instanceof ZombifiedPiglin) {
            return ChatFormatting.YELLOW;
        }
        MobCategory c = e.getType().getCategory();
        if (c == MobCategory.MONSTER) {
            return ChatFormatting.RED;
        }
        return c == MobCategory.MISC ? ChatFormatting.WHITE : ChatFormatting.GREEN;
    }
}
