/*
 * Heat ray: 2 MW and up, a beam 8 blocks long and a block longer for
 * each 256 W more, to 128. Whatever stands in it burns, 2 seconds and
 * 16 more for each 2 MW. Flammable blocks it crosses are set alight,
 * and some it works on in turn: plants and water burnt away, stone
 * melted, ice thawed, dirt baked to sand and sand to glass, TNT lit,
 * netherrack blown apart. Each takes longer the further down the beam
 * it is, and less the more power there is, holding the beam back
 * while it heats. Full opaque blocks stop it.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.Map;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HeatRayBlockEntity extends DriveBlockEntity implements Ranged, Gauged {
    static final long MIN_POWER = 2097152;
    static final int FALLOFF = 256;
    static final int BASE_RANGE = 8;
    static final int MAX_RANGE = 128;
    static final int BASE_BURN = 2;
    static final int BURN_PER_STEP = 16;
    static final float NETHERRACK_BLAST = 5;

    /*
     * What the beam does to a block: turn it into another, after a wait of
     * 4 ticks a block down the beam over the divisor times the power in
     * steps of 2 MW, or at once (divisor 0) or after a fixed wait
     */
    private record Heat(@Nullable Block into, int divisor, int fixed, boolean stops) {
        static Heat change(Block into) {
            return new Heat(into, 1, 0, true);
        }

        static Heat melt(Block into, int divisor) {
            return new Heat(into, divisor, 0, false);
        }

        int delay(long steps, int dist) {
            return divisor == 0 ? fixed : (int) Math.min(Integer.MAX_VALUE, 4L * dist / (divisor * steps));
        }
    }

    private static final Heat CLEAR = Heat.melt(Blocks.AIR, 8);
    private static final Heat LAVA = Heat.melt(Blocks.LAVA, 2);
    private static final Heat THAW = Heat.melt(Blocks.WATER, 8);
    private static final Heat IGNITE = new Heat(null, 0, 0, false);
    private static final Heat LIGHT = new Heat(null, 0, 0, false);
    private static final Heat BLAST = new Heat(null, 0, 6, true);
    private static final Map<Block, Heat> HEATS = Map.ofEntries(
            Map.entry(Blocks.SHORT_GRASS, CLEAR), Map.entry(Blocks.TALL_GRASS, CLEAR),
            Map.entry(Blocks.FERN, CLEAR), Map.entry(Blocks.LARGE_FERN, CLEAR),
            Map.entry(Blocks.RED_MUSHROOM, CLEAR), Map.entry(Blocks.BROWN_MUSHROOM, CLEAR),
            Map.entry(Blocks.DEAD_BUSH, CLEAR), Map.entry(Blocks.VINE, CLEAR),
            Map.entry(Blocks.LILY_PAD, CLEAR), Map.entry(Blocks.COBWEB, CLEAR),
            Map.entry(Blocks.SNOW, CLEAR), Map.entry(Blocks.WATER, CLEAR),
            Map.entry(Blocks.COBBLESTONE, LAVA), Map.entry(Blocks.STONE, LAVA),
            Map.entry(Blocks.SANDSTONE, LAVA), Map.entry(Blocks.CHISELED_SANDSTONE, LAVA),
            Map.entry(Blocks.CUT_SANDSTONE, LAVA), Map.entry(Blocks.STONE_BRICKS, LAVA),
            Map.entry(Blocks.MOSSY_STONE_BRICKS, LAVA), Map.entry(Blocks.CRACKED_STONE_BRICKS, LAVA),
            Map.entry(Blocks.CHISELED_STONE_BRICKS, LAVA),
            Map.entry(Blocks.ICE, THAW), Map.entry(Blocks.SNOW_BLOCK, THAW),
            Map.entry(Blocks.GRAVEL, Heat.change(Blocks.COBBLESTONE)),
            Map.entry(Blocks.MOSSY_COBBLESTONE, Heat.change(Blocks.COBBLESTONE)),
            Map.entry(Blocks.GRASS_BLOCK, Heat.change(Blocks.DIRT)),
            Map.entry(Blocks.MYCELIUM, Heat.change(Blocks.DIRT)),
            Map.entry(Blocks.DIRT, Heat.change(Blocks.SAND)), Map.entry(Blocks.COARSE_DIRT, Heat.change(Blocks.SAND)),
            Map.entry(Blocks.FARMLAND, Heat.change(Blocks.SAND)), Map.entry(Blocks.PODZOL, Heat.change(Blocks.SAND)),
            Map.entry(Blocks.SAND, Heat.change(Blocks.GLASS)), Map.entry(Blocks.RED_SAND, Heat.change(Blocks.GLASS)),
            Map.entry(Blocks.TNT, LIGHT), Map.entry(Blocks.NETHERRACK, BLAST));

    private int heat;
    private int beam;

    public HeatRayBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.HEAT_RAY.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(HeatRayBlock.FACING);
    }

    /** How far the beam reaches, in blocks out from the front; 0 when off. */
    public int beam() {
        return beam;
    }

    static int range(Drive in) {
        return (int) Math.min(MAX_RANGE, BASE_RANGE + (in.power() - MIN_POWER) / FALLOFF);
    }

    static int burnSeconds(Drive in) {
        return BASE_BURN + (int) (BURN_PER_STEP * in.power() / MIN_POWER);
    }

    private static @Nullable Heat heatOf(BlockState state) {
        Heat h = HEATS.get(state.getBlock());
        if (h != null) {
            return h;
        }
        if (state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.CROPS)) {
            return CLEAR;
        }
        if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS)) {
            return IGNITE;
        }
        return null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction facing = facing();
        Drive in = DriveSource.read(level, worldPosition, facing.getOpposite());
        setInput(in);
        if (in.power() < MIN_POWER) {
            show(0);
            return;
        }
        heat++;
        int range = range(in);
        int step = 0;
        boolean blocked = false;
        while (!blocked && step + 1 < range) {
            step++;
            BlockPos at = worldPosition.relative(facing, step);
            BlockState state = level.getBlockState(at);
            if (!state.isAir() && state.isFlammable(level, at, Direction.UP)) {
                ignite(level, at);
            }
            blocked = affect(level, at, state, in, step) || state.isSolidRender();
        }
        burn(level, in, facing, step);
        show(step);
    }

    /* The beam holds at a block still heating, and at one it has just changed */
    private boolean affect(ServerLevel level, BlockPos at, BlockState state, Drive in, int step) {
        Heat h = heatOf(state);
        if (h == null) {
            return false;
        }
        if (heat < h.delay(in.power() / MIN_POWER, step)) {
            return true;
        }
        heat = 0;
        RandomSource rand = level.getRandom();
        Vec3 c = Vec3.atCenterOf(at);
        if (h == IGNITE) {
            ignite(level, at);
        } else if (h == LIGHT) {
            level.removeBlock(at, false);
            PrimedTnt tnt = new PrimedTnt(level, c.x, at.getY(), c.z, null);
            level.addFreshEntity(tnt);
            level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
        } else if (h == BLAST) {
            level.explode(null, c.x, c.y, c.z, NETHERRACK_BLAST, true, Level.ExplosionInteraction.TNT);
        } else {
            level.setBlockAndUpdate(at, h.into().defaultBlockState());
            if (h.into() == Blocks.LAVA) {
                level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 1, 0.3, 0.3, 0.3, 0);
            }
            if (!h.stops()) {
                level.playSound(null, at, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F,
                        2.6F + (rand.nextFloat() - rand.nextFloat()) * 0.8F);
            }
        }
        return h.stops();
    }

    /* Fire on each open side */
    private static void ignite(ServerLevel level, BlockPos at) {
        for (Direction d : Direction.values()) {
            BlockPos n = at.relative(d);
            if (level.getBlockState(n).isAir()) {
                level.setBlockAndUpdate(n, BaseFireBlock.getState(level, n));
            }
        }
    }

    private void burn(ServerLevel level, Drive in, Direction facing, int step) {
        if (step == 0) {
            return;
        }
        BlockPos first = worldPosition.relative(facing);
        AABB zone = new AABB(first).minmax(new AABB(worldPosition.relative(facing, step)));
        for (Entity e : level.getEntitiesOfClass(Entity.class, zone, e -> !(e instanceof ItemEntity))) {
            e.igniteForSeconds(burnSeconds(in));
            if (e instanceof PrimedTnt) {
                level.sendParticles(ParticleTypes.LAVA, e.getX(), e.getY(), e.getZ(), 1, 0.3, 0.3, 0.3, 0);
            }
        }
    }

    private void show(int length) {
        if (beam != length) {
            beam = length;
            sync();
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("beam", beam);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        beam = in.getIntOr("beam", 0);
    }

    @Override
    public void gauge(Consumer<Component> out) {
        if (input().power() >= MIN_POWER) {
            out.accept(PowerGaugeItem.line("burn", burnSeconds(input())));
        }
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int range() {
        return input().power() < MIN_POWER ? 0 : range(input());
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
