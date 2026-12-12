/*
 * EMP: driven from below by at least 268435456 W, it stores what it is
 * given. Once it has taken its marks, which takes 505 ticks from being
 * set down or used, and holds twenty times 4.184 GJ, it goes off once:
 * every engine within 64 blocks across, save hydrokinetic and wind
 * engines, is struck dead. It is spent after.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.machine.Strikeable;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class EmpBlockEntity extends DriveBlockEntity implements Ranged {
    public static final long MIN_POWER = 268435456;
    public static final long FIRES_AT = 20 * 4184000000L;
    public static final int RANGE = 64;
    /* It looks through the columns in range for marks, 33 a tick */
    public static final int LOAD_TICKS = ((2 * RANGE + 1) * (2 * RANGE + 1) + 32) / 33;
    /* The flash grows to RANGE over SPREAD ticks, then on for FADE more */
    static final int SPREAD = 20;
    static final int FADE = 10;
    static final int FLASH_PARTICLES = 96;
    static final int INNER = 0xBEFFFF;
    static final int OUTER = 0x47F2E2;

    private long energy;
    private int loading = LOAD_TICKS;
    private boolean spent;
    private int flash = -1;

    public EmpBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.EMP.get(), pos, state);
    }

    public long energy() {
        return energy;
    }

    public boolean loading() {
        return loading > 0;
    }

    public boolean spent() {
        return spent;
    }

    /** Looks for its marks again, unless it already is or has gone off. */
    public void relist() {
        if (!spent && loading == 0) {
            loading = LOAD_TICKS;
            setChanged();
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (spent) {
            if (flash >= 0) {
                flash(level);
            }
            return;
        }
        if (in.power() >= MIN_POWER) {
            energy += in.power();
        }
        if (loading > 0) {
            loading--;
            Vec3 c = Vec3.atCenterOf(worldPosition);
            level.sendParticles(ParticleTypes.PORTAL, c.x, c.y + 0.4, c.z, 6, 0.5, 0.3, 0.5, 0.4);
        } else if (energy >= FIRES_AT) {
            fire(level);
        }
        setChanged();
    }

    private void fire(ServerLevel level) {
        spent = true;
        flash = 0;
        int x0 = SectionPos.blockToSectionCoord(worldPosition.getX() - RANGE);
        int x1 = SectionPos.blockToSectionCoord(worldPosition.getX() + RANGE);
        int z0 = SectionPos.blockToSectionCoord(worldPosition.getZ() - RANGE);
        int z1 = SectionPos.blockToSectionCoord(worldPosition.getZ() + RANGE);
        for (int cx = x0; cx <= x1; cx++) {
            for (int cz = z0; cz <= z1; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk != null) {
                    strike(level, chunk);
                }
            }
        }
        level.playSound(null, worldPosition, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 8, 0.5F);
    }

    private void strike(ServerLevel level, LevelChunk chunk) {
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            BlockPos p = be.getBlockPos();
            if (be instanceof Strikeable machine && Math.abs(p.getX() - worldPosition.getX()) <= RANGE
                    && Math.abs(p.getZ() - worldPosition.getZ()) <= RANGE) {
                machine.strike();
            }
        }
    }

    /* A shell of light that grows to RANGE, then on past it as it fades */
    private void flash(ServerLevel level) {
        double r = flash < SPREAD ? Math.min(RANGE, 0.25 + (flash + 1) * RANGE / (double) SPREAD)
                : RANGE + 2 * (flash - SPREAD + 1);
        Vec3 c = Vec3.atCenterOf(worldPosition);
        RandomSource rand = level.getRandom();
        DustParticleOptions inner = new DustParticleOptions(INNER, 4);
        DustParticleOptions outer = new DustParticleOptions(OUTER, 4);
        for (int i = 0; i < FLASH_PARTICLES; i++) {
            Vec3 p = c.add(new Vec3(rand.nextGaussian(), rand.nextGaussian(), rand.nextGaussian()).normalize()
                    .scale(r));
            level.sendParticles(i % 2 == 0 ? inner : outer, true, true, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        if (++flash >= SPREAD + FADE) {
            flash = -1;
        }
        setChanged();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("energy", energy);
        out.putInt("loading", loading);
        out.putBoolean("spent", spent);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy = Math.max(0, in.getLongOr("energy", 0));
        loading = Math.clamp(in.getIntOr("loading", LOAD_TICKS), 0, LOAD_TICKS);
        spent = in.getBooleanOr("spent", false);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    public int maxRange() {
        return RANGE;
    }
}
