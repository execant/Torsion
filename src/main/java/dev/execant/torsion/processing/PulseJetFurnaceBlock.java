/*
 * Pulse jet furnace block: driven from below, fed jet fuel and water at the
 * sides, too hot to stand on
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class PulseJetFurnaceBlock extends DriveBlock {
    public static final MapCodec<PulseJetFurnaceBlock> CODEC = simpleCodec(PulseJetFurnaceBlock::new);
    /* Degrees per point of damage to whatever stands on it */
    private static final int DEGREES_PER_DAMAGE = 100;

    public PulseJetFurnaceBlock(Properties props) {
        super(props, TorsionBlockEntities.PULSE_JET_FURNACE);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof PulseJetFurnaceBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level instanceof ServerLevel server && entity instanceof LivingEntity
                && level.getBlockEntity(pos) instanceof PulseJetFurnaceBlockEntity be
                && be.temperature() >= DEGREES_PER_DAMAGE) {
            entity.hurtServer(server, level.damageSources().hotFloor(), be.temperature() / DEGREES_PER_DAMAGE);
        }
        super.stepOn(level, pos, state, entity);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof PulseJetFurnaceBlockEntity be ? be.signal() : 0;
    }
}
