/*
 * Auto crafter block: crafts from the patterns it holds, out of the
 * inventory above it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import com.mojang.serialization.MapCodec;
import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

public final class AutoCrafterBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<AutoCrafterBlock> CODEC = simpleCodec(AutoCrafterBlock::new);

    public AutoCrafterBlock(Properties props) {
        super(props, TorsionBlockEntities.AUTO_CRAFTER);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState turned(BlockState state) {
        return state;
    }

    /* It has no facing; the screwdriver only switches its mode */
    @Override
    public @Nullable Component turn(Level level, BlockPos pos, BlockState state) {
        return null;
    }

    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (!(level.getBlockEntity(pos) instanceof AutoCrafterBlockEntity be)) {
            return null;
        }
        be.toggleMode();
        return Component.translatable("message.torsion.auto_crafter.mode", Component.translatable(
                be.continuous() ? "gui.torsion.auto_crafter.continuous" : "gui.torsion.auto_crafter.request"));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof AutoCrafterBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }
}
