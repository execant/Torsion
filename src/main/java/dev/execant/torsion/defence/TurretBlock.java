/*
 * Turret block: stands on the block below it or, placed against the
 * underside of one, hangs from it, taking its drive through that block
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class TurretBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<TurretBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            Codec.STRING.xmap(Turret::valueOf, Turret::name).fieldOf("turret").forGetter(b -> b.turret)
    ).apply(i, TurretBlock::new));

    /** Hung under a ceiling and driven from above, rather than standing and driven from below. */
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;

    /* A plate and the post the head turns on; the head itself is clear of both */
    private static final VoxelShape STANDING = Shapes.or(Block.box(0, 0, 0, 16, 3, 16), Block.box(6, 3, 6, 10, 9, 10));
    private static final VoxelShape HUNG = Shapes.or(Block.box(0, 13, 0, 16, 16, 16), Block.box(6, 7, 6, 10, 13, 10));

    private final Turret turret;

    public TurretBlock(Properties props, Turret turret) {
        super(props, entity(turret));
        this.turret = turret;
        registerDefaultState(stateDefinition.any().setValue(HANGING, false));
    }

    private static Supplier<? extends BlockEntityType<? extends TurretBlockEntity>> entity(Turret turret) {
        return switch (turret) {
            case LASER -> TorsionBlockEntities.LASER_GUN;
            case GATLING -> TorsionBlockEntities.GATLING_GUN;
            case FREEZE -> TorsionBlockEntities.FREEZE_GUN;
            case ANTI_AIRCRAFT -> TorsionBlockEntities.ANTI_AIRCRAFT_GUN;
            case RAILGUN -> TorsionBlockEntities.RAILGUN;
            case FLAME -> TorsionBlockEntities.FLAME_TURRET;
        };
    }

    public Turret turret() {
        return turret;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HANGING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(HANGING, ctx.getClickedFace() == Direction.DOWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(HANGING) ? HUNG : STANDING;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null && level.getBlockEntity(pos) instanceof TurretBlockEntity be) {
            be.setPlacer(new NameAndId(placer.getUUID(), placer.getName().getString()));
        }
    }

    @Override
    public BlockState turned(BlockState state) {
        return state;
    }

    /* Whether it shoots at players its placer has not let off */
    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof TurretBlockEntity be)) {
            return null;
        }
        return Component.translatable(be.switchPlayers() ? "message.torsion.turret.players"
                : "message.torsion.turret.no_players");
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return turret == Turret.FREEZE;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof FreezeGunBlockEntity be ? be.signal() : 0;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MenuProvider menu)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            player.openMenu(menu);
        }
        return InteractionResult.SUCCESS;
    }
}
