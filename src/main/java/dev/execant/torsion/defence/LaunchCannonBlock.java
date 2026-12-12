/*
 * Launch cannon block: the TNT cannon or the block cannon, lobbing what
 * it holds up out of its top, driven from any side
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.Adjustable;
import dev.execant.torsion.power.DriveBlock;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class LaunchCannonBlock extends DriveBlock implements Adjustable {
    public static final MapCodec<LaunchCannonBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            propertiesCodec(),
            Codec.BOOL.fieldOf("blocks").forGetter(b -> b.blocks)
    ).apply(i, LaunchCannonBlock::new));

    private final boolean blocks;

    public LaunchCannonBlock(Properties props, boolean blocks) {
        super(props, blocks ? TorsionBlockEntities.BLOCK_CANNON : TorsionBlockEntities.TNT_CANNON);
        this.blocks = blocks;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    /* It fires the same way whichever way it is turned */
    @Override
    public BlockState turned(BlockState state) {
        return state;
    }

    /* The TNT cannon switches between aiming by angle and at a point */
    @Override
    public @Nullable Component switchMode(Level level, BlockPos pos, BlockState state) {
        if (blocks || !(level.getBlockEntity(pos) instanceof LaunchCannonBlockEntity be)) {
            return null;
        }
        return Component.translatable(be.switchAim() ? "gui.torsion.launch_cannon.aim_point"
                : "gui.torsion.launch_cannon.aim_angles");
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof LaunchCannonBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction side) {
        return level.getBlockEntity(pos) instanceof LaunchCannonBlockEntity be ? be.signal() : 0;
    }
}
