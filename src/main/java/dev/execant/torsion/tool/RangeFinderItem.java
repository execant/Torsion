/*
 * Range finder: tells how far off the block looked at lies, up to 512
 * blocks, for 1 kJ a reading
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class RangeFinderItem extends ChargedToolItem {
    public static final double REACH = 512;

    public RangeFinderItem(Properties p) {
        super(p);
    }

    /* Measured from the feet to the block's corner, fluids counting as blocks */
    @Override
    protected boolean fire(ServerLevel level, Player player, ItemStack stack) {
        HitResult hit = player.pick(REACH, 1, true);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockHitResult b = (BlockHitResult) hit;
        BlockState s = level.getBlockState(b.getBlockPos());
        double d = Vec3.atLowerCornerOf(b.getBlockPos()).distanceTo(player.position());
        player.sendSystemMessage(Component.translatable("message.torsion.range_finder", s.getBlock().getName(),
                String.format("%.3f", d)));
        drain(stack, 1);
        return true;
    }
}
