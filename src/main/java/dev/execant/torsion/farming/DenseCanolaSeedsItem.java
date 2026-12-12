/*
 * Dense canola seeds: nine seeds in one, sown over three by three blocks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class DenseCanolaSeedsItem extends Item {
    public DenseCanolaSeedsItem(Properties props) {
        super(props);
    }

    /* Where a seed would go: the clicked block if it can be replaced, else the one on the clicked face */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        if (!level.getBlockState(pos).canBeReplaced()) {
            pos = pos.relative(ctx.getClickedFace());
        }
        if (!level.getBlockState(pos).canBeReplaced() || !CanolaBlock.soil(level, pos.below())) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Player player = ctx.getPlayer();
        BlockState plant = TorsionBlocks.CANOLA.get().defaultBlockState();
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            boolean room = level.getBlockState(p).canBeReplaced() && plant.canSurvive(level, p)
                    && (player == null || player.mayUseItemAt(p, ctx.getClickedFace(), ctx.getItemInHand()));
            if (room) {
                level.setBlock(p, plant, Block.UPDATE_ALL);
            } else {
                Block.popResource(level, p, new ItemStack(TorsionItems.CANOLA_SEEDS.get()));
            }
        }
        ctx.getItemInHand().consume(1, player);
        return InteractionResult.SUCCESS;
    }
}
