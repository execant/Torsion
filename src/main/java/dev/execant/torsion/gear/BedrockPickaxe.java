/*
 * Bedrock pickaxe: mines anything, faster the harder the block, and
 * comes with silk touch and fortune V
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import dev.execant.torsion.item.SpawnerItem;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.transmission.CrossShaftBlock;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.ShaftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.util.FakePlayer;

public final class BedrockPickaxe extends Item implements BedrockGear.Enchanted, BreakOverride {
    private record Speed(Predicate<BlockState> blocks, float speed) {
    }

    /* First match wins */
    private static final List<Speed> SPEEDS = List.of(
            new Speed(s -> s.is(Tags.Blocks.OBSIDIANS), 48),
            new Speed(s -> s.is(TorsionBlocks.BLAST_GLASS.get()), 48),
            new Speed(s -> s.is(TorsionBlocks.BLAST_PANE.get()), 32),
            new Speed(s -> s.getBlock() instanceof ShaftBlock || s.getBlock() instanceof CrossShaftBlock
                    || s.getBlock() instanceof GearboxBlock, 32),
            new Speed(s -> s.is(Blocks.SPAWNER) || s.is(Blocks.LEVER) || s.is(BlockTags.STONE_BUTTONS)
                    || s.is(BlockTags.STONE_PRESSURE_PLATES) || s.is(Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE)
                    || s.is(Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE) || s.is(Blocks.IRON_DOOR), 18),
            new Speed(s -> s.getBlock() instanceof InfestedBlock, 6),
            new Speed(s -> s.is(Blocks.GLOWSTONE) || s.is(Blocks.PISTON) || s.is(Blocks.STICKY_PISTON)
                    || s.is(Blocks.BOOKSHELF), 8),
            new Speed(s -> s.is(Blocks.REDSTONE_LAMP), 10),
            new Speed(s -> s.is(Tags.Blocks.ORES), 24),
            new Speed(s -> s.is(BlockTags.MINEABLE_WITH_PICKAXE) || s.is(Tags.Blocks.GLASS_BLOCKS)
                    || s.is(BlockTags.ICE), 12),
            new Speed(s -> s.is(BlockTags.MINEABLE_WITH_SHOVEL), 6));
    private static final int SILVERFISH_XP = 5;
    /* Creatures let out of a spawner broken by hand: 12 and up to 24 more */
    private static final int SWARM = 12;
    private static final int SWARM_SPREAD = 25;

    public BedrockPickaxe(Properties p) {
        super(p);
    }

    @Override
    public Map<ResourceKey<Enchantment>, Integer> enchantments() {
        return Map.of(Enchantments.SILK_TOUCH, 1, Enchantments.FORTUNE, 5);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        for (Speed s : SPEEDS) {
            if (s.blocks().test(state)) {
                return s.speed();
            }
        }
        return 1;
    }

    @Override
    public boolean isCorrectToolForDrops(ItemStack stack, BlockState state) {
        return true;
    }

    /*
     * An infested block gives up the block it hid in, and the silverfish inside dies at once. A spawner
     * comes away whole, letting out a swarm of its creatures if a player breaks it by hand.
     */
    @Override
    public boolean breakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool) {
        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            EntityType<?> mob = SpawnerItem.mob(level, pos, spawner);
            if (mob != null && !(player instanceof FakePlayer)) {
                SpawnerItem.release(level, pos, mob, SWARM + level.getRandom().nextInt(SWARM_SPREAD));
            }
            Vec3 at = Vec3.atLowerCornerOf(pos).add(level.getRandom().nextDouble(), level.getRandom().nextDouble(),
                    level.getRandom().nextDouble());
            level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, SpawnerItem.of(mob)));
            return false;
        }
        if (!(state.getBlock() instanceof InfestedBlock infested) || player.isCreative()) {
            return false;
        }
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
        level.removeBlock(pos, false);
        Block.popResource(level, pos, new ItemStack(infested.getHostBlock()));
        level.playSound(null, pos, SoundEvents.SILVERFISH_DEATH, SoundSource.HOSTILE, 0.5F, 1);
        ExperienceOrb.award(level, Vec3.atCenterOf(pos), SILVERFISH_XP);
        return true;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        BedrockGear.keep(stack, level, owner);
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        return BedrockGear.keepDropped(stack, entity);
    }
}
