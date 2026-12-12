/*
 * Fireball launcher: drawn like a bow, it looses a fireball whose blast
 * grows with how long it was held
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.TensionCoilItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class FireballLauncherItem extends ChargeableItem {
    /* Seconds held for each explosion power from 1 to 8; creative holds count double, crouching there four times */
    private static final float[] HOLD = {0.1F, 0.25F, 0.5F, 1, 2, 3, 5, 8};
    private static final double SPEED = 0.2;
    /* One shot in this many uses up a fire charge */
    private static final int CHARGE_ODDS = 3;

    public FireballLauncherItem(Properties p) {
        super(p);
    }

    public static int power(float seconds) {
        int n = 0;
        while (n < HOLD.length && seconds >= HOLD[n]) {
            n++;
        }
        return n;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel && !ready(stack, player) || TensionCoilItem.charge(stack) <= 0) {
            return InteractionResult.FAIL;
        }
        if (!player.hasInfiniteMaterials() && !player.getInventory().contains(s -> s.is(Items.FIRE_CHARGE))) {
            return InteractionResult.FAIL;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player)) {
            return false;
        }
        float seconds = (getUseDuration(stack, entity) - remaining) / 20F;
        if (player.hasInfiniteMaterials()) {
            seconds *= player.isShiftKeyDown() ? 4 : 2;
        }
        int power = power(seconds);
        Vec3 look = player.getLookAngle();
        Vec3 at = player.getEyePosition().add(look.scale(2));
        LargeFireball ball = new LargeFireball(server, player, look, power);
        ball.setPos(at.x, at.y, at.z);
        ball.accelerationPower = SPEED;
        ball.setDeltaMovement(look.scale(SPEED));
        server.addFreshEntity(ball);
        server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GHAST_SHOOT,
                SoundSource.PLAYERS, 1, 1);
        if (!player.hasInfiniteMaterials() && server.getRandom().nextInt(CHARGE_ODDS) == 0) {
            player.getInventory().clearOrCountMatchingItems(s -> s.is(Items.FIRE_CHARGE), 1,
                    player.inventoryMenu.getCraftSlots());
        }
        drain(stack, Math.max(1, power / 2));
        return true;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }
}
