/*
 * Ultrasound: listens 5 blocks into what the holder faces for ore,
 * hidden silverfish, fluids and hollows, for 1 kJ a sounding
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

public final class UltrasoundItem extends ChargedToolItem {
    public static final double DEPTH = 5;
    private static final double STEP = 0.2;

    public UltrasoundItem(Properties p) {
        super(p);
    }

    /* Each finding is told once; a hollow counts only past ground that is not air or loose */
    @Override
    protected boolean fire(ServerLevel level, Player player, ItemStack stack) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        boolean ore = false;
        boolean silverfish = false;
        boolean fluid = false;
        boolean cave = false;
        boolean solid = false;
        for (int i = 0; i * STEP <= DEPTH; i++) {
            BlockPos p = BlockPos.containing(eye.add(look.scale(i * STEP)));
            BlockState s = level.getBlockState(p);
            FluidState f = s.getFluidState();
            if (!ore && s.is(Tags.Blocks.ORES)) {
                ore = true;
                player.sendSystemMessage(Component.translatable("message.torsion.ultrasound.ore"));
            }
            if (!silverfish && s.getBlock() instanceof InfestedBlock) {
                silverfish = true;
                player.sendSystemMessage(Component.translatable("message.torsion.ultrasound.silverfish"));
            }
            if (!fluid && !f.isEmpty()) {
                fluid = true;
                player.sendSystemMessage(Component.translatable("message.torsion.ultrasound.fluid",
                        f.getFluidType().getDescription()));
            }
            solid |= !s.isAir() && !s.canBeReplaced();
            if (!cave && solid && s.isAir()) {
                cave = true;
                player.sendSystemMessage(Component.translatable("message.torsion.ultrasound.cave"));
            }
        }
        drain(stack, 1);
        return true;
    }
}
