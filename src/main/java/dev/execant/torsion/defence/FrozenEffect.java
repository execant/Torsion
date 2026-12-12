/*
 * Frozen: what the freeze gun's shots leave on living things. They
 * cannot walk or jump, never take fall damage and do not despawn. Milk
 * does not thaw them; only the laser gun's beam, or time, does.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.registry.TorsionEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.event.entity.living.MobDespawnEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

public final class FrozenEffect extends MobEffect {
    public static final int COLOUR = 0x289EFF;
    /* Set while the laser gun thaws something, the one removal let through */
    private static boolean thawing;

    public FrozenEffect() {
        super(MobEffectCategory.HARMFUL, COLOUR);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, Torsion.id("frozen_still"), -1,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, Torsion.id("frozen_grounded"), -1,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        mob.resetFallDistance();
        return true;
    }

    public static void thaw(LivingEntity e) {
        thawing = true;
        try {
            e.removeEffect(TorsionEffects.FROZEN);
        } finally {
            thawing = false;
        }
    }

    public static void keep(MobEffectEvent.Remove event) {
        if (!thawing && event.getEffect().is(TorsionEffects.FROZEN.getKey())) {
            event.setCanceled(true);
        }
    }

    public static void stay(MobDespawnEvent event) {
        if (event.getEntity().hasEffect(TorsionEffects.FROZEN)) {
            event.setResult(MobDespawnEvent.Result.DENY);
        }
    }
}
