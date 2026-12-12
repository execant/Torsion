/*
 * Gearbox housing
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.TriState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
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
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class GearboxBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<GearboxBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            ShaftMaterial.CODEC.fieldOf("material").forGetter(GearboxBlock::material)
    ).apply(i, GearboxBlock::new));

    /** Output face; the input is opposite. */
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

    private final ShaftMaterial material;

    public GearboxBlock(Properties props, ShaftMaterial material) {
        super(props, TorsionBlockEntities.GEARBOX);
        this.material = material;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public ShaftMaterial material() {
        return material;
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
        return defaultBlockState().setValue(FACING, outputToward(ctx, false));
    }

    @Override
    public BlockState turned(BlockState state) {
        return state.setValue(FACING, state.getValue(FACING).getClockWise());
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof GearboxBlockEntity gearbox)) {
            return null;
        }
        gearbox.toggleMode();
        return Component.translatable(gearbox.torqueMode()
                ? "message.torsion.gearbox.torque_mode" : "message.torsion.gearbox.speed_mode");
    }

    /* Sneaking with an item normally skips the block; an empty bucket drains the gearbox */
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getEntity().isSecondaryUseActive() && event.getItemStack().is(Items.BUCKET)
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof GearboxBlock) {
            event.setUseBlock(TriState.TRUE);
        }
    }

    private static @Nullable ShaftMaterial bearingOf(ItemStack stack) {
        for (ShaftMaterial m : ShaftMaterial.values()) {
            if (GearPart.BEARING.registered(m) && stack.is(TorsionItems.part(GearPart.BEARING, m))) {
                return m;
            }
        }
        return null;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof GearboxBlockEntity box)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        ShaftMaterial bearing = bearingOf(stack);
        if (stack.is(Items.BUCKET) && player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                box.clearLubricant();
            }
        } else if (stack.is(TorsionItems.part(GearPart.GEAR, material))) {
            if (!level.isClientSide() && box.repair(1 + 20 * level.getRandom().nextInt(18 - box.ratio()))) {
                stack.consume(1, player);
            }
        } else if (stack.is(TorsionFluids.LUBRICANT.bucket())) {
            if (!level.isClientSide() && GearWear.needsLubricant(material) && box.addLubricant(1000)) {
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
            }
        } else if (bearing != null) {
            if (!level.isClientSide() && GearWear.acceptsBearing(material, bearing) && box.bearing() != bearing) {
                ShaftMaterial old = box.fitBearing(bearing);
                if (old != null) {
                    popResource(level, pos, new ItemStack(TorsionItems.part(GearPart.BEARING, old)));
                }
                stack.consume(1, player);
            }
        } else {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof GearboxBlockEntity box ? box.signal() : 0;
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
