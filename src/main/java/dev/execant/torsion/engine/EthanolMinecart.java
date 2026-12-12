/*
 * Ethanol minecart: a cart carrying a gasoline engine, run on ethanol
 * crystals like a furnace minecart on coal, but to twice a plain cart's
 * top speed, gaining a tenth a tick, and slowed for curves
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public class EthanolMinecart extends AbstractMinecart {
    private static final EntityDataAccessor<Boolean> FUELLED = SynchedEntityData.defineId(EthanolMinecart.class,
            EntityDataSerializers.BOOLEAN);
    /* A gasoline engine's 12 ticks a unit of fuel, 25 units to a crystal */
    public static final int TICKS_PER_CRYSTAL = 300;
    public static final int MAX_FUEL = 32000;
    static final double CURVE_SPEED = 0.25;

    private int fuel;
    private Vec3 push = Vec3.ZERO;

    public EthanolMinecart(EntityType<? extends EthanolMinecart> type, Level level) {
        super(type, level);
    }

    public int fuel() {
        return fuel;
    }

    /* Pushes and is pushed by other carts as a furnace minecart does */
    @Override
    public boolean isFurnace() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FUELLED, false);
    }

    private boolean fuelled() {
        return entityData.get(FUELLED);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) {
            if (fuel > 0) {
                fuel--;
            }
            if (fuel <= 0) {
                push = Vec3.ZERO;
            }
            entityData.set(FUELLED, fuel > 0);
        }
        if (fuelled() && random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.8, getZ(), 0, 0, 0);
        }
    }

    @Override
    protected double getMaxSpeed(ServerLevel level) {
        double max = super.getMaxSpeed(level) * 2;
        return curving() ? Math.min(max, CURVE_SPEED) : max;
    }

    /* On a curve, or about to run onto one */
    private boolean curving() {
        BlockPos at = getCurrentBlockPosOrRailBelow();
        Vec3 v = getDeltaMovement();
        BlockPos ahead = at.offset((int) Math.signum(v.x), 0, (int) Math.signum(v.z));
        return curve(at) || curve(ahead);
    }

    private boolean curve(BlockPos p) {
        BlockState s = level().getBlockState(p);
        if (!(s.getBlock() instanceof BaseRailBlock rail)) {
            return false;
        }
        RailShape shape = rail.getRailDirection(s, level(), p, this);
        return shape == RailShape.NORTH_EAST || shape == RailShape.NORTH_WEST || shape == RailShape.SOUTH_EAST
                || shape == RailShape.SOUTH_WEST;
    }

    /* The push follows the cart's way along the rails, and is lost if the cart is turned back */
    @Override
    protected Vec3 applyNaturalSlowdown(Vec3 movement) {
        Vec3 v = movement.multiply(0.98, 0, 0.98);
        if (push.horizontalDistanceSqr() > 1.0E-4 && movement.horizontalDistanceSqr() > 0.001) {
            push = push.dot(movement) < 0 ? Vec3.ZERO : movement.horizontal();
        }
        if (push.horizontalDistanceSqr() > 1.0E-4) {
            v = v.add(push.normalize().scale(0.05));
        }
        if (fuel > 0) {
            v = v.multiply(1.1, 1, 1.1);
        }
        return super.applyNaturalSlowdown(v);
    }

    /* Crystals feed it; any use sets it going away from its user while it has fuel */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        InteractionResult ret = super.interact(player, hand, location);
        if (ret.consumesAction()) {
            return ret;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(TorsionItems.ETHANOL_CRYSTALS) && fuel + TICKS_PER_CRYSTAL <= MAX_FUEL) {
            fuel += TICKS_PER_CRYSTAL;
            stack.consume(1, player);
        }
        if (fuel > 0) {
            push = position().subtract(player.position()).horizontal();
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected Item getDropItem() {
        return TorsionItems.ETHANOL_MINECART.get();
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(TorsionItems.ETHANOL_MINECART.get());
    }

    @Override
    public BlockState getDefaultDisplayBlockState() {
        return TorsionBlocks.GASOLINE_ENGINE.get().defaultBlockState();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putDouble("PushX", push.x);
        out.putDouble("PushZ", push.z);
        out.putInt("Fuel", fuel);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        push = new Vec3(in.getDoubleOr("PushX", 0), 0, in.getDoubleOr("PushZ", 0));
        fuel = Math.clamp(in.getIntOr("Fuel", 0), 0, MAX_FUEL);
    }
}
