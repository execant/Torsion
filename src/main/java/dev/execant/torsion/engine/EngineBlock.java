/*
 * Engine housing
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class EngineBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<EngineBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            Codec.STRING.xmap(EngineType::valueOf, EngineType::name).fieldOf("engine").forGetter(EngineBlock::type)
    ).apply(i, EngineBlock::new));

    /** Output face. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final EngineType type;

    public EngineBlock(Properties props, EngineType type) {
        super(props, entity(type));
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public EngineType type() {
        return type;
    }

    private static Supplier<? extends BlockEntityType<? extends EngineBlockEntity>> entity(EngineType type) {
        return switch (type) {
            case DC -> TorsionBlockEntities.DC_ENGINE;
            case WIND -> TorsionBlockEntities.WIND_ENGINE;
            case STEAM -> TorsionBlockEntities.STEAM_ENGINE;
            case GASOLINE -> TorsionBlockEntities.GAS_ENGINE;
            case PERFORMANCE -> TorsionBlockEntities.PERFORMANCE_ENGINE;
            case AC -> TorsionBlockEntities.AC_ENGINE;
            case HYDROKINETIC -> TorsionBlockEntities.HYDRO_ENGINE;
            case MICROTURBINE -> TorsionBlockEntities.MICROTURBINE;
            case GAS_TURBINE -> TorsionBlockEntities.GAS_TURBINE;
            default -> throw new IllegalArgumentException("no block entity for " + type);
        };
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EngineBlockEntity be)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        return be.use(stack, player, hand) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EngineBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (type.hasMenu()) {
            if (!level.isClientSide()) {
                player.openMenu(be, buf -> buf.writeEnum(type));
            }
            return InteractionResult.SUCCESS;
        }
        if (be.status() == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.sendOverlayMessage(be.status());
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof EngineBlockEntity be ? be.signal() : 0;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction out = outputToward(ctx, false);
        if (type == EngineType.WIND && !WindEngineBlockEntity.fits(ctx.getLevel(), ctx.getClickedPos(), out)
                || type == EngineType.HYDROKINETIC
                && !HydroEngineBlockEntity.sweepClear(ctx.getLevel(), ctx.getClickedPos(), out)) {
            return null;
        }
        return defaultBlockState().setValue(FACING, out);
    }

    @Override
    public BlockState turned(BlockState state) {
        return state.setValue(FACING, state.getValue(FACING).getClockWise());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
