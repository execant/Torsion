/*
 * Pipe block: joins pipes of a kind that passes fluid to it and machines
 * that take or give a fluid it carries
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;

public final class FluidPipeBlock extends PipeBlock implements EntityBlock {
    private static final float SIZE = 8.0F;
    /* Hoses burn like planks */
    private static final int SPREAD = 5;
    private static final int FLAMMABILITY = 20;

    private final PipeKind kind;

    public FluidPipeBlock(Properties props, PipeKind kind) {
        super(SIZE, props);
        this.kind = kind;
        BlockState s = stateDefinition.any();
        for (var p : PROPERTY_BY_DIRECTION.values()) {
            s = s.setValue(p, false);
        }
        registerDefaultState(s);
    }

    public PipeKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<FluidPipeBlock> codec() {
        throw new UnsupportedOperationException("pipes are not data-driven");
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    /** Whether a pipe of {@code kind} at {@code pos} joins what is on its {@code side}. */
    public static boolean joins(PipeKind kind, BlockGetter level, BlockPos pos, Direction side) {
        BlockPos next = pos.relative(side);
        BlockState s = level.getBlockState(next);
        if (s.getBlock() instanceof FluidPipeBlock pipe) {
            return kind.joins(pipe.kind);
        }
        BlockEntity be = level.getBlockEntity(next);
        if (!kind.touchesMachines()) {
            return false;
        }
        if (be instanceof FluidPort port) {
            return port.joins(kind, side.getOpposite());
        }
        return be != null && level instanceof Level l
                && l.getCapability(Capabilities.Fluid.BLOCK, next, s, be, side.getOpposite()) != null;
    }

    /* Two bypasses stay joined once either was placed against the other */
    private boolean connects(BlockGetter level, BlockPos pos, BlockState state, Direction side) {
        BlockState next = level.getBlockState(pos.relative(side));
        if (kind == PipeKind.BYPASS && next.is(this)) {
            return state.getValue(PROPERTY_BY_DIRECTION.get(side))
                    || next.getValue(PROPERTY_BY_DIRECTION.get(side.getOpposite()));
        }
        return joins(kind, level, pos, side);
    }

    private BlockState joined(BlockGetter level, BlockPos pos, BlockState state) {
        for (Direction d : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), connects(level, pos, state, d));
        }
        return state;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState state = defaultBlockState();
        Direction against = ctx.getClickedFace().getOpposite();
        if (kind == PipeKind.BYPASS && ctx.getLevel().getBlockState(ctx.getClickedPos().relative(against)).is(this)) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(against), true);
        }
        return joined(ctx.getLevel(), ctx.getClickedPos(), state);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(level, pos, state, side));
    }

    /* Placed without a player, as by a command or a structure */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BlockState now = joined(level, pos, state);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_CLIENTS);
        }
    }

    /* A machine's sides can change without the block changing, as when it turns */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbour,
            @Nullable Orientation orientation, boolean moved) {
        BlockState now = joined(level, pos, state);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_ALL);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FluidPipeBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.sendOverlayMessage(be.amount() > 0
                    ? Component.translatable("message.torsion.pipe", be.fluid().getFluidType().getDescription(),
                            String.format("%,d", be.amount()))
                    : Component.translatable("message.torsion.pipe.empty"));
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return kind == PipeKind.HOSE;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return kind == PipeKind.HOSE ? FLAMMABILITY : 0;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction side) {
        return kind == PipeKind.HOSE ? SPREAD : 0;
    }

    /* A burning hose sets the hoses beside it alight and may blow up its lubricant */
    @Override
    public boolean onCaughtFire(BlockState state, Level level, BlockPos pos, @Nullable Direction side,
            @Nullable LivingEntity igniter) {
        if (kind != PipeKind.HOSE || level.isClientSide()) {
            return false;
        }
        boolean full = level.getBlockEntity(pos) instanceof FluidPipeBlockEntity be && be.amount() > 0;
        for (Direction d : Direction.values()) {
            BlockPos next = pos.relative(d);
            if (level.getRandom().nextInt(3) > 0 && level.getBlockState(next).is(this)) {
                level.scheduleTick(next, this, full ? 5 + level.getRandom().nextInt(15)
                        : 10 + level.getRandom().nextInt(30));
            }
        }
        if (full && level.getRandom().nextInt(4) == 0) {
            level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, true,
                    Level.ExplosionInteraction.NONE);
        }
        return false;
    }

    /* A hose that caught from its neighbour burns out in turn */
    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        onCaughtFire(state, level, pos, null, null);
        level.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPipeBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != TorsionBlockEntities.PIPE.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<FluidPipeBlockEntity>) FluidPipeBlockEntity::serverTick;
    }
}
