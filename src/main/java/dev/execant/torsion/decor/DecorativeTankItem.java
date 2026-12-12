/*
 * Decorative tank item: filled at a filling station, it places a tank
 * showing that fluid
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.List;
import java.util.function.Consumer;

import dev.execant.torsion.item.FuelHolder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

public final class DecorativeTankItem extends BlockItem implements FuelHolder {
    /** What it takes to fill one, in mB. */
    public static final int FILL = 25;

    /** The settings shown on the item, in the order the tooltip gives them. */
    public static final List<BooleanProperty> SETTINGS = List.of(DecorativeTankBlock.CLEAR,
            DecorativeTankBlock.UNTINTED, DecorativeTankBlock.GLOWING, DecorativeTankBlock.RESISTANT);

    public DecorativeTankItem(Block block, Properties props) {
        super(block, props);
    }

    @Override
    public int capacity() {
        return FILL;
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return fluid != Fluids.EMPTY;
    }

    /** A line for each setting turned on in {@code stack}. */
    public static void settings(ItemStack stack, Consumer<Component> out) {
        BlockItemStateProperties s = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        for (BooleanProperty p : SETTINGS) {
            if (Boolean.TRUE.equals(s.get(p))) {
                out.accept(Component.translatable("tooltip.torsion.decorative_tank." + p.getName())
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
