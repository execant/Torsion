/*
 * Night vision from what is worn on the head, cleared when it comes off
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;

public final class NightSight {
    /*
     * Past the 200 ticks under which night vision flickers; ambient and
     * hidden, so a potion's own is never taken for it
     */
    private static final int TICKS = 220;

    private NightSight() {
    }

    /** True if {@code head}, worn, lets its wearer see in the dark. */
    public static boolean gives(ItemStack head) {
        return head.has(TorsionComponents.NIGHT_VISION)
                || head.getItem() instanceof NightVisionGogglesItem && TensionCoilItem.charge(head) > 0;
    }

    static void grant(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, TICKS, 0, true, false, false));
    }

    private static boolean ours(MobEffectInstance e) {
        return e.isAmbient() && !e.isVisible() && e.getDuration() <= TICKS;
    }

    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() != EquipmentSlot.HEAD || gives(event.getTo())) {
            return;
        }
        MobEffectInstance e = event.getEntity().getEffect(MobEffects.NIGHT_VISION);
        if (e != null && ours(e)) {
            event.getEntity().removeEffect(MobEffects.NIGHT_VISION);
        }
    }
}
