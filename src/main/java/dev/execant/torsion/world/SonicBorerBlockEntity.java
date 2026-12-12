/*
 * Sonic borer: builds up air pressure off its shaft and fires it as a
 * blast that breaks out the first 7x7 plane of blocks in its way, up to
 * 512 blocks off; too much pressure blows it apart
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import dev.execant.torsion.item.SpawnerItem;
import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SonicBorerBlockEntity extends DriveBlockEntity {
    static final int MIN_TORQUE = 4096;
    static final long MIN_POWER = 65536;
    /* Pressures in kPa: a blast spends FIRE, past BURST it blows apart */
    static final int FIRE = 400;
    static final int BURST = 1000;
    static final int AMBIENT = 101;
    static final int SCORCHING = 2000;
    /* Each 65536 W adds 1 kPa a tick; above the air outside it bleeds 1 kPa a tick and 1 more per 384 */
    static final long POWER_PER_KPA = 65536;
    static final int BLEED = 384;
    static final int RANGE = 512;
    /* Half the width of the plane a blast clears */
    static final int REACH = 3;

    private int pressure;

    public SonicBorerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SONIC_BORER.get(), pos, state);
    }

    public int pressure() {
        return pressure;
    }

    int signal() {
        return Math.clamp(pressure * 15 / BURST, 0, 15);
    }

    private Direction facing() {
        return getBlockState().getValue(SonicBorerBlock.FACING);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        boolean on = in.power() >= MIN_POWER && in.torque() >= MIN_TORQUE;
        int outside = Ambient.scorching(level, worldPosition) ? SCORCHING : AMBIENT;
        pressure += pressure > outside ? -((pressure - outside) / BLEED + 1) : 1;
        if (on) {
            pressure = (int) Math.min(Integer.MAX_VALUE / 2, pressure + in.power() / POWER_PER_KPA);
        }
        if (on && pressure >= FIRE) {
            fire(level);
            pressure -= FIRE;
        }
        if (pressure > BURST) {
            burst(level);
            return;
        }
        setChanged();
        level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
    }

    /** What a blast may break out: anything breakable, but no liquid and no blast shielding. */
    static boolean breakable(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) {
            return true;
        }
        return s.getDestroySpeed(level, p) >= 0 && !(s.getBlock() instanceof LiquidBlock)
                && !s.is(TorsionBlocks.BLAST_SHIELDING.get());
    }

    /* The cells of the plane d blocks ahead */
    private Iterable<BlockPos> plane(int d) {
        Direction f = facing();
        BlockPos c = worldPosition.relative(f, d);
        BlockPos span = new BlockPos(f.getStepX() == 0 ? REACH : 0, f.getStepY() == 0 ? REACH : 0,
                f.getStepZ() == 0 ? REACH : 0);
        return BlockPos.betweenClosed(c.subtract(span), c.offset(span));
    }

    /* Blocks to the first plane with anything in it, RANGE if none; -1 where a plane on the way cannot be broken */
    int surface(ServerLevel level) {
        for (int d = 1; d < RANGE; d++) {
            boolean solid = false;
            for (BlockPos p : plane(d)) {
                if (!level.isLoaded(p) || !breakable(level, p)) {
                    return -1;
                }
                solid |= !level.getBlockState(p).isAir();
            }
            if (solid) {
                return d;
            }
        }
        return RANGE;
    }

    private void fire(ServerLevel level) {
        int d = surface(level);
        if (d < 0) {
            return;
        }
        Direction f = facing();
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1.2F);
        for (int i = 2; i < d; i += 4) {
            Vec3 at = Vec3.atCenterOf(worldPosition.relative(f, i));
            level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        }
        BlockPos hit = worldPosition.relative(f, d);
        for (BlockPos p : plane(d)) {
            BlockState s = level.getBlockState(p);
            if (p.getY() <= level.getMinY() || s.isAir() || !breakable(level, p)) {
                continue;
            }
            Block.dropResources(s, level, p, level.getBlockEntity(p));
            if (level.getBlockEntity(p) instanceof SpawnerBlockEntity spawner) {
                Block.popResource(level, p, SpawnerItem.of(SpawnerItem.mob(level, p, spawner)));
            }
            level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(hit).inflate(REACH))) {
            e.hurtServer(level, level.damageSources().inWall(), 1);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, hit.getX() + 0.5, hit.getY() + 0.5, hit.getZ() + 0.5, 1, 0, 0,
                0, 0);
        level.playSound(null, hit, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1);
    }

    /* Seven blasts, round it and at its heart */
    private void burst(ServerLevel level) {
        BlockPos p = worldPosition;
        level.removeBlock(p, false);
        level.explode(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, Level.ExplosionInteraction.BLOCK);
        for (Direction d : Direction.values()) {
            Vec3 c = Vec3.atCenterOf(p).add(Vec3.atLowerCornerOf(d.getUnitVec3i()));
            level.explode(null, c.x, c.y, c.z, 4, Level.ExplosionInteraction.BLOCK);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("pressure", pressure);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        pressure = Math.max(0, in.getIntOr("pressure", 0));
    }
}
