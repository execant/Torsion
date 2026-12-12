/*
 * Laser gun: 8 MW and up. While powered its beam is always lit, out to
 * 256 blocks along wherever it points. Living things in the beam take 4
 * damage a tick and burn for 7 seconds. The first block the beam
 * changes ends it: sand turns to glass, stone and cobblestone melt,
 * grass and mycelium bake to dirt, dirt and farmland to sand, gravel to
 * cobblestone, plants burn away, other flammable blocks catch fire and
 * ice and snow thaw. Netherrack blows apart, TNT is lit, and full
 * opaque blocks stop it.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionDamage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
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

public final class LaserGunBlockEntity extends TurretBlockEntity {
    static final long MIN_POWER = 8388608;
    static final int RANGE = 256;
    static final float DAMAGE = 4;
    static final int BURN_SECONDS = 7;
    static final float NETHERRACK_BLAST = 3;
    private static final double STEP = 0.5;
    /* The beam strikes what comes within a block of it */
    private static final double REACH = 1;
    private static final Map<Block, Block> CHANGES = Map.ofEntries(
            Map.entry(Blocks.SAND, Blocks.GLASS), Map.entry(Blocks.RED_SAND, Blocks.GLASS),
            Map.entry(Blocks.STONE, Blocks.LAVA), Map.entry(Blocks.COBBLESTONE, Blocks.LAVA),
            Map.entry(Blocks.STONE_BRICKS, Blocks.LAVA), Map.entry(Blocks.MOSSY_STONE_BRICKS, Blocks.LAVA),
            Map.entry(Blocks.CRACKED_STONE_BRICKS, Blocks.LAVA), Map.entry(Blocks.CHISELED_STONE_BRICKS, Blocks.LAVA),
            Map.entry(Blocks.SANDSTONE, Blocks.LAVA), Map.entry(Blocks.CHISELED_SANDSTONE, Blocks.LAVA),
            Map.entry(Blocks.CUT_SANDSTONE, Blocks.LAVA),
            Map.entry(Blocks.GRASS_BLOCK, Blocks.DIRT), Map.entry(Blocks.MYCELIUM, Blocks.DIRT),
            Map.entry(Blocks.PODZOL, Blocks.SAND), Map.entry(Blocks.DIRT, Blocks.SAND),
            Map.entry(Blocks.COARSE_DIRT, Blocks.SAND), Map.entry(Blocks.FARMLAND, Blocks.SAND),
            Map.entry(Blocks.GRAVEL, Blocks.COBBLESTONE),
            Map.entry(Blocks.SHORT_GRASS, Blocks.AIR), Map.entry(Blocks.TALL_GRASS, Blocks.AIR),
            Map.entry(Blocks.FERN, Blocks.AIR), Map.entry(Blocks.LARGE_FERN, Blocks.AIR),
            Map.entry(Blocks.COBWEB, Blocks.AIR), Map.entry(Blocks.SNOW, Blocks.AIR),
            Map.entry(Blocks.RED_MUSHROOM, Blocks.AIR), Map.entry(Blocks.BROWN_MUSHROOM, Blocks.AIR),
            Map.entry(Blocks.DEAD_BUSH, Blocks.AIR), Map.entry(Blocks.VINE, Blocks.AIR),
            Map.entry(Blocks.LILY_PAD, Blocks.AIR),
            Map.entry(Blocks.ICE, Blocks.WATER), Map.entry(Blocks.SNOW_BLOCK, Blocks.WATER));

    private int beam;

    public LaserGunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.LASER_GUN.get(), pos, state);
    }

    /** How far the beam reaches from the muzzle; 0 when off. */
    public int beam() {
        return beam;
    }

    @Override
    long minPower() {
        return MIN_POWER;
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    void idle(ServerLevel level) {
        show(0);
    }

    @Override
    void act(ServerLevel level, Drive in, @Nullable Vec3 target) {
        Vec3 start = muzzle();
        Vec3 dir = aim();
        double length = RANGE;
        for (double i = 0; i <= RANGE; i += STEP) {
            if (strike(level, BlockPos.containing(start.add(dir.scale(i))))) {
                length = i + 1;
                break;
            }
        }
        Vec3 end = start.add(dir.scale(length));
        AABB around = new AABB(start, end).inflate(REACH);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, around,
                e -> e.getBoundingBox().inflate(REACH).clip(start, end).isPresent())) {
            e.hurtServer(level, level.damageSources().source(TorsionDamage.LASER), DAMAGE);
            e.igniteForSeconds(BURN_SECONDS);
            FrozenEffect.thaw(e);
        }
        show(Mth.ceil(length));
    }

    private static @Nullable Block change(BlockState state) {
        Block into = CHANGES.get(state.getBlock());
        if (into != null) {
            return into;
        }
        if (state.is(BlockTags.SMALL_FLOWERS) || state.is(BlockTags.CROPS)) {
            return Blocks.AIR;
        }
        return null;
    }

    /* True where the beam ends */
    private static boolean strike(ServerLevel level, BlockPos at) {
        BlockState state = level.getBlockState(at);
        if (state.isAir()) {
            return false;
        }
        Block into = change(state);
        if (into == null && state.isFlammable(level, at, Direction.UP)) {
            into = Blocks.FIRE;
        }
        if (into != null) {
            level.setBlockAndUpdate(at, into == Blocks.FIRE ? BaseFireBlock.getState(level, at)
                    : into.defaultBlockState());
            return true;
        }
        Vec3 c = Vec3.atCenterOf(at);
        if (state.is(Blocks.NETHERRACK)) {
            level.explode(null, c.x, c.y, c.z, NETHERRACK_BLAST, true, Level.ExplosionInteraction.TNT);
            return true;
        }
        if (state.is(Blocks.TNT)) {
            level.removeBlock(at, false);
            PrimedTnt tnt = new PrimedTnt(level, c.x, at.getY(), c.z, null);
            level.addFreshEntity(tnt);
            level.playSound(null, tnt.getX(), tnt.getY(), tnt.getZ(), SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1, 1);
            level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 1, 0.3, 0.3, 0.3, 0);
            return true;
        }
        return state.isSolidRender();
    }

    private void show(int length) {
        if (beam != length) {
            beam = length;
            sync();
        }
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
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }
}
