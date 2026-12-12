/*
 * Lawn sprinkler: a turning head fed from the pipe below that waters the
 * ground round it, hurries plants and puts out fires, and at high
 * pressure hurts what stands in its spray
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class LawnSprinklerBlockEntity extends BlockEntity implements Ranged, FluidPort {
    public static final int CAPACITY = 5;
    static final int USE = 1;
    static final int PRESSURE_STEP = 80;
    public static final int MAX_RANGE = 8;
    /* Pressure in the pipe below past which the spray hurts what it hits */
    public static final int HURTING_PRESSURE = 800000;
    /* How far down from its own level it reaches, and the spots it tries each tick */
    static final int DEPTH = 4;
    static final int TRIES = 3;
    /* Odds, out of 18, of each reach a growth try is made at: 1 to 4 blocks, or its full reach */
    private static final int[] REACH_WEIGHTS = {8, 5, 3, 1, 1};
    private static final int REACH_TOTAL = 18;

    private int water;
    private int pressure;
    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);

    public LawnSprinklerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.LAWN_SPRINKLER.get(), pos, state);
    }

    public int water() {
        return water;
    }

    public int pressure() {
        return pressure;
    }

    @Override
    public int range() {
        return Math.min(pressure / PRESSURE_STEP, MAX_RANGE);
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == null || side == Direction.DOWN ? tank : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, LawnSprinklerBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (level.getBlockEntity(worldPosition.below()) instanceof FluidPipeBlockEntity pipe
                && pipe.fluid().isSame(Fluids.WATER) && pipe.amount() > 0) {
            pressure = pipe.pressure();
        }
        int range = range();
        if (range <= 0 || water < USE) {
            return;
        }
        RandomSource r = level.getRandom();
        for (int i = 0; i < TRIES; i++) {
            grow(level, r);
            douse(level, r, range);
        }
        if (pressure > HURTING_PRESSURE) {
            hurt(level, range);
        }
        water -= USE;
        setChanged();
        double a = level.getGameTime() * 0.4;
        for (int i = 0; i < 3; i++) {
            double t = a + i * Math.PI * 2 / 3;
            level.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5 + Math.sin(t) * range * 0.6,
                    worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5 + Math.cos(t) * range * 0.6,
                    2, 0.3, 0.1, 0.3, 0);
        }
    }

    private int reach(RandomSource r) {
        int n = r.nextInt(REACH_TOTAL);
        for (int i = 0; i < REACH_WEIGHTS.length; i++) {
            n -= REACH_WEIGHTS[i];
            if (n < 0) {
                return i < REACH_WEIGHTS.length - 1 ? i + 1 : MAX_RANGE;
            }
        }
        return MAX_RANGE;
    }

    private BlockPos spot(RandomSource r, int range) {
        return worldPosition.offset(r.nextInt(2 * range + 1) - range, 0, r.nextInt(2 * range + 1) - range);
    }

    /* Down a random column: farmland is soaked, and plants on the way get a growth tick one time in eight */
    private void grow(ServerLevel level, RandomSource r) {
        BlockPos top = spot(r, reach(r));
        for (int dy = 0; dy < DEPTH; dy++) {
            BlockPos p = top.below(dy);
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof FarmlandBlock) {
                if (s.getValue(FarmlandBlock.MOISTURE) < FarmlandBlock.MAX_MOISTURE) {
                    level.setBlock(p, s.setValue(FarmlandBlock.MOISTURE, FarmlandBlock.MAX_MOISTURE),
                            Block.UPDATE_CLIENTS);
                }
                return;
            }
            if (s.isSolidRender()) {
                return;
            }
            boolean plant = s.getBlock() instanceof BonemealableBlock || s.is(Blocks.SUGAR_CANE)
                    || s.is(Blocks.CACTUS);
            if (plant && !p.equals(worldPosition) && r.nextInt(8) == 0) {
                s.randomTick(level, p, r);
            }
        }
    }

    /* Fires in a random column go out, save those burning on netherrack */
    private void douse(ServerLevel level, RandomSource r, int range) {
        BlockPos top = spot(r, range);
        for (int dy = 0; dy < DEPTH; dy++) {
            BlockPos p = top.below(dy);
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.FIRE)) {
                if (!level.getBlockState(p.below()).is(Blocks.NETHERRACK)) {
                    level.removeBlock(p, false);
                    level.playSound(null, p, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1);
                }
            } else if (s.isSolidRender()) {
                return;
            }
        }
    }

    /* Anything living in its spray, in plain sight of the head, takes half a point a tick */
    private void hurt(ServerLevel level, int range) {
        Vec3 head = Vec3.atCenterOf(worldPosition);
        AABB box = new AABB(worldPosition.above()).inflate(range, 1, range);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            Vec3 at = e.position().add(0, 0.5, 0);
            if (level.clip(new ClipContext(head, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, e))
                    .getType() == HitResult.Type.MISS) {
                e.hurtServer(level, level.damageSources().drown(), 0.5F);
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
