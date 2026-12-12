/*
 * Target designator: marks the block looked at, up to 512 blocks off, as
 * the target of every TNT cannon aimed at a point within 16 blocks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import dev.execant.torsion.defence.LaunchCannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class TargetDesignatorItem extends Item {
    public static final double REACH = 512;
    /* How far the cannons it sets may stand from the holder on each axis */
    public static final int RANGE = 16;

    public TargetDesignatorItem(Properties p) {
        super(p.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(p.pick(REACH, 1, true) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return InteractionResult.PASS;
        }
        BlockPos at = hit.getBlockPos();
        int n = designate(level, p.blockPosition(), at);
        p.sendOverlayMessage(Component.translatable("message.torsion.target_designator", at.getX(), at.getY(),
                at.getZ(), n));
        return InteractionResult.SUCCESS;
    }

    /** Sets {@code target} on the aimed cannons within range of {@code from}, and counts them. */
    public static int designate(Level level, BlockPos from, BlockPos target) {
        int n = 0;
        for (int cx = SectionPos.blockToSectionCoord(from.getX() - RANGE);
                cx <= SectionPos.blockToSectionCoord(from.getX() + RANGE); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(from.getZ() - RANGE);
                    cz <= SectionPos.blockToSectionCoord(from.getZ() + RANGE); cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (be instanceof LaunchCannonBlockEntity c && near(from, c.getBlockPos()) && c.designate(target)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    private static boolean near(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= RANGE && Math.abs(a.getY() - b.getY()) <= RANGE
                && Math.abs(a.getZ() - b.getZ()) <= RANGE;
    }
}
