/*
 * Bedrock shears: take any block whole, as silk touch would, save one
 * that holds a block entity
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

public final class BedrockShears extends ShearsItem implements BreakOverride {
    public BedrockShears(Properties p) {
        super(p);
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    @Override
    public boolean breakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool) {
        if (player.isCreative() || level.getBlockEntity(pos) != null) {
            return false;
        }
        /* A stack that never had enchantments cannot take one through enchant() */
        ItemStack silk = tool.copy();
        ItemEnchantments.Mutable m = new ItemEnchantments.Mutable(
                silk.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        m.set(level.registryAccess().getOrThrow(Enchantments.SILK_TOUCH), 1);
        silk.set(DataComponents.ENCHANTMENTS, m.toImmutable());
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, player, silk);
        if (drops.isEmpty()) {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);
        drops.forEach(d -> Block.popResource(level, pos, d));
        return true;
    }
}
