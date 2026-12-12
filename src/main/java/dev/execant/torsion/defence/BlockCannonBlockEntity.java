/*
 * Block cannon: 64 kW and up, with no limit worth the name on its speed
 * or angle. It fires the first block it holds that its torque can
 * throw, a quarter of the speed times the block's density rounded up
 * to a power of two, as a falling block; buckets of fluid go as the
 * fluid, the bucket handed to a container beside it or dropped.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

public final class BlockCannonBlockEntity extends LaunchCannonBlockEntity {
    static final int LIMIT = 1000;
    static final int TORQUE_SHARE = 4;

    public BlockCannonBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BLOCK_CANNON.get(), pos, state);
    }

    @Override
    int maxSpeed(Drive in) {
        return in.power() < MIN_POWER ? 0 : LIMIT;
    }

    @Override
    int maxElevation(Drive in) {
        return in.power() < MIN_POWER ? 0 : LIMIT;
    }

    @Override
    double reach(Drive in) {
        return in.power() < MIN_POWER ? 0 : LIMIT;
    }

    @Override
    boolean fused() {
        return false;
    }

    /* Aiming at a point is the TNT cannon's alone; this one keeps its set aim */
    @Override
    void aim(Drive in) {
    }

    private static @Nullable BlockState payload(ItemStack stack) {
        if (stack.getItem() instanceof BlockItem b) {
            return b.getBlock().defaultBlockState();
        }
        if (stack.getItem() instanceof BucketItem b && b.getContent() != Fluids.EMPTY) {
            return b.getContent().defaultFluidState().createLegacyBlock();
        }
        return null;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return payload(stack) != null;
    }

    /* Rough densities by what the block is made of, water being 1 */
    double density(BlockState state) {
        if (state.is(Blocks.WATER)) {
            return 1;
        }
        if (state.is(Blocks.LAVA)) {
            return 3.1;
        }
        SoundType s = state.getSoundType(level, worldPosition, null);
        if (s == SoundType.METAL || s == SoundType.ANVIL || s == SoundType.NETHERITE_BLOCK || s == SoundType.COPPER) {
            return 7.9;
        }
        if (s == SoundType.WOOD || s == SoundType.NETHER_WOOD || s == SoundType.BAMBOO_WOOD
                || s == SoundType.CHERRY_WOOD) {
            return 0.7;
        }
        if (s == SoundType.WOOL || s == SoundType.SNOW || s == SoundType.GRASS || s == SoundType.MOSS) {
            return 0.3;
        }
        if (s == SoundType.SAND || s == SoundType.GRAVEL || s == SoundType.SOUL_SAND) {
            return 1.6;
        }
        return 2.5;
    }

    private static int ceilPow2(double v) {
        return v <= 1 ? 1 : Mth.smallestEncompassingPowerOfTwo((int) Math.ceil(v));
    }

    int torqueFor(BlockState state) {
        return ceilPow2(speed * density(state)) / TORQUE_SHARE;
    }

    @Override
    int loaded() {
        int torque = input().torque();
        return first(s -> {
            BlockState b = payload(s);
            return b != null && torque >= torqueFor(b);
        });
    }

    @Override
    boolean fire(ServerLevel level, Drive in, int slot) {
        BlockPos above = worldPosition.above();
        if (!level.getBlockState(above).isAir()) {
            return false;
        }
        ItemStack stack = removeItem(slot, 1);
        BlockState state = payload(stack);
        if (stack.getItem() instanceof BucketItem) {
            giveBack(level, new ItemStack(Items.BUCKET));
        }
        FallingBlockEntity block = FallingBlockEntity.fall(level, above, state);
        /* Falling fluids would leave a source in the barrel */
        level.setBlockAndUpdate(above, Blocks.AIR.defaultBlockState());
        block.setDeltaMovement(velocity());
        block.hurtMarked = true;
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 1, 0, 0, 0, 0);
        return true;
    }

    private void giveBack(ServerLevel level, ItemStack stack) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(worldPosition.relative(d)) instanceof Container c && put(c, stack)) {
                return;
            }
        }
        Vec3 m = muzzle();
        level.addFreshEntity(new ItemEntity(level, m.x, m.y, m.z, stack));
    }

    private static boolean put(Container c, ItemStack stack) {
        for (int i = 0; i < c.getContainerSize(); i++) {
            if (c.getItem(i).isEmpty() && c.canPlaceItem(i, stack)) {
                c.setItem(i, stack);
                return true;
            }
        }
        return false;
    }
}
