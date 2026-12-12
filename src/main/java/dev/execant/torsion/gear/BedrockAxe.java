/*
 * Bedrock axe: fells a whole tree from any of its logs, leaves and all,
 * and a whole giant mushroom from any of its blocks
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

public final class BedrockAxe extends AxeItem implements BreakOverride {
    private static final float SPEED = 20;
    /* As far from its logs as a leaf can grow and live */
    private static final int LEAF_REACH = 6;
    private static final int MUSHROOM_REACH = 3;
    /* Beyond this it is a forest, not a tree */
    private static final int MAX_LOGS = 1024;

    public BedrockAxe(Properties p) {
        super(BedrockGear.TOOLS, 6, -3, p);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return state.is(BlockTags.MINEABLE_WITH_AXE) ? SPEED : 1;
    }

    /* Silk touch never holds on it */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        ItemEnchantments has = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (has.keySet().stream().anyMatch(e -> e.is(Enchantments.SILK_TOUCH))) {
            EnchantmentHelper.updateEnchantments(stack, m -> m.removeIf(e -> e.is(Enchantments.SILK_TOUCH)));
        }
    }

    /* Crouching, the axe cuts one block like any other */
    @Override
    public boolean breakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool) {
        if (player.isShiftKeyDown()) {
            return false;
        }
        List<BlockPos> cut;
        if (mushroom(state)) {
            cut = new ArrayList<>();
            BlockPos.betweenClosed(pos.offset(-MUSHROOM_REACH, -MUSHROOM_REACH, -MUSHROOM_REACH),
                    pos.offset(MUSHROOM_REACH, MUSHROOM_REACH, MUSHROOM_REACH)).forEach(p -> {
                        if (mushroom(level.getBlockState(p))) {
                            cut.add(p.immutable());
                        }
                    });
        } else if (state.is(BlockTags.LOGS)) {
            cut = tree(level, pos, state.getBlock());
            if (cut.isEmpty()) {
                return false;
            }
        } else {
            return false;
        }
        for (BlockPos p : cut) {
            BlockState s = level.getBlockState(p);
            Block.dropResources(s, level, pos, level.getBlockEntity(p), player, tool);
            level.removeBlock(p, false);
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        return true;
    }

    private static boolean mushroom(BlockState s) {
        return s.is(Blocks.RED_MUSHROOM_BLOCK) || s.is(Blocks.BROWN_MUSHROOM_BLOCK);
    }

    /* The logs joined to this one, then the wild leaves those logs hold; no leaves, no tree */
    private static List<BlockPos> tree(ServerLevel level, BlockPos start, Block log) {
        Set<BlockPos> logs = new HashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        logs.add(start);
        open.add(start);
        while (!open.isEmpty() && logs.size() < MAX_LOGS) {
            BlockPos p = open.poll();
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (!logs.contains(q) && level.getBlockState(q).is(log)) {
                    BlockPos k = q.immutable();
                    logs.add(k);
                    open.add(k);
                }
            }
        }
        List<BlockPos> leaves = new ArrayList<>();
        open.clear();
        open.addAll(logs);
        Map<BlockPos, Integer> depth = new HashMap<>();
        logs.forEach(p -> depth.put(p, 0));
        while (!open.isEmpty()) {
            BlockPos p = open.poll();
            int d = depth.get(p) + 1;
            if (d > LEAF_REACH) {
                continue;
            }
            for (Direction dir : Direction.values()) {
                BlockPos q = p.relative(dir);
                if (depth.containsKey(q) || !wild(level.getBlockState(q))) {
                    continue;
                }
                depth.put(q, d);
                leaves.add(q);
                open.add(q);
            }
        }
        if (leaves.isEmpty()) {
            return List.of();
        }
        List<BlockPos> all = new ArrayList<>(logs);
        all.addAll(leaves);
        return all;
    }

    private static boolean wild(BlockState s) {
        return s.is(BlockTags.LEAVES)
                && !(s.hasProperty(LeavesBlock.PERSISTENT) && s.getValue(LeavesBlock.PERSISTENT));
    }
}
