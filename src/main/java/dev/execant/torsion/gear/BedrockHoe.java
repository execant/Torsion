/*
 * Bedrock hoe: tills five by five at a stroke; crouching, it sows grass
 * over the same square, a seed a block
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.gear;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class BedrockHoe extends HoeItem {
    private static final int REACH = 2;
    /* Fresh furrows come up half wet */
    private static final int MOISTURE = 2;

    public BedrockHoe(Properties p) {
        super(BedrockGear.TOOLS, 0, 0, p);
    }

    /* Nothing worth having for a hoe that never wears: the enchanting table offers it nothing */
    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return super.useOn(context);
        }
        if (player.isShiftKeyDown()) {
            return sow(context.getLevel(), context.getClickedPos(), player);
        }
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(),
                context.getClickedPos(), context.isInside());
        boolean any = false;
        for (int i = -REACH; i <= REACH; i++) {
            for (int k = -REACH; k <= REACH; k++) {
                BlockPos p = context.getClickedPos().offset(i, 0, k);
                UseOnContext at = new UseOnContext(player, context.getHand(), hit.withPosition(p));
                if (super.useOn(at).consumesAction()) {
                    any = true;
                    wet(context.getLevel(), p);
                }
            }
        }
        return any ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    private static void wet(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (!level.isClientSide() && s.is(Blocks.FARMLAND)) {
            level.setBlock(p, s.setValue(FarmlandBlock.MOISTURE, MOISTURE), 3);
        }
    }

    private static InteractionResult sow(Level level, BlockPos centre, Player player) {
        boolean any = false;
        for (int i = -REACH; i <= REACH; i++) {
            for (int k = -REACH; k <= REACH; k++) {
                BlockPos p = centre.offset(i, 0, k);
                BlockState s = level.getBlockState(p);
                BlockState above = level.getBlockState(p.above());
                boolean soil = s.is(Blocks.DIRT) || s.is(Blocks.FARMLAND) || s.isFertile(level, p);
                if (!soil || above.canOcclude() || s.is(Blocks.GRASS_BLOCK) || !seed(player)) {
                    continue;
                }
                any = true;
                if (!level.isClientSide()) {
                    level.setBlock(p, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
                    level.playSound(null, p, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 0.4F, 1);
                }
            }
        }
        return any ? InteractionResult.SUCCESS : InteractionResult.PASS;
    }

    /* Takes one seed from the player, or none in creative; false when there are none to take */
    private static boolean seed(Player player) {
        if (player.isCreative()) {
            return true;
        }
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(Items.WHEAT_SEEDS));
        if (slot < 0) {
            return false;
        }
        if (!player.level().isClientSide()) {
            player.getInventory().getItem(slot).shrink(1);
        }
        return true;
    }
}
