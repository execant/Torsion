/*
 * Floodlight: lights the open line in front of it, up to 128 blocks or
 * the first block light cannot pass, or with a lens a cone 24 deep
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FloodlightBlockEntity extends DriveBlockEntity implements Ranged {
    static final long MIN_POWER = 1024;
    public static final int RANGE = 128;
    public static final int LENS_RANGE = 24;
    /* The light is laid again this often, catching air opened in its path */
    static final int PERIOD = 8;

    private final LightPath path = new LightPath();
    private int range;
    private Direction shone = Direction.NORTH;
    private boolean lens;
    private boolean beam;
    private boolean beamLaid;

    public FloodlightBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FLOODLIGHT.get(), pos, state);
    }

    public boolean lens() {
        return lens;
    }

    public void fitLens() {
        lens = true;
        setChanged();
    }

    /** Switches between hidden light and a visible beam; true if it is now a beam. */
    public boolean toggleBeam() {
        beam = !beam;
        setChanged();
        return beam;
    }

    @Override
    public int range() {
        return range;
    }

    private Direction facing() {
        return getBlockState().getValue(FloodlightBlock.FACING);
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction facing = facing();
        Drive in = DriveSource.read(level, worldPosition, facing.getOpposite());
        setInput(in);
        if (level.getGameTime() % PERIOD != 0) {
            return;
        }
        int r = in.power() >= MIN_POWER ? reach(level, facing) : 0;
        if (r != range || facing != shone || beam != beamLaid) {
            path.clear(level);
            range = r;
            shone = facing;
            beamLaid = beam;
            trace(level, facing);
            setChanged();
        }
        path.lay(level, beam ? TorsionBlocks.LIGHT_BEAM.get().defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, facing.getAxis()) : LightPath.LIGHT);
    }

    /* Out to the first block that stops light, which is itself left dark */
    private int reach(ServerLevel level, Direction facing) {
        int most = lens ? LENS_RANGE : RANGE;
        for (int i = 1; i <= most; i++) {
            BlockPos p = worldPosition.relative(facing, i);
            if (level.getBlockState(p).isSolidRender()) {
                return i;
            }
        }
        return most;
    }

    /* The line itself, or a cone that widens one block each way every three */
    private void trace(ServerLevel level, Direction facing) {
        Direction a = facing.getAxis() == Direction.Axis.Y ? Direction.EAST : Direction.UP;
        Direction b = facing.getAxis() == Direction.Axis.Y ? Direction.SOUTH : facing.getClockWise();
        for (int d = 1; d <= range; d++) {
            int w = lens && d > 1 ? (d - 1) / 3 + 1 : 0;
            BlockPos centre = worldPosition.relative(facing, d);
            for (int i = -w; i <= w; i++) {
                for (int j = -w; j <= w; j++) {
                    path.offer(level, centre.relative(a, i).relative(b, j));
                }
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        path.clear(level);
        if (lens) {
            Block.popResource(level, pos, TorsionItems.LENS.get().getDefaultInstance());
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
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("lens", lens);
        out.putBoolean("beam", beam);
        out.putBoolean("beam_laid", beamLaid);
        out.putInt("range", range);
        out.store("shone", Direction.CODEC, shone);
        path.save(out);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        lens = in.getBooleanOr("lens", false);
        beam = in.getBooleanOr("beam", false);
        beamLaid = in.getBooleanOr("beam_laid", false);
        range = in.getIntOr("range", 0);
        shone = in.read("shone", Direction.CODEC).orElse(Direction.NORTH);
        path.load(in);
    }

    @Override
    public int maxRange() {
        return lens ? LENS_RANGE : RANGE;
    }
}
