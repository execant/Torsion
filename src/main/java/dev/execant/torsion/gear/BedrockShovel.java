/*
 * Bedrock shovel: digs earth fast and now and then turns up something
 * buried in it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BedrockShovel extends ShovelItem implements BreakOverride {
    private static final float SPEED = 24;

    private record Find(Item item, float percent) {
    }

    private static final Map<Block, List<Find>> FINDS = Map.of(
            Blocks.GRASS_BLOCK, List.of(new Find(Items.WHEAT_SEEDS, 10), new Find(Items.CLAY_BALL, 5),
                    new Find(Items.MYCELIUM, 0.5F), new Find(Items.PUMPKIN_SEEDS, 5), new Find(Items.MELON_SEEDS, 5)),
            Blocks.DIRT, List.of(new Find(Items.WHEAT_SEEDS, 10), new Find(Items.GLOWSTONE_DUST, 2),
                    new Find(Items.NETHER_WART, 0.5F), new Find(Items.EMERALD, 0.05F), new Find(Items.DIAMOND, 0.05F)),
            Blocks.SAND, List.of(new Find(Items.GUNPOWDER, 2)),
            Blocks.CLAY, List.of(new Find(Items.BONE, 5), new Find(Items.SOUL_SAND, 2), new Find(Items.GOLD_NUGGET, 4)),
            Blocks.SOUL_SAND, List.of(new Find(Items.BLAZE_POWDER, 4), new Find(Items.NETHER_WART, 5),
                    new Find(Items.QUARTZ, 2)));

    public BedrockShovel(Properties p) {
        super(BedrockGear.TOOLS, 4, -3, p);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? SPEED : 1;
    }

    /* The finds come on top of the block's own drop; fortune raises each chance by its square root */
    @Override
    public boolean breakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool) {
        List<Find> finds = FINDS.get(state.getBlock());
        if (finds == null) {
            return false;
        }
        int fortune = tool.getEnchantmentLevel(level.registryAccess().getOrThrow(Enchantments.FORTUNE));
        float mult = (float) Math.sqrt(1 + fortune);
        for (Find f : finds) {
            if (level.getRandom().nextFloat() * 100 < f.percent() * mult) {
                Block.popResource(level, pos, new ItemStack(f.item()));
            }
        }
        return false;
    }
}
