/*
 * Reservoir: holds 64 buckets of one liquid, takes it in at the sides
 * and gives it out below, levels with the reservoirs beside it, and while
 * open catches rain and acts on whatever stands in it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

public final class ReservoirBlockEntity extends BlockEntity implements FluidPort {
    public static final int CAPACITY = 64000;
    /** Rain caught a tick while it is open to the sky. */
    static final int RAIN = 25;
    /* How far its heat or cold reaches into the blocks about it */
    private static final int REACH = 2;
    /* Liquids above this many kelvin burn what stands in them, below the other freeze it */
    private static final int SCALDING = 500;
    private static final int FREEZING = 250;
    /* Surroundings hot enough to set off a fuel */
    private static final int FLASH_POINT = 300;
    private static final int NAUSEA_CAP = 600;

    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    /* What clients were last told, to the sixty-fourth */
    private Fluid shownFluid = Fluids.EMPTY;
    private int shown;

    private final IntTank in = IntTank.anyOf(f -> true, () -> fluid, this::hold, () -> CAPACITY, () -> amount,
            this::setAmount, this::changed);
    private final IntTank out = IntTank.output(() -> fluid, () -> CAPACITY, () -> amount, this::setAmount,
            this::changed);
    private final IntTank store = IntTank.store(() -> fluid, this::hold, () -> CAPACITY, () -> amount,
            this::setAmount, this::changed);

    public ReservoirBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.RESERVOIR.get(), pos, state);
    }

    public Fluid fluid() {
        return fluid;
    }

    public int amount() {
        return amount;
    }

    public int signal() {
        return (int) (15L * amount / CAPACITY);
    }

    private boolean covered() {
        return getBlockState().getValue(ReservoirBlock.COVERED);
    }

    private void hold(Fluid f) {
        fluid = f;
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    /* Clients draw the surface, so they hear when it moves a step */
    private void changed() {
        setChanged();
        int step = (int) (64L * amount / CAPACITY);
        if (level == null || fluid == shownFluid && step == shown) {
            return;
        }
        if (fluid != shownFluid && getBlockState().getBlock() instanceof ReservoirBlock b) {
            b.rejoin(level, worldPosition);
        }
        shownFluid = fluid;
        shown = step;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public void fill(Fluid f, int n) {
        if (amount == 0) {
            fluid = f;
        }
        if (f.isSame(fluid)) {
            amount = Math.min(CAPACITY, amount + n);
            changed();
        }
    }

    /* In at the sides, out at the bottom; the open top trades with nothing */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        if (side == null) {
            return store;
        }
        return switch (side) {
            case UP -> null;
            case DOWN -> out;
            default -> in;
        };
    }

    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return side != Direction.UP && (amount == 0 || kind.accepts(fluid));
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ReservoirBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        level(level);
        boolean open = !covered();
        if (open && level.isRainingAt(worldPosition.above()) && (amount == 0 || fluid.isSame(Fluids.WATER))
                && amount < CAPACITY) {
            fill(Fluids.WATER, RAIN);
        }
        if (amount > 0 && level.getGameTime() % (open ? 20 : 30) == 0 && !surrounded(level)) {
            temper(level);
        }
    }

    /* Take half the difference from each fuller reservoir beside it holding the same liquid */
    private void level(ServerLevel level) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (amount >= CAPACITY || !(level.getBlockEntity(worldPosition.relative(d)) instanceof
                    ReservoirBlockEntity r) || r.amount == 0 || amount > 0 && !r.fluid.isSame(fluid)) {
                continue;
            }
            int move = Math.min((r.amount - amount) / 2, CAPACITY - amount);
            if (move > 0) {
                Fluid f = r.fluid;
                r.setAmount(r.amount - move);
                r.changed();
                fill(f, move);
            }
        }
    }

    /* Walled in by reservoirs on every side, or by solid blocks all round */
    private boolean surrounded(ServerLevel level) {
        boolean pooled = true;
        boolean buried = true;
        for (Direction d : Direction.values()) {
            BlockPos p = worldPosition.relative(d);
            pooled &= d.getAxis().isVertical() || level.getBlockEntity(p) instanceof ReservoirBlockEntity;
            buried &= level.getBlockState(p).isFaceSturdy(level, p, d.getOpposite());
        }
        return pooled || buried;
    }

    /* Its heat or cold spreads into the blocks about it, and fuel near a flame goes up */
    private void temper(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        int dT = kelvin() - 273 - ambient;
        for (BlockPos p : BlockPos.betweenClosed(worldPosition.offset(-REACH, -REACH, -REACH),
                worldPosition.offset(REACH, REACH, REACH))) {
            double d = Math.sqrt(p.distSqr(worldPosition)) + 1;
            int t = (int) (ambient + dT / d / 2);
            if (t > 0) {
                Scorch.heat(level, p, t);
            } else {
                Scorch.chill(level, p, t);
            }
        }
        boolean flame = ambient >= FLASH_POINT || Ambient.touchesFire(level, worldPosition)
                || Ambient.touchesLava(level, worldPosition);
        if (flame && flammable()) {
            Vec3 c = Vec3.atCenterOf(worldPosition);
            burst(level, c.x(), c.y(), c.z());
        }
    }

    private int kelvin() {
        return fluid.getFluidType().getTemperature();
    }

    private boolean flammable() {
        return fluid.isSame(TorsionFluids.ETHANOL.source().get())
                || fluid.isSame(TorsionFluids.JET_FUEL.source().get());
    }

    private void burst(ServerLevel level, double x, double y, double z) {
        level.removeBlock(worldPosition, false);
        level.explode(null, x, y, z, 4, true, Level.ExplosionInteraction.BLOCK);
    }

    /** What the liquid does to {@code e} standing in the open reservoir. */
    void touch(Entity e) {
        if (amount == 0 || !(level instanceof ServerLevel sl) || !(e instanceof LivingEntity living)) {
            return;
        }
        if (living.isOnFire() && flammable()) {
            burst(sl, e.getX(), e.getY(), e.getZ());
            return;
        }
        if (fluid.isSame(Fluids.WATER)) {
            living.clearFire();
        }
        if (kelvin() > SCALDING) {
            living.hurtServer(sl, sl.damageSources().lava(), 4);
            living.igniteForSeconds(12);
        } else if (kelvin() < FREEZING) {
            living.hurtServer(sl, sl.damageSources().freeze(), 1);
        }
        if (fluid.isSame(TorsionFluids.JET_FUEL.source().get())) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
        } else if (fluid.isSame(TorsionFluids.ETHANOL.source().get())) {
            MobEffectInstance had = living.getEffect(MobEffects.NAUSEA);
            int ticks = Math.min(NAUSEA_CAP, had == null ? 1 : had.getDuration() + 1);
            living.addEffect(new MobEffectInstance(MobEffects.NAUSEA, ticks, 3));
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        SimpleFluidContent c = components.getOrDefault(TorsionComponents.STORED_FLUID, SimpleFluidContent.EMPTY);
        fluid = c.isEmpty() ? Fluids.EMPTY : c.getFluid();
        amount = c.isEmpty() ? 0 : Math.min(CAPACITY, c.getAmount());
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (amount > 0) {
            components.set(TorsionComponents.STORED_FLUID, SimpleFluidContent.copyOf(new FluidStack(fluid, amount)));
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("fluid");
        out.discard("amount");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (amount > 0) {
            out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
            out.putInt("amount", amount);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
