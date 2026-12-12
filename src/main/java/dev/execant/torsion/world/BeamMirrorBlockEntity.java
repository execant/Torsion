/*
 * Beam mirror: by day, with open sky over it, throws sunlight along the
 * ground ahead, farther the brighter the day, and sets alight what burns
 * in daylight in its path
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class BeamMirrorBlockEntity extends BlockEntity implements Ranged {
    public static final int MAX_RANGE = 128;
    /* How long what burns in daylight keeps burning after leaving the beam */
    static final int BURN_SECONDS = 10;
    /* Sky darkening at which the beam fails; 0 is a clear noon */
    static final float NIGHT = 11;

    private final LightPath path = new LightPath();
    private int range;
    private Direction shone = Direction.NORTH;

    public BeamMirrorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BEAM_MIRROR.get(), pos, state);
    }

    @Override
    public int range() {
        return range;
    }

    /* 2 to the power of seven times the daylight, so 128 at a clear noon and none at night */
    static int reach(int darken) {
        int r = (int) Math.pow(2, 7 * (1 - darken / NIGHT));
        return r > 1 ? Math.min(r, MAX_RANGE) : 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BeamMirrorBlockEntity be) {
        be.tick(level, state.getValue(BeamMirrorBlock.FACING));
    }

    private void tick(Level level, Direction facing) {
        int r = 0;
        if (level.dimensionType().hasSkyLight() && level.canSeeSky(worldPosition.above())) {
            r = clear(level, facing, reach(level.getSkyDarken()));
        }
        if (r != range || facing != shone) {
            path.clear(level);
            range = r;
            shone = facing;
            for (int i = 1; i <= range; i++) {
                path.offer(level, worldPosition.relative(facing, i));
            }
            setChanged();
        }
        path.lay(level, LightPath.LIGHT);
        if (range > 0 && level.getGameTime() % 20 == 0) {
            scorch(level, facing);
        }
    }

    /* Out to the first block that stops light */
    private int clear(Level level, Direction facing, int most) {
        for (int i = 1; i < most; i++) {
            if (level.getBlockState(worldPosition.relative(facing, i)).isSolidRender()) {
                return i;
            }
        }
        return most;
    }

    private void scorch(Level level, Direction facing) {
        AABB beam = new AABB(worldPosition).expandTowards(facing.getStepX() * range, 0, facing.getStepZ() * range);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, beam,
                e -> e.is(EntityTypeTags.BURN_IN_DAYLIGHT))) {
            e.igniteForSeconds(BURN_SECONDS);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        path.clear(level);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("range", range);
        out.store("shone", Direction.CODEC, shone);
        path.save(out);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        range = in.getIntOr("range", 0);
        shone = in.read("shone", Direction.CODEC).orElse(Direction.NORTH);
        path.load(in);
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
