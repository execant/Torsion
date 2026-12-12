/*
 * Gearbox item, named with its ratio
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

public final class GearboxItem extends BlockItem {
    public GearboxItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public Component getName(ItemStack stack) {
        int ratio = stack.getOrDefault(TorsionComponents.RATIO, GearboxBlockEntity.RATIOS[0]);
        return Component.translatable("block.torsion.gearbox.ratio", super.getName(stack), ratio);
    }
}
