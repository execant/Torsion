/*
 * Air gun: driven from behind with 512 Nm and 16 kW, it fires every 16
 * ticks less one for each doubling of speed, no faster than every 4,
 * down a lane reaching 10 blocks and 2 more for each doubling of
 * torque. Whatever lives there and stands on something is thrown
 * along the lane and up; its placer never is.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.List;
import java.util.UUID;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class AirGunBlockEntity extends DriveBlockEntity implements Ranged, Cycled {
    static final int MIN_TORQUE = 512;
    static final long MIN_POWER = 16384;
    static final int SLOWEST = 16;
    static final int FASTEST = 4;
    static final int RANGE = 10;
    static final double LIFT = 0.5;
    /* How far inside its lane's edges a creature must be */
    static final double INSET = 0.1;

    private @Nullable UUID placer;
    private int count;

    public AirGunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AIR_GUN.get(), pos, state);
    }

    void placer(UUID id) {
        placer = id;
        setChanged();
    }

    private Direction facing() {
        return getBlockState().getValue(AirGunBlock.FACING);
    }

    public static int period(Drive in) {
        return Math.max(SLOWEST - Mth.log2(in.omega() + 1), FASTEST);
    }

    public static int range(Drive in) {
        return RANGE + 2 * Mth.log2(in.torque() + 1);
    }

    /* Speed along the lane: a quarter of the doublings of torque, fractions kept */
    static double push(Drive in) {
        return Math.log(in.torque() + 1.0) / Math.log(2) / 4;
    }

    public AABB lane(Drive in) {
        Direction f = facing();
        AABB box = new AABB(worldPosition.relative(f)).deflate(INSET);
        return box.expandTowards(f.getStepX() * range(in), 0, f.getStepZ() * range(in));
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (in.power() < MIN_POWER || in.torque() < MIN_TORQUE) {
            return;
        }
        if (++count < period(in)) {
            return;
        }
        count = 0;
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, lane(in), this::blown);
        Direction f = facing();
        double v = push(in);
        for (LivingEntity e : hit) {
            e.setDeltaMovement(f.getStepX() * v, LIFT, f.getStepZ() * v);
            e.hurtMarked = true;
        }
        if (!hit.isEmpty()) {
            level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1);
        }
    }

    private boolean blown(LivingEntity e) {
        return e.isAlive() && !e.getUUID().equals(placer)
                && !e.level().getBlockState(e.blockPosition().below()).isAir();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (placer != null) {
            out.store("placer", UUIDUtil.CODEC, placer);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        placer = in.read("placer", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return period(input());
    }

    @Override
    public int range() {
        return range(input());
    }

    @Override
    public int maxRange() {
        return range(input());
    }
}
