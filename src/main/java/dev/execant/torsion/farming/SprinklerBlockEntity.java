/*
 * Sprinkler: rains water from the pipe above it over the ground below,
 * wetting farmland, hurrying plants and putting out fires
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SprinklerBlockEntity extends BlockEntity implements Ranged, FluidPort {
    public static final int CAPACITY = 180;
    /* Water used each tick it sprays */
    static final int USE = 3;
    /* Reach grows a block for each PRESSURE_STEP pascals in the pipe above, up to MAX_RANGE */
    static final int PRESSURE_STEP = 80;
    public static final int MAX_RANGE = 8;
    /* How far down a column it looks for something to water, and how often it looks again */
    static final int DEPTH = 12;
    static final int SURVEY = 20;

    /* One chance in this many ticks per column, times the column's distance factor */
    private static final int FIRE_CHANCE = 20;
    private static final int FARMLAND_CHANCE = 15;
    private static final int GROW_CHANCE = 80;

    private enum Effect { FIRE, FARMLAND, GROW }

    private record Target(BlockPos pos, Effect effect, float factor) {
    }

    private int water;
    private int pressure;
    private int age = SURVEY;
    private final List<Target> targets = new ArrayList<>();
    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);

    public SprinklerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SPRINKLER.get(), pos, state);
    }

    public int water() {
        return water;
    }

    @Override
    public int range() {
        return Math.min(pressure / PRESSURE_STEP, MAX_RANGE);
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == null || side == Direction.UP ? tank : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SprinklerBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (level.getBlockEntity(worldPosition.above()) instanceof FluidPipeBlockEntity pipe
                && pipe.fluid().isSame(Fluids.WATER) && pipe.amount() > 0) {
            pressure = pipe.pressure();
        }
        int range = range();
        if (range <= 0 || water < USE) {
            return;
        }
        if (++age >= SURVEY) {
            age = 0;
            survey(level, range);
        }
        RandomSource r = level.getRandom();
        for (Target t : targets) {
            spray(level, t, r);
        }
        water -= USE;
        setChanged();
        for (int i = 0; i < range; i++) {
            level.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5 + (r.nextDouble() * 2 - 1) * range,
                    worldPosition.getY() + 0.3, worldPosition.getZ() + 0.5 + (r.nextDouble() * 2 - 1) * range,
                    1, 0, 0, 0, 0);
        }
    }

    private static boolean grows(BlockState s) {
        return s.is(BlockTags.CROPS) || s.is(Blocks.COCOA) || s.is(Blocks.NETHER_WART)
                || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE)
                || s.is(Blocks.BAMBOO);
    }

    /*
     * Each column down from its own level to the first block that stops water: farmland, fire, cactus, cane,
     * saplings and opaque blocks other than leaves. Nearer columns get their water up to twice as often,
     * the farthest half as often.
     */
    private void survey(ServerLevel level, int range) {
        targets.clear();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -range; dx <= range; dx++) {
            for (int dz = -range; dz <= range; dz++) {
                float factor = 0.5F + 1.5F * (dx * dx + dz * dz) / (range * range);
                for (int dy = 0; dy < DEPTH; dy++) {
                    p.set(worldPosition.getX() + dx, worldPosition.getY() - dy, worldPosition.getZ() + dz);
                    BlockState s = level.getBlockState(p);
                    if (s.isAir() || p.equals(worldPosition)) {
                        continue;
                    }
                    if (s.is(BlockTags.FIRE)) {
                        targets.add(new Target(p.immutable(), Effect.FIRE, factor));
                        break;
                    }
                    if (s.getBlock() instanceof FarmlandBlock) {
                        targets.add(new Target(p.immutable(), Effect.FARMLAND, factor));
                        break;
                    }
                    if (s.getBlock() instanceof SaplingBlock) {
                        s.randomTick(level, p.immutable(), level.getRandom());
                        break;
                    }
                    if (grows(s)) {
                        targets.add(new Target(p.immutable(), Effect.GROW, factor));
                        if (s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE)) {
                            break;
                        }
                    }
                    if (s.isSolidRender() && !s.is(BlockTags.LEAVES)) {
                        break;
                    }
                }
            }
        }
    }

    private static boolean chance(RandomSource r, int odds, float factor) {
        return r.nextInt(Math.max(1, (int) (odds * factor))) == 0;
    }

    private static void spray(ServerLevel level, Target t, RandomSource r) {
        BlockState s = level.getBlockState(t.pos());
        switch (t.effect()) {
            case FIRE -> {
                if (s.is(BlockTags.FIRE) && chance(r, FIRE_CHANCE, t.factor())) {
                    level.removeBlock(t.pos(), false);
                    level.playSound(null, t.pos(), SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                            0.6F + 0.4F * r.nextFloat(), 0.5F + 0.5F * r.nextFloat());
                }
            }
            case FARMLAND -> {
                if (s.getBlock() instanceof FarmlandBlock
                        && s.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE
                        && chance(r, FARMLAND_CHANCE, t.factor())) {
                    level.setBlock(t.pos(), s.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE),
                            Block.UPDATE_CLIENTS);
                }
            }
            case GROW -> {
                if (grows(s) && chance(r, GROW_CHANCE, t.factor())) {
                    s.randomTick(level, t.pos(), r);
                }
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("water", water);
        out.putInt("pressure", pressure);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        pressure = Math.max(0, in.getIntOr("pressure", 0));
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
