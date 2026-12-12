/*
 * Reservoir block: an open steel tank whose walls give way to the
 * reservoirs beside it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;

public final class ReservoirBlock extends BaseEntityBlock {
    public static final MapCodec<ReservoirBlock> CODEC = simpleCodec(ReservoirBlock::new);

    /** Whether the reservoir on that side joins this one, leaving no wall between: neither holds another liquid. */
    public static final Map<Direction, BooleanProperty> JOINED = Map.of(
            Direction.NORTH, PipeBlock.NORTH, Direction.EAST, PipeBlock.EAST,
            Direction.SOUTH, PipeBlock.SOUTH, Direction.WEST, PipeBlock.WEST);
    /** A glass pane laid over the top, which keeps rain and creatures out. */
    public static final BooleanProperty COVERED = BooleanProperty.create("covered");

    private static final VoxelShape FLOOR = Block.box(0, 0, 0, 16, 1, 16);
    private static final VoxelShape LID = Block.box(1, 14, 1, 15, 15, 15);
    private static final Map<Direction, VoxelShape> WALLS = Map.of(
            Direction.NORTH, Block.box(0, 0, 0, 16, 16, 1), Direction.SOUTH, Block.box(0, 0, 15, 16, 16, 16),
            Direction.WEST, Block.box(0, 0, 0, 1, 16, 16), Direction.EAST, Block.box(15, 0, 0, 16, 16, 16));

    private final Function<BlockState, VoxelShape> shapes;

    public ReservoirBlock(Properties props) {
        super(props);
        BlockState s = stateDefinition.any().setValue(COVERED, false);
        for (BooleanProperty p : JOINED.values()) {
            s = s.setValue(p, false);
        }
        registerDefaultState(s);
        shapes = getShapeForEachState(ReservoirBlock::shape);
    }

    private static VoxelShape shape(BlockState state) {
        VoxelShape s = state.getValue(COVERED) ? Shapes.or(FLOOR, LID) : FLOOR;
        for (var e : JOINED.entrySet()) {
            if (!state.getValue(e.getValue())) {
                s = Shapes.or(s, WALLS.get(e.getKey()));
            }
        }
        return s;
    }

    @Override
    protected MapCodec<ReservoirBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COVERED);
        JOINED.values().forEach(builder::add);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shapes.apply(state);
    }

    private static Fluid held(LevelReader level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ReservoirBlockEntity be ? be.fluid() : Fluids.EMPTY;
    }

    private boolean joins(LevelReader level, BlockPos pos, Direction side) {
        BlockPos n = pos.relative(side);
        if (!level.getBlockState(n).is(this)) {
            return false;
        }
        Fluid a = held(level, pos);
        Fluid b = held(level, n);
        return a == Fluids.EMPTY || b == Fluids.EMPTY || a.isSame(b);
    }

    private BlockState joined(LevelReader level, BlockPos pos, BlockState state) {
        for (var e : JOINED.entrySet()) {
            state = state.setValue(e.getValue(), joins(level, pos, e.getKey()));
        }
        return state;
    }

    /** Sets the walls of the reservoir at {@code pos} and those beside it afresh, as when its liquid changes. */
    void rejoin(Level level, BlockPos pos) {
        for (BlockPos p : new BlockPos[] {pos, pos.north(), pos.east(), pos.south(), pos.west()}) {
            BlockState s = level.getBlockState(p);
            BlockState now = s.is(this) ? joined(level, p, s) : s;
            if (now != s) {
                level.setBlock(p, now, Block.UPDATE_CLIENTS);
            }
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return joined(ctx.getLevel(), ctx.getClickedPos(), defaultBlockState());
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        BooleanProperty p = JOINED.get(side);
        return p == null ? state : state.setValue(p, joins(level, pos, side));
    }

    /* Placed without a player, as by a command or a structure */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        BlockState now = joined(level, pos, state);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_CLIENTS);
        }
    }

    /* After a filled reservoir's liquid has come off the item */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        rejoin(level, pos);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Items.GLASS_PANE) && !state.getValue(COVERED)) {
            if (!level.isClientSide()) {
                level.setBlockAndUpdate(pos, state.setValue(COVERED, true));
                stack.consume(1, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (!level.isClientSide() && FluidUtil.interactWithFluidHandler(player, hand, level, pos, null, null)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
            InsideBlockEffectApplier effects, boolean precise) {
        if (!level.isClientSide() && !state.getValue(COVERED)
                && level.getBlockEntity(pos) instanceof ReservoirBlockEntity be) {
            be.touch(entity);
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof ReservoirBlockEntity be ? be.signal() : 0;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ReservoirBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != TorsionBlockEntities.RESERVOIR.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<ReservoirBlockEntity>) ReservoirBlockEntity::serverTick;
    }
}
