/*
 * Self-destruct: once it has had power, losing it sets off a blast a
 * tick round it, and after 32 of them one great one that takes it and
 * all about it; power back holds the count where it is
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SelfDestructBlockEntity extends DriveBlockEntity {
    static final int BLASTS = 32;
    /* Blocks off it, on each axis, that the small blasts land */
    static final int SCATTER = 6;
    static final float SMALL = 3;
    static final float GREAT = 12;
    static final int HEAT = 1000;

    /* The small blasts leave the case standing so the count goes on */
    private final ExplosionDamageCalculator spare = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldBlockExplode(Explosion explosion, BlockGetter level, BlockPos pos, BlockState state,
                float power) {
            return !pos.equals(worldPosition) && super.shouldBlockExplode(explosion, level, pos, state, power);
        }
    };

    private boolean armed;
    private int blasts;

    public SelfDestructBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SELF_DESTRUCT.get(), pos, state);
    }

    public int blasts() {
        return blasts;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        boolean powered = in.power() > 0;
        if (armed && !powered) {
            blast(level);
        } else if (armed != powered) {
            armed = powered;
            setChanged();
        }
    }

    private void blast(ServerLevel level) {
        blasts++;
        setChanged();
        RandomSource r = level.getRandom();
        double x = worldPosition.getX() + 0.5 + r.nextInt(2 * SCATTER + 1) - SCATTER;
        double y = worldPosition.getY() + 0.5 + r.nextInt(2 * SCATTER + 1) - SCATTER;
        double z = worldPosition.getZ() + 0.5 + r.nextInt(2 * SCATTER + 1) - SCATTER;
        level.explode(null, null, spare, x, y, z, SMALL, true, Level.ExplosionInteraction.BLOCK);
        level.sendParticles(ParticleTypes.LAVA, x, y, z, 32, 1.5, 1.5, 1.5, 0);
        if (blasts <= BLASTS) {
            return;
        }
        BlockPos p = worldPosition;
        for (BlockPos b : BlockPos.betweenClosed(p.offset(-SCATTER, -SCATTER, -SCATTER),
                p.offset(SCATTER, SCATTER, SCATTER))) {
            Scorch.heat(level, b, HEAT);
        }
        level.removeBlock(p, false);
        level.explode(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, GREAT, true,
                Level.ExplosionInteraction.BLOCK);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("armed", armed);
        out.putInt("blasts", blasts);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        armed = in.getBooleanOr("armed", false);
        blasts = Math.max(0, in.getIntOr("blasts", 0));
    }
}
