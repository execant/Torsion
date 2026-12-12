/*
 * Sickle: breaking a plant, a stalk of cane, a leaf or a ripe crop takes
 * the like of it all around, and a blow at a creature strikes its kind
 * nearby as well
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.farming.CanolaBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class SickleItem extends Item implements BreakOverride {
    /* Flowers, grasses, saplings, mushrooms and the like, cut back by kind */
    public static final TagKey<Block> PLANTS = TagKey.create(Registries.BLOCK, Torsion.id("sickle_plants"));
    /* Around the creature struck, across and up */
    private static final double SWEEP = 4;
    private static final double SWEEP_UP = 2;
    private static final int WEAR_PER_STRUCK = 10;

    private enum Kind {
        PLANT, CANE, LEAVES, CROP, OTHER
    }

    private final int leaves;
    private final int crops;
    private final int plants;
    private final float damage;

    public SickleItem(int leaves, int crops, int plants, float damage, Properties p) {
        super(p);
        this.leaves = leaves;
        this.crops = crops;
        this.plants = plants;
        this.damage = damage;
    }

    /** The sickle's blow, on top of the fist's. */
    public static ItemAttributeModifiers attributes(float damage) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID, damage, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public boolean breakBlock(ServerLevel level, BlockPos pos, BlockState state, Player player, ItemStack tool) {
        Kind kind = kind(level, pos, state);
        if (kind == null) {
            return false;
        }
        int n = reap(level, pos, state, kind, player, tool);
        tool.hurtAndBreak(wear(kind, n), player, EquipmentSlot.MAINHAND);
        return true;
    }

    private static @Nullable Kind kind(ServerLevel level, BlockPos pos, BlockState state) {
        if (state.is(PLANTS)) {
            return Kind.PLANT;
        }
        if (state.getBlock() instanceof SugarCaneBlock && level.getBlockState(pos.below()).is(state.getBlock())) {
            return Kind.CANE;
        }
        if (state.is(BlockTags.LEAVES)) {
            return Kind.LEAVES;
        }
        if (ripe(state)) {
            return Kind.CROP;
        }
        Block b = state.getBlock();
        if (b instanceof VegetationBlock || b instanceof SugarCaneBlock || b instanceof CactusBlock) {
            return Kind.OTHER;
        }
        return null;
    }

    private static boolean ripe(BlockState state) {
        if (state.getBlock() instanceof CropBlock crop) {
            return crop.isMaxAge(state);
        }
        return state.getBlock() instanceof CanolaBlock && state.getValue(CanolaBlock.AGE) == CanolaBlock.GROWN;
    }

    private static int wear(Kind kind, int n) {
        return switch (kind) {
            case CANE, CROP -> Math.max(1, n / 2);
            case LEAVES -> Math.max(1, n / 12);
            case PLANT, OTHER -> 1;
        };
    }

    private int reap(ServerLevel level, BlockPos origin, BlockState first, Kind kind, Player player, ItemStack tool) {
        int across = switch (kind) {
            case PLANT, OTHER -> plants;
            case CANE -> crops / 2;
            case LEAVES -> leaves;
            case CROP -> crops;
        };
        int up = kind == Kind.CROP ? crops / 3 : across;
        int n = 0;
        for (int i = -across; i <= across; i++) {
            for (int j = -up; j <= up; j++) {
                for (int k = -across; k <= across; k++) {
                    BlockPos p = origin.offset(i, j, k);
                    BlockState s = level.getBlockState(p);
                    if (alike(level, p, s, first, kind, player.isShiftKeyDown())) {
                        cut(level, p, s, kind, player, tool);
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /* Crouching, other growths take their whole kind whatever their stage */
    private static boolean alike(ServerLevel level, BlockPos p, BlockState s, BlockState first, Kind kind,
            boolean crouching) {
        if (!s.is(first.getBlock())) {
            return false;
        }
        return switch (kind) {
            case PLANT, LEAVES -> true;
            case CANE -> level.getBlockState(p.below()).is(first.getBlock());
            case CROP -> ripe(s);
            case OTHER -> crouching || s == first;
        };
    }

    /* A crop gives up its yield less one seed and starts again */
    private static void cut(ServerLevel level, BlockPos p, BlockState s, Kind kind, Player player, ItemStack tool) {
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(s));
        if (kind != Kind.CROP) {
            Block.dropResources(s, level, p, level.getBlockEntity(p), player, tool);
            level.removeBlock(p, false);
            return;
        }
        List<ItemStack> drops = Block.getDrops(s, level, p, null, player, tool);
        Item seed = s.getBlock().asItem();
        for (ItemStack d : drops) {
            if (d.is(seed)) {
                d.shrink(1);
                break;
            }
        }
        drops.forEach(d -> Block.popResource(level, p, d));
        level.setBlockAndUpdate(p, s.getBlock() instanceof CropBlock crop
                ? crop.getStateForAge(0) : s.getBlock().defaultBlockState());
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity target) {
        if (!(target instanceof LivingEntity) || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        AABB zone = new AABB(target.position(), target.position()).inflate(SWEEP, SWEEP_UP, SWEEP);
        List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, zone);
        for (LivingEntity e : near) {
            if (e != target && e != player && e.getType().getCategory() == target.getType().getCategory()) {
                e.hurtServer(level, player.damageSources().playerAttack(player), damage);
            }
        }
        stack.hurtAndBreak(WEAR_PER_STRUCK * near.size(), player, EquipmentSlot.MAINHAND);
        return false;
    }
}
