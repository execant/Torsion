/*
 * Tile selector: links to a terraformer, then chooses for it the 4x4
 * column of each block it is used on; used crouching on its terraformer,
 * it clears the choice
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.world.TerraformerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

public final class TileSelectorItem extends Item {
    public TileSelectorItem(Properties p) {
        super(p.stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        Player player = ctx.getPlayer();
        if (level.isClientSide() || player == null) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = ctx.getItemInHand();
        BlockPos pos = ctx.getClickedPos();
        TerraformerBlockEntity linked = linked(level, stack);
        if (level.getBlockEntity(pos) instanceof TerraformerBlockEntity t) {
            if (player.isSecondaryUseActive() && t == linked) {
                t.unchoose();
                player.sendOverlayMessage(Component.translatable("message.torsion.tile_selector.cleared"));
            } else if (!player.isSecondaryUseActive()) {
                stack.set(TorsionComponents.TERRAFORMER, GlobalPos.of(level.dimension(), pos));
                player.sendOverlayMessage(Component.translatable("message.torsion.tile_selector.linked",
                        pos.toShortString()));
            }
            return InteractionResult.SUCCESS;
        }
        if (linked == null) {
            player.sendOverlayMessage(Component.translatable("message.torsion.tile_selector.unlinked"));
        } else if (linked.choose(pos)) {
            player.sendOverlayMessage(Component.translatable("message.torsion.tile_selector.chosen",
                    pos.getX() & ~3, pos.getZ() & ~3, linked.chosen()));
        } else {
            player.sendOverlayMessage(Component.translatable("message.torsion.tile_selector.busy"));
        }
        return InteractionResult.SUCCESS;
    }

    private static @Nullable TerraformerBlockEntity linked(Level level, ItemStack stack) {
        GlobalPos at = stack.get(TorsionComponents.TERRAFORMER);
        if (at == null || at.dimension() != level.dimension() || !level.isLoaded(at.pos())) {
            return null;
        }
        return level.getBlockEntity(at.pos()) instanceof TerraformerBlockEntity t ? t : null;
    }
}
