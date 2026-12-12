/*
 * Handheld piston: pushes the block it is used on one block away from
 * its holder for a kJ, or, crouching, the line of up to 13 blocks it
 * heads, at 2 kJ for each block behind the first, 8 for one a piston
 * could not move such as obsidian, and 2 for the space it moves into
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.TensionCoilItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

public final class HandheldPistonItem extends ChargeableItem {
    public static final int LINE = 13;

    public HandheldPistonItem(Properties p) {
        super(p);
    }

    /** How many blocks move, counting the one used on, and the kJ that takes. */
    record Push(int blocks, int cost) {
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        Direction dir = ctx.getClickedFace().getOpposite();
        Push push = push(level, pos, dir, player != null && player.isSecondaryUseActive());
        if (player == null || !player.mayBuild() || push == null) {
            return InteractionResult.PASS;
        }
        ItemStack stack = ctx.getItemInHand();
        if (level instanceof ServerLevel server && ready(stack, player)
                && TensionCoilItem.charge(stack) >= push.cost()) {
            move(server, pos, dir, push.blocks());
            drain(stack, push.cost());
        }
        return InteractionResult.SUCCESS;
    }

    /* The push from pos along dir, up to the first block that can be built over; null if it cannot be made */
    static @Nullable Push push(Level level, BlockPos pos, Direction dir, boolean line) {
        if (!movable(level, pos)) {
            return null;
        }
        int cost = 0;
        for (int i = 1; i <= (line ? LINE : 1); i++) {
            BlockPos p = pos.relative(dir, i);
            if (!level.isLoaded(p) || level.isOutsideBuildHeight(p)) {
                return null;
            }
            BlockState s = level.getBlockState(p);
            if (s.canBeReplaced()) {
                return new Push(i, line ? cost + 2 : 1);
            }
            if (!movable(level, p)) {
                return null;
            }
            cost += PistonBaseBlock.isPushable(s, level, p, dir, true, dir) ? 2 : 8;
        }
        return null;
    }

    /*
     * Blocks a piston would break, such as doors and torches, would lose a half or their hold, and an
     * extended piston its head
     */
    private static boolean movable(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return !s.isAir() && s.getDestroySpeed(level, p) >= 0 && level.getBlockEntity(p) == null
                && s.getPistonPushReaction() != PushReaction.DESTROY && !s.is(Blocks.PISTON_HEAD)
                && !(s.hasProperty(PistonBaseBlock.EXTENDED) && s.getValue(PistonBaseBlock.EXTENDED));
    }

    private static void move(ServerLevel level, BlockPos pos, Direction dir, int blocks) {
        for (int i = blocks - 1; i >= 0; i--) {
            level.setBlock(pos.relative(dir, i + 1), level.getBlockState(pos.relative(dir, i)), Block.UPDATE_ALL);
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 0.5F, 1);
    }
}
