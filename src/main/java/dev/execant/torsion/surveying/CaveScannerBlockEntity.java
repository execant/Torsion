/*
 * Cave scanner: driven from any side with 131072 W or more, it marks in
 * the world, through the ground, every block within 16 of a point that
 * touches air: the walls of the caves round it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import java.util.ArrayList;
import java.util.List;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CaveScannerBlockEntity extends DriveBlockEntity implements Ranged {
    public static final long MIN_POWER = 131072;
    public static final int RANGE = 16;
    /* Blocks the scan point moves with each use */
    public static final int STEP = 4;
    /* Ticks between scans: the original's for this range */
    private static final int SCAN_TICKS = 4;

    private boolean on;
    private BlockPos offset = BlockPos.ZERO;
    private List<BlockPos> points = List.of();
    private BlockPos scannedAt = BlockPos.ZERO;

    public CaveScannerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CAVE_SCANNER.get(), pos, state);
    }

    public boolean on() {
        return on;
    }

    /** The middle of the cube scanned. */
    public BlockPos source() {
        return worldPosition.offset(offset);
    }

    /** Moves the scan {@link #STEP} blocks towards {@code dir}. */
    public void move(Direction dir) {
        offset = offset.relative(dir, STEP);
        setChanged();
        sync();
    }

    /** What the client last found: blocks touching air, around {@link #scannedAt()}. */
    public List<BlockPos> points() {
        return points;
    }

    public BlockPos scannedAt() {
        return scannedAt;
    }

    /** Every block in the cube round {@code centre} that is not air and has air in one of the 26 round it. */
    public static List<BlockPos> scan(Level level, BlockPos centre) {
        int size = 2 * RANGE + 3;
        boolean[] air = new boolean[size * size * size];
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                for (int k = 0; k < size; k++) {
                    p.setWithOffset(centre, i - RANGE - 1, j - RANGE - 1, k - RANGE - 1);
                    air[(i * size + j) * size + k] = level.getBlockState(p).isAir();
                }
            }
        }
        List<BlockPos> found = new ArrayList<>();
        for (int i = 1; i < size - 1; i++) {
            for (int j = 1; j < size - 1; j++) {
                for (int k = 1; k < size - 1; k++) {
                    if (!air[(i * size + j) * size + k] && airRound(air, size, i, j, k)) {
                        found.add(centre.offset(i - RANGE - 1, j - RANGE - 1, k - RANGE - 1));
                    }
                }
            }
        }
        return List.copyOf(found);
    }

    private static boolean airRound(boolean[] air, int size, int i, int j, int k) {
        for (int di = -1; di <= 1; di++) {
            for (int dj = -1; dj <= 1; dj++) {
                for (int dk = -1; dk <= 1; dk++) {
                    if (air[((i + di) * size + j + dj) * size + k + dk]) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        boolean now = in.power() >= MIN_POWER;
        if (now != on) {
            on = now;
            setChanged();
            sync();
        }
    }

    @Override
    protected void animate() {
        super.animate();
        if (!on) {
            points = List.of();
        } else if (points.isEmpty() || !scannedAt.equals(source()) || level.getGameTime() % SCAN_TICKS == 0) {
            scannedAt = source();
            points = scan(level, scannedAt);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("on", on);
        out.store("offset", BlockPos.CODEC, offset);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        on = in.getBooleanOr("on", false);
        offset = in.read("offset", BlockPos.CODEC).orElse(BlockPos.ZERO);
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
