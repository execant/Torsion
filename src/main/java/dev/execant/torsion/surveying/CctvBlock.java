/*
 * CCTV camera block: a camera head on a small mount, set looking the way
 * its placer faced; the screwdriver turns it, or tilts it when sneaking
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.machine.SpringBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CctvBlock extends SpringBlock implements Adjustable {
    public static final MapCodec<CctvBlock> CODEC = simpleCodec(CctvBlock::new);
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 13, 13);

    public CctvBlock(Properties props) {
        super(props, TorsionBlockEntities.CCTV);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
            ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer != null && level.getBlockEntity(pos) instanceof CctvBlockEntity be) {
            be.aim(placer.getYRot());
        }
    }

    @Override
    public BlockState turned(BlockState state) {
        return state;
    }

    @Override
    public @Nullable Component turn(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof CctvBlockEntity be)) {
            return null;
        }
        be.turn();
        return aim(be);
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof CctvBlockEntity be)) {
            return null;
        }
        be.tilt();
        return aim(be);
    }

    private static Component aim(CctvBlockEntity be) {
        return Component.translatable("message.torsion.cctv.aim", Math.round(be.yaw()), Math.round(-be.pitch()));
    }
}
