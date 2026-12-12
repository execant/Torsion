/*
 * Spring boots: jump higher, run faster and step up a block and a half
 * while the springs in their heels are wound
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.TensionCoilItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import org.jspecify.annotations.Nullable;

public final class SpringBootsItem extends ChargeableItem {
    /* One tick in this many takes a kJ */
    public static final int DRAIN_ODDS = 3200;
    /* Jump boost IV and speed III, as amplifiers */
    public static final int JUMP = 3;
    public static final int SPEED = 2;
    /* Steps up 1.45 blocks over the usual 0.6, save while sneaking */
    public static final double STEP = 0.85;
    private static final Identifier STEP_ID = Torsion.id("spring_boots_step");
    private static final int TICKS = 5;

    public SpringBootsItem(Properties p) {
        super(p.component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.FEET)
                .setEquipSound(SoundEvents.ARMOR_EQUIP_IRON)
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Torsion.id("spring_boots")))
                .build()));
    }

    /** True if {@code feet}, worn, springs its wearer along. */
    public static boolean works(ItemStack feet) {
        return feet.getItem() instanceof BedrockSpringBootsItem
                || feet.getItem() instanceof SpringBootsItem && TensionCoilItem.charge(feet) > 0;
    }

    static void bounce(LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, TICKS, JUMP, true, false, false));
        e.addEffect(new MobEffectInstance(MobEffects.SPEED, TICKS, SPEED, true, false, false));
        AttributeInstance step = e.getAttribute(Attributes.STEP_HEIGHT);
        if (e.isShiftKeyDown()) {
            step.removeModifier(STEP_ID);
        } else {
            step.addOrUpdateTransientModifier(
                    new AttributeModifier(STEP_ID, STEP, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getSlot() == EquipmentSlot.FEET && !works(event.getTo())) {
            event.getEntity().getAttribute(Attributes.STEP_HEIGHT).removeModifier(STEP_ID);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (slot != EquipmentSlot.FEET || !(owner instanceof LivingEntity e)) {
            return;
        }
        if (TensionCoilItem.charge(stack) <= 0) {
            e.getAttribute(Attributes.STEP_HEIGHT).removeModifier(STEP_ID);
            return;
        }
        bounce(e);
        if (level.getRandom().nextInt(DRAIN_ODDS) == 0) {
            drain(stack, 1);
            if (e instanceof Player p) {
                ready(stack, p);
            }
        }
    }
}
