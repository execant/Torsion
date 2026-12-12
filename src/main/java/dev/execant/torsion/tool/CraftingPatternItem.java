/*
 * Crafting pattern: opens its grid in the hand, or is wiped with a sneak
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class CraftingPatternItem extends Item {
    public CraftingPatternItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            stack.remove(TorsionComponents.CRAFTING_PATTERN.get());
        } else if (!level.isClientSide()) {
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> new PatternMenu(id, inv, hand),
                    stack.getHoverName()), buf -> buf.writeEnum(hand));
        }
        return InteractionResult.SUCCESS;
    }
}
