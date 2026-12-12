/*
 * Pile driver: hoists a heavy hammer and drops it on the 5x5 layer below,
 * breaking a layer before it drives its pile down to the next; each
 * blow shakes everything around it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.HashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractSkullBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

public final class PileDriverBlockEntity extends DriveBlockEntity {
    static final int MIN_TORQUE = 80000;
    /* Power to lift the hammer for each block it falls */
    static final long LIFT_POWER = 16384;
    /* Ticks between blows at just the power needed; more power is quicker in proportion */
    static final int PERIOD = 300;
    /* Glass and the like shatter this far from the hammer */
    static final int SHATTER = 5;
    static final int SHAKE = 26;
    static final int NAUSEA_REACH = 15;

    private int depth;
    private int timer;
    /* Blows taken by blocks that need more than one; forgotten when the world unloads it */
    private final Map<BlockPos, Integer> hits = new HashMap<>();

    public PileDriverBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PILE_DRIVER.get(), pos, state);
    }

    public int depth() {
        return depth;
    }

    private Direction.Axis axis() {
        return getBlockState().getValue(PileDriverBlock.AXIS);
    }

    /* Blows a block takes before it breaks */
    static int toughness(BlockState s) {
        return s.is(Blocks.OBSIDIAN) || s.is(Blocks.CRYING_OBSIDIAN) ? 5 : 1;
    }

    /* How many layers under the struck one a block shatters from the shock */
    static int fragility(BlockState s) {
        if (s.is(Tags.Blocks.GLASS_BLOCKS)) {
            return 4;
        }
        if (s.is(Blocks.GLOWSTONE)) {
            return 3;
        }
        if (s.is(Blocks.NETHERRACK)) {
            return 2;
        }
        return s.is(BlockTags.WOOL) ? 1 : 0;
    }

    /* What a blow leaves of a block: crushed stone stays as rubble, null where it breaks out */
    static @Nullable BlockState crushed(BlockState s) {
        if (s.is(Blocks.STONE)) {
            return Blocks.COBBLESTONE.defaultBlockState();
        }
        if (s.is(Blocks.DEEPSLATE)) {
            return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        }
        if (s.is(Blocks.STONE_BRICKS)) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        return null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction.Axis axis = axis();
        Drive in = Drive.sum(DriveSource.read(level, worldPosition, Direction.fromAxisAndDirection(axis,
                Direction.AxisDirection.POSITIVE)), DriveSource.read(level, worldPosition,
                Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE)));
        setInput(in);
        long need = LIFT_POWER * (depth + 1);
        if (in.power() < need || in.torque() < MIN_TORQUE) {
            return;
        }
        if (++timer < Math.max(1, PERIOD / (in.power() / need))) {
            return;
        }
        timer = 0;
        BlockPos layer = worldPosition.below(depth + 1);
        if (layer.getY() < level.getMinY()) {
            return;
        }
        if (smash(level, layer)) {
            drive(level);
        }
        BlockPos hammer = worldPosition.below(depth + 1);
        level.playSound(null, hammer, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 1.5F, 0.5F);
        crush(level, hammer);
        shake(level, hammer);
        shatter(level, hammer);
        setChanged();
    }

    private static boolean corner(int i, int j) {
        return Math.abs(i * j) == 4;
    }

    /* One blow on the layer; true once nothing but fluid is left in it */
    private boolean smash(ServerLevel level, BlockPos layer) {
        boolean cleared = true;
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                if (corner(i, j)) {
                    continue;
                }
                BlockPos p = layer.offset(i, 0, j);
                for (int h = 1; h <= 4; h++) {
                    BlockPos under = p.below(h);
                    if (fragility(level.getBlockState(under)) >= h) {
                        level.destroyBlock(under, true);
                    }
                }
                strike(level, p);
                BlockState after = level.getBlockState(p);
                cleared &= after.isAir() || !after.getFluidState().isEmpty() && after.canBeReplaced();
            }
        }
        return cleared;
    }

    private void strike(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir() || s.canBeReplaced() && !s.getFluidState().isEmpty() || s.getDestroySpeed(level, p) < 0
                || s.is(TorsionBlocks.PILE.get())) {
            return;
        }
        int n = hits.merge(p.immutable(), 1, Integer::sum);
        if (n < toughness(s)) {
            return;
        }
        hits.remove(p);
        BlockState rubble = crushed(s);
        if (rubble != null) {
            level.setBlockAndUpdate(p, rubble);
        } else {
            level.destroyBlock(p, true);
        }
    }

    /* Through the cleared layer, and on through any air under it, standing pile in the way it has come */
    private void drive(ServerLevel level) {
        do {
            depth++;
            level.setBlockAndUpdate(worldPosition.below(depth), TorsionBlocks.PILE.get().defaultBlockState());
        } while (worldPosition.below(depth + 1).getY() >= level.getMinY()
                && level.getBlockState(worldPosition.below(depth + 1)).isAir());
    }

    /* Nothing caught under the hammer lives */
    private static void crush(ServerLevel level, BlockPos hammer) {
        AABB under = new AABB(hammer).inflate(0.5, 2, 0.5);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, under)) {
            e.hurtServer(level, level.damageSources().inWall(), Float.MAX_VALUE);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(hammer.below())),
                hammer.getX() + 0.5, hammer.getY() + 0.1, hammer.getZ() + 0.5, 40, 1.5, 0.1, 1.5, 0.2);
    }

    /* Everything standing nearby is thrown up, the nearer the higher, and players are left dizzy */
    private static void shake(ServerLevel level, BlockPos hammer) {
        Vec3 c = Vec3.atCenterOf(hammer);
        for (Entity e : level.getEntities((Entity) null, new AABB(hammer).inflate(SHAKE))) {
            double d = Math.max(1, e.position().distanceTo(c));
            if (e.onGround()) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.5 / Math.sqrt(d), 0));
                e.hurtMarked = true;
            }
            if (e instanceof Player p && !p.isCreative() && !p.isSpectator() && d <= NAUSEA_REACH) {
                p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 150, 10));
            }
        }
    }

    private static void shatter(ServerLevel level, BlockPos hammer) {
        for (BlockPos p : BlockPos.betweenClosed(hammer.offset(-SHATTER, -SHATTER, -SHATTER),
                hammer.offset(SHATTER, SHATTER, SHATTER))) {
            shatter(level, p.immutable(), level.getBlockState(p));
        }
        for (HangingEntity e : level.getEntitiesOfClass(HangingEntity.class, new AABB(hammer).inflate(SHATTER))) {
            e.hurtServer(level, level.damageSources().generic(), 100);
        }
    }

    private static void shatter(ServerLevel level, BlockPos p, BlockState s) {
        if (s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(Blocks.GLOWSTONE)
                || s.is(Blocks.CACTUS) || s.is(Blocks.SUGAR_CANE) || s.is(Blocks.VINE) || s.is(Blocks.LILY_PAD)
                || s.is(BlockItemTags.SAPLINGS.block()) || s.is(BlockTags.FLOWER_POTS) || s.is(Blocks.SHORT_GRASS)
                || s.is(Blocks.TALL_GRASS) || s.getBlock() instanceof AbstractSkullBlock) {
            level.destroyBlock(p, true);
        } else if (s.is(Blocks.ICE)) {
            level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
            Block.popResource(level, p, new ItemStack(Items.ICE));
        } else if (s.is(Blocks.COBWEB)) {
            level.removeBlock(p, false);
            Block.popResource(level, p, new ItemStack(Items.STRING));
        } else if (s.getBlock() instanceof FallingBlock && FallingBlock.isFree(level.getBlockState(p.below()))) {
            FallingBlockEntity.fall(level, p, s);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        for (int i = 1; i <= depth && level.getBlockState(pos.below(i)).is(TorsionBlocks.PILE.get()); i++) {
            level.removeBlock(pos.below(i), false);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face.getAxis() == axis() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, LIFT_POWER * (depth + 1));
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("depth", depth);
        out.putInt("timer", timer);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        depth = Math.max(0, in.getIntOr("depth", 0));
        timer = Math.max(0, in.getIntOr("timer", 0));
    }
}
