/*
 * Cooling fin block: a plate of fins fixed to the face it was placed on
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CoolingFinBlock extends BaseEntityBlock implements Adjustable {
    public static final MapCodec<CoolingFinBlock> CODEC = simpleCodec(CoolingFinBlock::new);

    /** The face of the machine it cools. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /* A base plate against the machine and fins standing out from it */
    private static final Map<Direction, VoxelShape> SHAPES = Shapes.rotateAll(Block.boxZ(16, 0, 10));
    /* Degrees per point of damage to whatever stands on a hot fin */
    private static final int DEGREES_PER_DAMAGE = 200;

    public CoolingFinBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
    }

    @Override
    protected MapCodec<CoolingFinBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /* Fixed to the block it was placed against */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockState turned(BlockState state) {
        return state;
    }

    /* The screwdriver steps it through full, half and quarter speed */
    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof CoolingFinBlockEntity be)) {
            return null;
        }
        return Component.translatable("message.torsion.cooling_fin." + be.nextSetting().name().toLowerCase());
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof LivingEntity
                && level.getBlockEntity(pos) instanceof CoolingFinBlockEntity be
                && be.temperature() >= DEGREES_PER_DAMAGE) {
            entity.hurtServer(server, level.damageSources().hotFloor(), be.temperature() / DEGREES_PER_DAMAGE);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CoolingFinBlockEntity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state,
            BlockEntityType<T> type) {
        return level.isClientSide() || type != TorsionBlockEntities.COOLING_FIN.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<CoolingFinBlockEntity>) CoolingFinBlockEntity::serverTick;
    }
}
