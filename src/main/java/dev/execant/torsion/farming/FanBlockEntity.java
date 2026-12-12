/*
 * Fan: blows what stands before it away, tears up leaves, webs, grass,
 * snow and fire in its path, and shakes ripe crops loose
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import java.util.List;

import dev.execant.torsion.machine.CoolingFinBlockEntity;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FanBlockEntity extends DriveBlockEntity implements Ranged {
    static final long MIN_POWER = 1024;
    /* Power past this adds nothing to the blast */
    static final long MAX_POWER = 2097152;
    /* Reach grows a block for each FALLOFF watts past the least, or each WIDE_FALLOFF with a diffuser */
    static final int RANGE = 8;
    static final long FALLOFF = 1024;
    static final long WIDE_FALLOFF = 2048;
    public static final int MAX_RANGE = 32;
    /* Speed per watt of push, and the least speed, in blocks a tick, it drives what it catches at */
    static final double PUSH = 0.000125;
    static final double LEAST_SPEED = 1;

    /* Least speeds, in rad/s, to tear each kind up */
    static final int WEB_SPEED = 256;
    static final int LEAF_SPEED = 4096;
    static final int GRASS_SPEED = 1024;
    static final int FIRE_SPEED = 64;
    static final int HARVEST_SPEED = 512;

    private boolean wide;

    public FanBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FAN.get(), pos, state);
    }

    public boolean wide() {
        return wide;
    }

    void fitDiffuser() {
        wide = true;
        setChanged();
    }

    private Direction facing() {
        return getBlockState().getValue(FanBlock.FACING);
    }

    int range(long power) {
        if (power < MIN_POWER) {
            return 0;
        }
        long past = Math.min(power - MIN_POWER, MAX_POWER);
        return (int) Math.min(RANGE + past / (wide ? WIDE_FALLOFF : FALLOFF), MAX_RANGE);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        Direction f = facing();
        int range = range(in.power());
        for (int i = 1; i <= range; i++) {
            if (stops(level, worldPosition.relative(f, i))) {
                range = i;
                break;
            }
        }
        blow(level, f, range, Math.min(in.power(), MAX_POWER));
        for (int i = 1; i <= range; i++) {
            BlockPos p = worldPosition.relative(f, i);
            for (BlockPos q : crossSection(p, f)) {
                tear(level, q, in.omega());
            }
            if (level.getBlockEntity(p) instanceof CoolingFinBlockEntity fin) {
                fin.fanned(level, in.power());
            }
        }
        if (nearFire(level)) {
            for (int i = 1; i <= range; i++) {
                for (BlockPos q : crossSection(worldPosition.relative(f, i), f)) {
                    if (level.getRandom().nextInt(60) == 0 && level.getBlockState(q).canBeReplaced()) {
                        level.setBlockAndUpdate(q, BaseFireBlock.getState(level, q));
                    }
                }
            }
        }
    }

    private static boolean isCrop(BlockState s) {
        return s.getBlock() instanceof CropBlock || s.getBlock() instanceof NetherWartBlock
                || s.getBlock() instanceof CocoaBlock || s.is(Blocks.MELON) || s.is(Blocks.PUMPKIN);
    }

    /* Its air goes no farther than the first solid block, crops aside, which it still reaches */
    private static boolean stops(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && !isCrop(s) && (s.isSolidRender() || !s.getCollisionShape(level, p).isEmpty());
    }

    /*
     * The blocks it works on at each step: three across and three up from its own level, or three by three
     * round its line when it blows up or down
     */
    private static List<BlockPos> crossSection(BlockPos p, Direction f) {
        if (f.getAxis() == Direction.Axis.Y) {
            return BlockPos.betweenClosedStream(p.offset(-1, 0, -1), p.offset(1, 0, 1)).map(BlockPos::immutable)
                    .toList();
        }
        Direction left = f.getCounterClockWise();
        return BlockPos.betweenClosedStream(p.relative(left), p.relative(left.getOpposite()).above(2))
                .map(BlockPos::immutable).toList();
    }

    /* Everything in the stream is driven along it at a metre a tick at least, more for the light and near */
    private void blow(ServerLevel level, Direction f, int range, long power) {
        AABB zone = new AABB(worldPosition.relative(f)).expandTowards(Vec3.atLowerCornerOf(f.getUnitVec3i())
                .scale(range - 1));
        if (wide) {
            Vec3 across = new Vec3(f.getStepX() == 0 ? 1 : 0, f.getStepY() == 0 ? 1 : 0, f.getStepZ() == 0 ? 1 : 0);
            zone = zone.inflate(across.x, across.y, across.z);
        }
        double base = power * PUSH * (wide ? 0.125 : 1);
        int dir = f.getAxisDirection().getStep();
        Direction.Axis axis = f.getAxis();
        for (Entity e : level.getEntitiesOfClass(Entity.class, zone, e -> e.isAlive() && !e.isSpectator())) {
            Vec3 v = e.getDeltaMovement();
            double along = v.get(axis) * dir;
            if (along >= LEAST_SPEED) {
                continue;
            }
            double d = Math.abs(e.position().get(axis) - worldPosition.get(axis));
            double mass = Math.max(1, e.getBbWidth() * e.getBbWidth() * e.getBbHeight() * 100);
            double speed = Math.max(Math.abs(along) + base / (mass * Math.max(1, d)), LEAST_SPEED);
            double set = dir * speed + (dir > 0 && axis != Direction.Axis.Y ? 0.004 : 0);
            e.setDeltaMovement(axis == Direction.Axis.X ? set : v.x, axis == Direction.Axis.Y ? set : v.y,
                    axis == Direction.Axis.Z ? set : v.z);
            e.hurtMarked = true;
        }
    }

    /* Each block it can move is taken now and then, the faster it turns the more often */
    private static void tear(ServerLevel level, BlockPos p, int speed) {
        BlockState s = level.getBlockState(p);
        boolean grass = s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
                || s.is(Blocks.LARGE_FERN) || s.is(Blocks.DEAD_BUSH) || s.is(Blocks.SHORT_DRY_GRASS)
                || s.is(Blocks.TALL_DRY_GRASS) || s.is(Blocks.BUSH);
        boolean crop = isCrop(s);
        int least;
        if (s.is(Blocks.COBWEB)) {
            least = WEB_SPEED;
        } else if (s.is(BlockTags.LEAVES)) {
            least = LEAF_SPEED;
        } else if (grass) {
            least = GRASS_SPEED;
        } else if (s.is(BlockTags.FIRE) || s.is(Blocks.SNOW)) {
            least = FIRE_SPEED;
        } else if (crop) {
            least = HARVEST_SPEED;
        } else {
            return;
        }
        int chance = Math.max(50, 600 - 25 * Mth.log2(Math.max(1, speed)));
        if (grass) {
            chance = Math.max(1, chance / 3);
        }
        if (level.getRandom().nextInt(chance) > 0 || speed < least) {
            return;
        }
        if (crop) {
            harvest(level, p, s);
        } else {
            level.destroyBlock(p, true);
        }
    }

    /* Ripe crops drop their yield, one seed kept back to grow again; melons and pumpkins go whole */
    private static void harvest(ServerLevel level, BlockPos p, BlockState s) {
        BlockState replanted;
        if (s.getBlock() instanceof CropBlock c) {
            replanted = c.isMaxAge(s) ? c.getStateForAge(0) : null;
        } else if (s.getBlock() instanceof NetherWartBlock) {
            replanted = s.getValue(NetherWartBlock.AGE) == NetherWartBlock.MAX_AGE
                    ? s.setValue(NetherWartBlock.AGE, 0) : null;
        } else if (s.getBlock() instanceof CocoaBlock) {
            replanted = s.getValue(CocoaBlock.AGE) == CocoaBlock.MAX_AGE ? s.setValue(CocoaBlock.AGE, 0) : null;
        } else {
            level.destroyBlock(p, true);
            return;
        }
        if (replanted == null) {
            return;
        }
        List<ItemStack> drops = Block.getDrops(s, level, p, null);
        for (ItemStack d : drops) {
            if (d.is(s.getBlock().asItem())) {
                d.shrink(1);
                break;
            }
        }
        drops.forEach(d -> Block.popResource(level, p, d));
        level.setBlockAndUpdate(p, replanted);
    }

    private boolean nearFire(ServerLevel level) {
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(worldPosition.relative(d));
            if (s.is(BlockTags.FIRE) || s.getFluidState().is(FluidTags.LAVA)) {
                return true;
            }
        }
        return false;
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
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (wide && level != null) {
            Block.popResource(level, pos, new ItemStack(TorsionItems.DIFFUSER.get()));
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("wide", wide);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        wide = in.getBooleanOr("wide", false);
    }

    @Override
    public int range() {
        return range(input().power());
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
