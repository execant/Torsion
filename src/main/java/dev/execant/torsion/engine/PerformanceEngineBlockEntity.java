/*
 * Performance engine: a gasoline engine that needs additives for its full
 * rating, runs hot, and is kept cool with water
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Overheat;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PerformanceEngineBlockEntity extends GasEngineBlockEntity {
    public static final int WATER_CAPACITY = 60_000;
    public static final int ADDITIVE_CAPACITY = FUEL_CAPACITY / Tank.BUCKET;
    public static final int MAX_TEMPERATURE = 240;
    /* Water boiled off to take a degree away */
    private static final int COOLING = 20;

    private int water;
    private final IntTank waterTank = new IntTank(() -> Fluids.WATER, () -> WATER_CAPACITY, () -> water,
            n -> water = n, this::setChanged);
    private int additives;

    public PerformanceEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PERFORMANCE_ENGINE.get(), pos, state);
    }

    /** Additive units one item of {@code stack} gives, or 0. */
    public static int additive(ItemStack stack) {
        if (stack.is(Items.REDSTONE)) {
            return 1;
        }
        if (stack.is(Items.GUNPOWDER)) {
            return 2;
        }
        return stack.is(Items.BLAZE_POWDER) ? 4 : 0;
    }

    /* Water comes in at the back, fuel from below */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == facing().getOpposite() ? waterTank : super.tank(side);
    }

    @Override
    public int water() {
        return water;
    }

    @Override
    public int additives() {
        return additives;
    }

    /* Without additives it runs no better than a gasoline engine */
    @Override
    protected int maxSpeed(ServerLevel level) {
        return (additives > 0 ? EngineType.PERFORMANCE : EngineType.GASOLINE).omega();
    }

    @Override
    protected int torque(ServerLevel level) {
        return (additives > 0 ? EngineType.PERFORMANCE : EngineType.GASOLINE).torque();
    }

    @Override
    protected void burn(ServerLevel level) {
        super.burn(level);
        if (additives > 0 && level.getRandom().nextInt(30) == 0) {
            additives--;
        }
    }

    @Override
    protected void refuel(ServerLevel level) {
        super.refuel(level);
        ItemStack stack = slots.getItem(1);
        int units = additive(stack);
        if (units > 0 && additives < ADDITIVE_CAPACITY) {
            stack.shrink(1);
            additives += units;
            slots.setChanged();
        }
    }

    /** Cooling while off, faster the hotter it is. */
    static int cooled(int t, int ambient) {
        int over = t - ambient;
        if (over > 300) {
            return t - over / 100;
        }
        if (over > 100) {
            return t - over / 50;
        }
        if (over > 40) {
            return t - over / 10;
        }
        return over > 4 ? t - over / 2 : ambient;
    }

    @Override
    protected void heat(ServerLevel level, int ambient) {
        temperature = Math.max(temperature, ambient);
        if (temperature > ambient && !running()) {
            temperature = cooled(temperature, ambient);
        }
        if (!output().isZero()) {
            temperature++;
            if (water > 0 && temperature > ambient) {
                water = Math.max(0, water - COOLING);
                temperature--;
            }
            smoke(level);
        }
        if (temperature > MAX_TEMPERATURE) {
            Overheat.blowUp(level, worldPosition, 6.0F, true, 27);
        }
    }

    /* Warning signs past half and four fifths of the limit */
    private void smoke(ServerLevel level) {
        double x = worldPosition.getX() + 0.5;
        double y = worldPosition.getY() + 1.05;
        double z = worldPosition.getZ() + 0.5;
        if (temperature * 5 > MAX_TEMPERATURE * 4) {
            level.sendParticles(ParticleTypes.SMOKE, x, y, z, 7, 0.4, 0, 0.4, 0);
            if (level.getRandom().nextInt(3) == 0) {
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        } else if (temperature * 2 > MAX_TEMPERATURE && level.getRandom().nextInt(10) == 0) {
            level.sendParticles(ParticleTypes.SMOKE, x, y, z, 1, 0, 0, 0, 0);
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        int added = Tank.pour(stack, Items.WATER_BUCKET, water, WATER_CAPACITY);
        if (added == 0) {
            return super.use(stack, player, hand);
        }
        water += added;
        Tank.swap(player, hand, stack, Items.BUCKET);
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("water", water);
        out.putInt("additives", additives);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = Math.clamp(in.getIntOr("water", 0), 0, WATER_CAPACITY);
        additives = Math.clamp(in.getIntOr("additives", 0), 0, ADDITIVE_CAPACITY);
    }
}
