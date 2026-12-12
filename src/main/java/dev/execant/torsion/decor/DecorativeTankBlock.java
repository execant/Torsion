/*
 * Decorative tank: a glass block showing the fluid it was filled with,
 * its frame giving way to the tanks beside it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.Map;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.world.AuxiliaryLightManager;

public final class DecorativeTankBlock extends BaseEntityBlock {
    public static final MapCodec<DecorativeTankBlock> CODEC = simpleCodec(DecorativeTankBlock::new);

    /** Clear glass in place of the streaked. */
    public static final BooleanProperty CLEAR = BooleanProperty.create("clear");
    /** Its fluid drawn without the fluid's own tint. */
    public static final BooleanProperty UNTINTED = BooleanProperty.create("untinted");
    /** Giving full light whatever it holds. */
    public static final BooleanProperty GLOWING = BooleanProperty.create("glowing");
    /** Framed in obsidian and as resistant to explosions as blast glass. */
    public static final BooleanProperty RESISTANT = BooleanProperty.create("resistant");
    /** Whether a tank on that side joins this one, leaving no frame between. */
    public static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;

    static final float RESISTANCE = 600_000;

    public DecorativeTankBlock(Properties props) {
        super(props);
        BlockState s = stateDefinition.any().setValue(CLEAR, false).setValue(UNTINTED, false)
                .setValue(GLOWING, false).setValue(RESISTANT, false);
        for (BooleanProperty p : JOINED.values()) {
            s = s.setValue(p, false);
        }
        registerDefaultState(s);
    }

    @Override
    protected MapCodec<DecorativeTankBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CLEAR, UNTINTED, GLOWING, RESISTANT);
        JOINED.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState();
        for (Direction d : Direction.values()) {
            s = s.setValue(JOINED.get(d), ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)).is(this));
        }
        return s;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        return state.setValue(JOINED.get(side), neighbour.is(this));
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState neighbour, Direction side) {
        return neighbour.is(this) || super.skipRendering(state, neighbour, side);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state) {
        return true;
    }

    @Override
    public boolean hasDynamicLightEmission(BlockState state) {
        return true;
    }

    /* Its fluid's glow, kept by the tank in the chunk's light manager */
    @Override
    public int getLightEmission(BlockState state, BlockGetter level, BlockPos pos) {
        if (state.getValue(GLOWING)) {
            return 15;
        }
        AuxiliaryLightManager lights = level.getAuxLightManager(pos);
        return lights != null ? lights.getLightAt(pos) : 0;
    }

    @Override
    public float getExplosionResistance(BlockState state, BlockGetter level, BlockPos pos, Explosion explosion) {
        return state.getValue(RESISTANT) ? RESISTANCE : super.getExplosionResistance(state, level, pos, explosion);
    }

    /* A resistant tank is twice as hard */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        float progress = super.getDestroyProgress(state, player, level, pos);
        return state.getValue(RESISTANT) ? progress / 2 : progress;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DecorativeTankBlockEntity(pos, state);
    }
}
