/*
 * Mob harvester block: a box with a lens on top, owned by whoever placed
 * it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class MobHarvesterBlock extends DriveBlock {
    public static final MapCodec<MobHarvesterBlock> CODEC = simpleCodec(MobHarvesterBlock::new);

    public MobHarvesterBlock(Properties props) {
        super(props, TorsionBlockEntities.MOB_HARVESTER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity by, ItemStack stack) {
        super.setPlacedBy(level, pos, state, by, stack);
        if (by instanceof Player player && level.getBlockEntity(pos) instanceof MobHarvesterBlockEntity be) {
            be.owner(player.getGameProfile());
        }
    }
}
