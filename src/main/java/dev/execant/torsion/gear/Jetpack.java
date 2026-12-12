/*
 * Jetpacks: flight on ethanol or jet fuel, worn alone or built into a
 * steel or bedrock chestplate, with wings, a gas turbine and cooling fins
 * to fit on the engineering bench
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

/** A jetpack, bare or built into the chestplate {@link #plate()} gives back. */
public interface Jetpack extends FuelHolder {
    int CAPACITY = 30000;

    /** The chestplate the pack is built into, or air for a bare pack. */
    Item plate();

    /** The ingots its wings are made of. */
    Item ingot();

    /** Fuel it burns for each unit a bare pack would. */
    default int thirst() {
        return 1;
    }

    @Override
    default int capacity() {
        return CAPACITY;
    }

    @Override
    default boolean accepts(Fluid fluid) {
        return FuelHolder.burns(fluid);
    }

    /** How a pack that looks like {@code asset} is worn: on the chest, swapped in by use. */
    static Equippable worn(String asset, Holder<SoundEvent> sound) {
        return Equippable.builder(EquipmentSlot.CHEST).setEquipSound(sound)
                .setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Torsion.id(asset))).build();
    }

    static boolean jetFuelled(ItemStack pack) {
        return FuelHolder.fuel(pack).getFluid().isSame(TorsionFluids.JET_FUEL.source().get());
    }

    static boolean winged(ItemStack pack) {
        return pack.getOrDefault(TorsionComponents.PACK_WINGS, false);
    }

    /** Folds or spreads the wings of {@code pack} if it has any and {@code p} sneaks, returning whether it did. */
    static boolean foldWings(Player p, ItemStack pack) {
        if (!p.isShiftKeyDown() || !pack.has(TorsionComponents.PACK_WINGS)) {
            return false;
        }
        pack.set(TorsionComponents.PACK_WINGS, !winged(pack));
        return true;
    }

    /*
     * Lift and push for the keys {@code p} holds, worked out wherever its body moves:
     * the client for the player and what it steers, the server for what it rides unsteered.
     * Push is a key's thrust squared each tick; lift tops out at 1.25 blocks a tick, 3 on jet fuel.
     */
    static void fly(Player p, ItemStack pack, Input keys) {
        Entity body = p.getVehicle() != null ? p.getVehicle() : p;
        if (!body.isLocalInstanceAuthoritative()) {
            return;
        }
        boolean hover = keys.jump() && keys.shift();
        boolean jet = jetFuelled(pack);
        boolean riding = body != p;
        Vec3 v = body.getDeltaMovement();
        if (keys.jump() && (!hover || !body.onGround() && v.y < 0) && FuelHolder.amount(pack) > 0) {
            double vy;
            if (hover) {
                vy = v.y > 0 ? Math.max(v.y * 0.75, 0) : Math.min(v.y + 0.15, 0);
            } else {
                double top = jet ? 3 : 1.25;
                double lift = v.y > 0 ? Math.min(0.2, Math.max(0.05, (top - v.y) * 0.25)) : 0.2;
                boolean straight = !keys.forward() && !keys.backward() && !keys.left() && !keys.right();
                lift *= (jet && straight ? 1.5 : 1) * (riding ? 1.5 : 1);
                vy = Math.min(v.y + lift, top);
            }
            body.setDeltaMovement(v.x, vy, v.z);
            float thrust = thrust(pack, hover, jet, riding);
            double strafe = (keys.left() ? 1 : 0) - (keys.right() ? 1 : 0);
            double ahead = (keys.forward() ? 1 : 0) - (keys.backward() ? 1 : 0);
            if (strafe != 0 || ahead != 0) {
                body.moveRelative(thrust, new Vec3(strafe * thrust, 0, ahead * thrust));
            }
        }
        if (!riding && winged(pack) && !hover && !p.isSleeping() && body.getDeltaMovement().y < 0) {
            glide(p, keys.shift());
        }
    }

    private static float thrust(ItemStack pack, boolean hover, boolean jet, boolean riding) {
        float t = winged(pack) ? 0.15F : hover ? 0.05F : 0.1F;
        if (jet && pack.has(TorsionComponents.PACK_TURBINE)) {
            t *= hover ? 2 : 4;
        }
        return t * (jet ? 1.25F : 1) * (riding ? 1.25F : 1);
    }

    /* Spread wings brake a fall, harder the slower it is and the flatter the wearer looks, and carry it ahead */
    private static void glide(Player p, boolean sneak) {
        Vec3 v = p.getDeltaMovement();
        double flat = Math.cos(Math.toRadians(p.getXRot()));
        double ahead = p.onGround() ? 0 : 0.05 * flat;
        double yaw = Math.toRadians(p.getYHeadRot());
        p.setDeltaMovement(v.x - Math.sin(yaw) * ahead, v.y * brake(v.y, sneak, flat),
                v.z + Math.cos(yaw) * ahead);
    }

    private static double brake(double vy, boolean sneak, double flat) {
        double d = vy <= -2 ? 0.0625 : vy <= -1 ? 0.125 : vy <= -0.5 ? 0.25 : 0.5;
        return 1 - d * (sneak ? 0.125 : 1) * flat;
    }

    /** The server's part, each tick the pack is worn: fuel, fall, the flight kick, and what goes up in flames. */
    static void serve(ServerPlayer p, ItemStack pack) {
        ServerLevel level = p.level();
        Input keys = p.getLastClientInput();
        boolean fuelled = FuelHolder.amount(pack) > 0;
        Difficulty difficulty = level.getDifficulty();
        if (fuelled && !pack.has(TorsionComponents.PACK_FINS) && (p.isInLava() && difficulty != Difficulty.PEACEFUL
                || p.isOnFire() && keys.jump() && difficulty.getId() >= Difficulty.NORMAL.getId())) {
            explode(level, p, pack);
            return;
        }
        if (keys.jump() && fuelled && difficulty != Difficulty.PEACEFUL && p.getRandom().nextInt(4) == 0) {
            ignite(level, p.blockPosition(), p.getRandom());
        }
        fly(p, pack, keys);
        boolean hover = keys.jump() && keys.shift();
        Vec3 v = p.getKnownMovement();
        if (keys.jump() && (!hover || !p.onGround() && v.y < 0)) {
            burn(p, pack, keys, hover);
            if (FuelHolder.amount(pack) > 0) {
                p.fallDistance = -2;
                if (p.getVehicle() != null) {
                    p.getVehicle().fallDistance = p.fallDistance;
                }
                p.connection.resetFlyingTicks();
                roar(level, p, pack);
            }
        }
        if (winged(pack) && !hover && !p.isSleeping() && v.y < 0) {
            double flat = Math.cos(Math.toRadians(p.getXRot()));
            p.fallDistance *= brake(v.y, keys.shift(), flat) * (keys.shift() ? 0.999 : 0.9);
        }
    }

    /* One unit every other tick to rise, two to hover, one more for each direction held */
    private static void burn(ServerPlayer p, ItemStack pack, Input keys, boolean hover) {
        if (p.hasInfiniteMaterials() || p.level().getGameTime() % 2 != 0) {
            return;
        }
        int n = p.getAbilities().flying ? 0 : hover ? 2 : 1;
        for (boolean k : new boolean[] {keys.forward(), keys.backward(), keys.left(), keys.right()}) {
            n += k ? 1 : 0;
        }
        FuelHolder.drain(pack, n * ((Jetpack) pack.getItem()).thirst());
    }

    private static void roar(ServerLevel level, Player p, ItemStack pack) {
        if (level.getGameTime() % 4 != 0) {
            return;
        }
        float pitch = 1 + 0.5F * (float) Math.sin(level.getGameTime() * 0.2);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BLAZE_BURN, SoundSource.PLAYERS, 0.75F, pitch);
        if (jetFuelled(pack) && pack.has(TorsionComponents.PACK_TURBINE)) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS,
                    0.15F, 1);
        }
    }

    /* Spilled fuel within a block across and two below catches */
    private static void ignite(ServerLevel level, BlockPos feet, RandomSource r) {
        BlockPos at = feet.offset(r.nextInt(3) - 1, -r.nextInt(3), r.nextInt(3) - 1);
        BlockPos above = at.above();
        if (FuelHolder.burns(level.getFluidState(at).getType()) && level.getBlockState(above).isAir()) {
            level.setBlockAndUpdate(above, BaseFireBlock.getState(level, above));
        }
    }

    /* Uncooled fuel goes off: the pack is lost, the plate under it left, the wearer thrown clear */
    private static void explode(ServerLevel level, ServerPlayer p, ItemStack pack) {
        Item plate = ((Jetpack) pack.getItem()).plate();
        p.setItemSlot(EquipmentSlot.CHEST, plate == Items.AIR ? ItemStack.EMPTY
                : BedrockGear.stack(plate, level.registryAccess()));
        level.explode(p, p.getX(), p.getY(), p.getZ(), 2, Level.ExplosionInteraction.TNT);
        double a = p.getRandom().nextDouble() * Math.PI * 2;
        p.push(4 * Math.cos(a), 1.25, 4 * Math.sin(a));
        p.hurtMarked = true;
    }
}
