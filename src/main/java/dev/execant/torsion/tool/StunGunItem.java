/*
 * Stun gun: a sonic blast that throws back the first creatures within 5
 * blocks of the holder's gaze; aimed crouching at loose ground, ore or
 * glass, it shakes the whole patch apart
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import dev.execant.torsion.item.TensionCoilItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;

public final class StunGunItem extends ChargedToolItem {
    public static final double REACH = 5;
    public static final double KNOCKBACK = 2;
    /* Shaking blocks apart wants a spring wound past this, and 2 kJ */
    public static final int SHAKE_CHARGE = 8192;
    /* Brittle blocks go within this radius; loose ones and ore wherever they touch, up to MAX_SHAKEN */
    public static final int BRITTLE_RADIUS = 4;
    public static final int MAX_SHAKEN = 512;

    public StunGunItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return player.isShiftKeyDown() ? InteractionResult.PASS : super.use(level, player, hand);
    }

    /* Knocks back the creatures nearest along the holder's gaze */
    @Override
    protected boolean fire(ServerLevel level, Player player, ItemStack stack) {
        blast(level, player);
        int lvl = stack.getEnchantmentLevel(level.registryAccess().getOrThrow(Enchantments.KNOCKBACK));
        double power = KNOCKBACK * (1 + lvl * 0.25);
        for (LivingEntity e : nearestInSight(level, player, REACH, LivingEntity.class, e -> !(e instanceof Player))) {
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, e.getX(), e.getY(0.5), e.getZ(), 32, 0.4, 0.4, 0.4,
                    0.3);
            e.knockback(power, player.getX() - e.getX(), player.getZ() - e.getZ(),
                    level.damageSources().playerAttack(player), 0);
        }
        drain(stack, 1);
        return true;
    }

    private static void blast(ServerLevel level, Player player) {
        Vec3 at = player.getEyePosition().add(player.getLookAngle());
        level.sendParticles(ParticleTypes.ENCHANT, at.x, at.y, at.z, 12, 0.3, 0.3, 0.3, 0.5);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.6F, 2);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Player player = ctx.getPlayer();
        ItemStack stack = ctx.getItemInHand();
        if (player == null || !player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        int charge = TensionCoilItem.charge(stack);
        if (charge <= 0 || charge < SHAKE_CHARGE && !player.isCreative()) {
            return InteractionResult.PASS;
        }
        if (ctx.getLevel() instanceof ServerLevel level) {
            BlockPos pos = ctx.getClickedPos();
            BlockState s = level.getBlockState(pos);
            Set<BlockPos> patch = brittle(s) ? connected(level, pos, s.getBlock(), BRITTLE_RADIUS)
                    : loose(s) ? connected(level, pos, s.getBlock(), -1) : Set.of();
            for (BlockPos p : patch) {
                BlockState b = level.getBlockState(p);
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5,
                        4, 0.4, 0.4, 0.4, 0.3);
                Block.dropResources(b, level, p, level.getBlockEntity(p), player, stack);
                level.removeBlock(p, false);
            }
            if (!patch.isEmpty()) {
                drain(stack, 2);
            }
            blast(level, player);
        }
        return InteractionResult.SUCCESS;
    }

    /* Loose and soft ground, ore, webs and the like, never fluids or a layer of snow */
    private static boolean loose(BlockState s) {
        if (s.isAir() || !s.getFluidState().isEmpty() || s.is(Blocks.SNOW)) {
            return false;
        }
        return s.is(Blocks.COBWEB) || s.is(Blocks.RED_MUSHROOM) || s.is(Blocks.BROWN_MUSHROOM) || s.is(Blocks.GRAVEL)
                || s.getBlock() instanceof InfestedBlock || s.is(Blocks.LILY_PAD) || s.is(BlockTags.FLOWER_POTS)
                || s.is(Tags.Blocks.ORES) || s.canBeReplaced();
    }

    private static boolean brittle(BlockState s) {
        return s.is(Tags.Blocks.GLASS_BLOCKS) || s.is(Tags.Blocks.GLASS_PANES) || s.is(BlockTags.ICE)
                || s.is(BlockTags.LEAVES) || s.is(BlockTags.SAND) || s.is(Blocks.SNOW_BLOCK);
    }

    /* {@code block} touching {@code from} through faces, within {@code radius} of it if not negative */
    private static Set<BlockPos> connected(Level level, BlockPos from, Block block, int radius) {
        Set<BlockPos> seen = new HashSet<>(List.of(from));
        Queue<BlockPos> open = new ArrayDeque<>(seen);
        while (!open.isEmpty()) {
            BlockPos p = open.remove();
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.size() >= MAX_SHAKEN) {
                    return seen;
                }
                if ((radius < 0 || n.distSqr(from) <= radius * radius) && level.getBlockState(n).is(block)
                        && seen.add(n)) {
                    open.add(n);
                }
            }
        }
        return seen;
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.FORTUNE) || enchantment.is(Enchantments.KNOCKBACK);
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return supportsEnchantment(stack, enchantment);
    }
}
