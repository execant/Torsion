/*
 * What is left when a shaft or gear gives way
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

final class Failure {
    private static final int FRAGMENT_CHANCE = 24;

    private Failure() {
    }

    static ItemStack burstFragment(ShaftMaterial m) {
        return switch (m) {
            case WOOD -> new ItemStack(TorsionItems.SAWDUST.get());
            case STONE -> new ItemStack(Items.GRAVEL);
            case STEEL, TUNGSTEN -> new ItemStack(TorsionItems.SCRAP.get());
            case DIAMOND -> new ItemStack(Items.DIAMOND);
            case BEDROCK -> new ItemStack(TorsionItems.BEDROCK_DUST.get());
        };
    }

    private static ItemStack snapFragment(ShaftMaterial m) {
        return switch (m) {
            case WOOD -> new ItemStack(Items.STICK);
            case STONE -> new ItemStack(Items.COBBLESTONE);
            case STEEL, TUNGSTEN -> new ItemStack(TorsionItems.part(GearPart.ROD, ShaftMaterial.STEEL));
            case DIAMOND -> new ItemStack(Items.DIAMOND);
            case BEDROCK -> new ItemStack(TorsionItems.BEDROCK_DUST.get());
        };
    }

    /** Gears straining at their limit: a spark and a faint sound each tick. */
    static void grind(ServerLevel level, BlockPos pos, SoundEvent sound) {
        level.sendParticles(ParticleTypes.CRIT, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1,
                0.5, 0.5, 0.5, 0.1);
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 0.1F, 1.0F);
    }

    /** A shaft of {@code m} has just failed in place. */
    static void shaft(ServerLevel level, BlockPos pos, ShaftMaterial m, boolean overspeed) {
        if (overspeed) {
            burst(level, pos, burstFragment(m));
        } else {
            level.playSound(null, pos, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            shed(level, pos, snapFragment(m));
        }
    }

    /** Overspeed: a small explosion that sometimes throws a fragment upward. */
    private static void burst(ServerLevel level, BlockPos pos, ItemStack fragment) {
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F,
                Level.ExplosionInteraction.BLOCK);
        RandomSource rand = level.getRandom();
        if (rand.nextInt(FRAGMENT_CHANCE) == 0) {
            throwItem(level, pos, 1.25, fragment, 0.4 + 0.6 * rand.nextFloat());
        }
    }

    /** Overtorque: the part snaps and sometimes drops a piece. */
    private static void shed(ServerLevel level, BlockPos pos, ItemStack fragment) {
        RandomSource rand = level.getRandom();
        if (rand.nextInt(FRAGMENT_CHANCE) == 0) {
            throwItem(level, pos, 1.0, fragment, rand.nextFloat() / 5);
        }
    }

    /** A gear stage destroys its block and leaves one fragment per ratio step. */
    static void shatter(ServerLevel level, BlockPos pos, ItemStack fragment, int count) {
        /* Gone before the blast, or the explosion would drop it whole */
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 1.0F,
                Level.ExplosionInteraction.BLOCK);
        for (int i = 0; i < count; i++) {
            Block.popResource(level, pos.above(), fragment.copy());
        }
    }

    private static void throwItem(ServerLevel level, BlockPos pos, double dy, ItemStack stack, double vy) {
        RandomSource rand = level.getRandom();
        ItemEntity e = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + dy, pos.getZ() + 0.5, stack,
                rand.nextFloat() / 5, vy, rand.nextFloat() / 5);
        level.addFreshEntity(e);
    }
}
