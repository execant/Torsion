/*
 * Flame turret: a turret needing 32 kW at 512 rad/s or more, fed
 * ethanol or jet fuel through fuel lines into a 1000 mB tank. It reaches
 * 32 blocks but leaves be anything nearer than 6, and holds its aim 20
 * degrees above its mark. Once a second, with a mark and fuel, it lobs
 * a gob of burning fuel 20 degrees higher still, using 1 mB, faster the
 * farther off the mark is.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.PipeKind;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class FlameTurretBlockEntity extends TurretBlockEntity implements FluidPort {
    public static final int CAPACITY = 1000;
    static final long MIN_POWER = 32768;
    static final int MIN_SPEED = 512;
    static final int RANGE = 32;
    static final double NEAREST = 6;
    static final int PERIOD = 20;
    static final float LIFT = 20;
    private static final double SPREAD = 0.125;

    /** What a fuel does as flame: damage as a share of 5, seconds alight, share of range, fire's starting age. */
    record Flame(float damage, int burn, float reach, int age) {
    }

    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int count;
    private final IntTank tank = IntTank.anyOf(FlameTurretBlockEntity::isFuel, () -> fluid, f -> fluid = f,
            () -> CAPACITY, () -> amount, n -> amount = n, this::setChanged);

    public FlameTurretBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FLAME_TURRET.get(), pos, state);
    }

    public static boolean isFuel(Fluid f) {
        return flame(f) != null;
    }

    static @Nullable Flame flame(Fluid f) {
        if (f.isSame(TorsionFluids.ETHANOL.source().get())) {
            return new Flame(1.2F, 4, 1, 8);
        }
        if (f.isSame(TorsionFluids.JET_FUEL.source().get())) {
            return new Flame(1.8F, 6, 1, 4);
        }
        return null;
    }

    public int amount() {
        return amount;
    }

    @Override
    long minPower() {
        return MIN_POWER;
    }

    @Override
    int minSpeed() {
        return MIN_SPEED;
    }

    @Override
    public int range() {
        Flame f = amount == 0 ? null : flame(fluid);
        return f == null ? 0 : (int) (RANGE * f.reach());
    }

    @Override
    float lift() {
        return LIFT;
    }

    @Override
    public boolean targets(LivingEntity e) {
        return super.targets(e) && e.position().distanceTo(Vec3.atCenterOf(worldPosition)) >= NEAREST;
    }

    @Override
    void act(ServerLevel level, Drive in, @Nullable Vec3 target) {
        if (++count < PERIOD) {
            return;
        }
        count = 0;
        Flame flame = amount == 0 ? null : flame(fluid);
        if (target == null || flame == null) {
            return;
        }
        RandomSource rand = level.getRandom();
        double dist = target.distanceTo(Vec3.atCenterOf(worldPosition));
        double speed = 0.25 * Math.pow(dist, 0.7) / 7 * (1 + (rand.nextDouble() * 2 - 1) * SPREAD);
        Vec3 v = aim(LIFT).scale(speed);
        amount--;
        setChanged();
        level.addFreshEntity(new FlameShot(level, worldPosition, muzzle().add(v), v, placer(level), flame));
        level.playSound(null, worldPosition, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1, 1);
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return tank;
    }

    /* Even empty, when its tank cannot say what it holds */
    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return kind == PipeKind.FUEL_LINE || kind == PipeKind.BEDROCK;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
        out.putInt("amount", amount);
        out.putInt("count", count);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = in.getIntOr("amount", 0);
        count = in.getIntOr("count", 0);
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int maxRange() {
        return RANGE;
    }
}
