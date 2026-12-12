/*
 * Hydrokinetic engine: a paddle wheel turned by a column of falling fluid
 * beside it, faster and harder the taller the fall
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidType;

public final class HydroEngineBlockEntity extends EngineBlockEntity {
    public static final int LUBRICANT_CAPACITY = 24_000;
    /* A torque this many times the rating tears the wheel, sixteen with a bedrock shaft */
    private static final int STRENGTH = 4;
    private static final int BEDROCK_STRENGTH = 16;
    /* Tallest column measured, more than enough to reach the torque limit */
    private static final int MAX_FALL = 256;
    private static final double GRAVITY = 9.81;
    /* Fluids this hot (kelvin) may blow it apart */
    private static final int MELTING = 900;

    private int lubricant;
    private final IntTank lubricantTank = new IntTank(TorsionFluids.LUBRICANT.source(), () -> LUBRICANT_CAPACITY,
            () -> lubricant, n -> lubricant = n, this::setChanged);
    private boolean failed;
    private boolean bedrock;
    private int fall;
    private double velocity;
    private @Nullable FluidType fluid;

    public HydroEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.HYDRO_ENGINE.get(), pos, state);
    }

    @Override
    protected int extra() {
        return lubricant;
    }

    /* Lubricant comes in at the back */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == facing().getOpposite() ? lubricantTank : null;
    }

    /** Speed of the fluid at the wheel after falling {@code height} blocks. */
    static double velocity(int height, int viscosity) {
        double drop = Math.pow(height, 1.5) / 32;
        return 0.92 * Math.sqrt(2 * GRAVITY * drop) / Math.max(0.25, Math.pow(viscosity / 1000.0, 0.375));
    }

    static int speed(double velocity) {
        return Math.max(1, Math.min((int) (2 * velocity), EngineType.HYDROKINETIC.omega()));
    }

    static int torque(double velocity, int density) {
        return Math.min((int) (0.0625 * Math.min(12000, density) * velocity * velocity),
                EngineType.HYDROKINETIC.torque());
    }

    static boolean tears(int torque, boolean bedrock) {
        return torque > (bedrock ? BEDROCK_STRENGTH : STRENGTH) * EngineType.HYDROKINETIC.torque();
    }

    /** The fluid column runs down the side to the right of the output. */
    private Direction columnSide() {
        return facing().getClockWise();
    }

    /** The 3x3 square the wheel sweeps, across the output axis, without the engine itself. */
    static Iterable<BlockPos> sweep(BlockPos pos, Direction out) {
        Direction side = out.getClockWise();
        List<BlockPos> list = new ArrayList<>(8);
        for (int d = -1; d <= 1; d++) {
            for (int h = -1; h <= 1; h++) {
                if (d != 0 || h != 0) {
                    list.add(pos.relative(side, d).above(h));
                }
            }
        }
        return list;
    }

    static boolean sweepClear(Level level, BlockPos pos, Direction out) {
        for (BlockPos p : sweep(pos, out)) {
            if (!level.getBlockState(p).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        super.gauge(out);
        out.accept(PowerGaugeItem.line("fall", fall));
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        if (lubricant <= 0) {
            return false;
        }
        share(level);
        if (!failed && !sweepClear(level, worldPosition, facing())) {
            setOutput(Drive.NONE);
            return false;
        }
        BlockPos column = worldPosition.relative(columnSide());
        FluidState f = level.getFluidState(column);
        fall = height(level, column, f.getType());
        if (f.isEmpty() || fall < 2) {
            return false;
        }
        fluid = f.getFluidType();
        if (fluid.getTemperature() >= MELTING && level.getRandom().nextInt(50) == 0) {
            level.removeBlock(worldPosition, false);
            level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    lubricant > 0 ? 3.0F : 2.0F, lubricant > 0, Level.ExplosionInteraction.BLOCK);
            return false;
        }
        if (fluid.getDensity() <= 0) {
            return false;
        }
        velocity = velocity(fall, fluid.getViscosity());
        return true;
    }

    private static int height(Level level, BlockPos column, Fluid f) {
        int n = 0;
        while (n < MAX_FALL && !f.isSame(Fluids.EMPTY) && level.getFluidState(column.above(n)).getType().isSame(f)) {
            n++;
        }
        return n;
    }

    /* A line of engines sounds from its front one only */
    @Override
    protected boolean sounds(ServerLevel level) {
        return !(level.getBlockEntity(worldPosition.relative(facing())) instanceof HydroEngineBlockEntity);
    }

    /*
     * Engines in line along the output axis even out their lubricant; a reservoir in line takes all
     * of it that fits
     */
    private void share(ServerLevel level) {
        for (Direction d : new Direction[] {facing(), facing().getOpposite()}) {
            BlockEntity next = level.getBlockEntity(worldPosition.relative(d));
            if (next instanceof HydroEngineBlockEntity other) {
                int diff = lubricant - other.lubricant;
                if (diff > 3) {
                    other.lubricant += diff / 4;
                    lubricant -= diff / 4;
                    other.setChanged();
                }
            } else if (next instanceof ReservoirBlockEntity r) {
                Fluid lube = TorsionFluids.LUBRICANT.source().get();
                if (r.amount() == 0 || r.fluid().isSame(lube)) {
                    int n = Math.min(lubricant, ReservoirBlockEntity.CAPACITY - r.amount());
                    r.fill(lube, n);
                    lubricant -= n;
                }
            }
        }
    }

    @Override
    protected int maxSpeed(ServerLevel level) {
        return speed(velocity);
    }

    @Override
    protected int torque(ServerLevel level) {
        if (failed) {
            return 1;
        }
        int t = torque(velocity, fluid == null ? 0 : fluid.getDensity()) * array(level);
        if (tears(t, bedrock)) {
            failed = true;
            level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
            level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.2F, 0.5F);
        }
        return t;
    }

    /* Engines lined up behind this one, turning at its speed, add their wheels to its torque */
    private int array(ServerLevel level) {
        int n = 1;
        Direction back = facing().getOpposite();
        BlockPos p = worldPosition.relative(back);
        while (n < MAX_FALL && level.getBlockEntity(p) instanceof HydroEngineBlockEntity e && e.facing() == facing()
                && e.running() && !e.failed && e.output().omega() == output().omega()) {
            n++;
            p = p.relative(back);
        }
        return n;
    }

    @Override
    protected void affect(ServerLevel level) {
        if (!failed && level.getGameTime() % 10 == 0) {
            lubricant = Math.max(0, lubricant - 1);
        }
        Direction side = columnSide();
        AABB box = new AABB(worldPosition).inflate(side.getAxis() == Direction.Axis.X ? 1 : 0, 1,
                side.getAxis() == Direction.Axis.Z ? 1 : 0);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box)) {
            e.hurtServer(level, level.damageSources().generic(), 1);
        }
        if (!failed) {
            return;
        }
        /* A torn wheel flails and smashes whatever stands in its sweep */
        for (BlockPos p : sweep(worldPosition, facing())) {
            BlockState s = level.getBlockState(p);
            if (!s.isAir() && s.getFluidState().isEmpty()) {
                level.destroyBlock(p, true);
            }
        }
        level.sendParticles(ParticleTypes.CRIT, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 3, 0.75, 0.75, 0.75, 0);
        if (level.getRandom().nextInt(5) == 0) {
            level.playSound(null, worldPosition, SoundEvents.BLAZE_HURT, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    @Override
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        if (stack.is(TorsionItems.SHAFTS.get(ShaftMaterial.BEDROCK).get()) && !bedrock) {
            bedrock = true;
            failed = false;
            stack.consume(1, player);
        } else if (Tank.pour(stack, TorsionFluids.LUBRICANT.bucket().get(), lubricant, LUBRICANT_CAPACITY) > 0) {
            lubricant += Tank.BUCKET;
            Tank.swap(player, hand, stack, Items.BUCKET);
        } else if (Tank.draw(stack, lubricant)) {
            lubricant -= Tank.BUCKET;
            Tank.swap(player, hand, stack, TorsionFluids.LUBRICANT.bucket().get());
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    @Override
    public @Nullable Component status() {
        Component state = Component.translatable(failed ? "message.torsion.hydrokinetic_engine.failed"
                : bedrock ? "message.torsion.hydrokinetic_engine.bedrock" : "message.torsion.hydrokinetic_engine.ok");
        return Component.translatable("message.torsion.hydrokinetic_engine", lubricant, fall, state);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        bedrock = components.get(TorsionComponents.BEDROCK_SHAFT) != null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (bedrock) {
            components.set(TorsionComponents.BEDROCK_SHAFT, Unit.INSTANCE);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("bedrock");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("lubricant", lubricant);
        out.putBoolean("failed", failed);
        out.putBoolean("bedrock", bedrock);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lubricant = Math.clamp(in.getIntOr("lubricant", 0), 0, LUBRICANT_CAPACITY);
        failed = in.getBooleanOr("failed", false);
        bedrock = in.getBooleanOr("bedrock", false);
    }
}
