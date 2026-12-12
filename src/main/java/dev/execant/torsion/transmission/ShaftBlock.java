/*
 * Straight shaft
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.Map;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ShaftBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<ShaftBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            ShaftMaterial.CODEC.fieldOf("material").forGetter(ShaftBlock::material)
    ).apply(i, ShaftBlock::new));

    /** Output face; the input is opposite. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final Map<Direction.Axis, VoxelShape> SHAPES = Shapes.rotateAllAxis(Block.boxZ(6, 0, 16));

    private final ShaftMaterial material;

    public ShaftBlock(Properties props, ShaftMaterial material) {
        super(props, TorsionBlockEntities.SHAFT);
        this.material = material;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public ShaftMaterial material() {
        return material;
    }

    /** Item that mends a failed shaft of this material. */
    public Item repairItem() {
        return TorsionItems.part(GearPart.ROD, material);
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
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, outputToward(ctx, true));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(state.getValue(FACING).getAxis());
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ShaftBlockEntity shaft) || !shaft.failed()
                || !stack.is(repairItem())) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (!level.isClientSide()) {
            shaft.repair();
            stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public BlockState turned(BlockState state) {
        Direction[] all = Direction.values();
        return state.setValue(FACING, all[(state.getValue(FACING).ordinal() + 1) % all.length]);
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
