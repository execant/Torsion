/*
 * Pulleys and sprockets: carry power across a gap on a belt or chain
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

public final class PulleyBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<PulleyBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            PulleyKind.CODEC.fieldOf("kind").forGetter(PulleyBlock::kind)
    ).apply(i, PulleyBlock::new));

    /** Axle face: the input of a driving pulley, the output of a driven one. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    /** Turned by the belt rather than turning it. */
    public static final BooleanProperty DRIVEN = BooleanProperty.create("driven");
    /** Also gives power out of the face opposite the axle; take-off pulleys always do. */
    public static final BooleanProperty SPLIT = BooleanProperty.create("split");

    private final PulleyKind kind;

    public PulleyBlock(Properties props, PulleyKind kind) {
        super(props, TorsionBlockEntities.PULLEY);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(DRIVEN, false).setValue(SPLIT, false));
    }

    public PulleyKind kind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, DRIVEN, SPLIT);
    }

    /* The axle goes into the block it was placed against */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
    }

    /* Six axle faces, then the same six split; take-off pulleys have only the six */
    @Override
    public BlockState turned(BlockState state) {
        int i = state.getValue(FACING).get3DDataValue() + (state.getValue(SPLIT) ? 6 : 0) + 1;
        if (i == 12 || kind == PulleyKind.TAKEOFF && i == 6) {
            i = 0;
        }
        return state.setValue(FACING, Direction.from3DDataValue(i % 6)).setValue(SPLIT, i >= 6);
    }

    @Override
    public Component switchMode(Level level, BlockPos pos, BlockState state) {
        boolean driven = !state.getValue(DRIVEN);
        level.setBlockAndUpdate(pos, state.setValue(DRIVEN, driven));
        return Component.translatable(driven ? "message.torsion.pulley.driven" : "message.torsion.pulley.driving");
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(kind.strap()) || !(level.getBlockEntity(pos) instanceof PulleyBlockEntity be)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        @Nullable BlockPos first = stack.get(TorsionComponents.BELT_END);
        if (first == null || first.equals(pos)) {
            stack.set(TorsionComponents.BELT_END, pos.immutable());
            player.sendOverlayMessage(Component.translatable("message.torsion.pulley.first"));
            return InteractionResult.SUCCESS;
        }
        stack.remove(TorsionComponents.BELT_END);
        player.sendOverlayMessage(be.connect(first, stack, player));
        return InteractionResult.SUCCESS;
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
