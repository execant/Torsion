/*
 * A decorative tank crafted with glass panes, a dye, glowstone dust or
 * obsidian comes out with that setting turned over, keeping its fluid
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;

import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public final class DecorativeTankSettingsRecipe extends CustomRecipe {
    public static final DecorativeTankSettingsRecipe INSTANCE = new DecorativeTankSettingsRecipe();
    public static final MapCodec<DecorativeTankSettingsRecipe> MAP_CODEC = MapCodec.unit(INSTANCE);
    public static final StreamCodec<RegistryFriendlyByteBuf, DecorativeTankSettingsRecipe> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);
    public static final RecipeSerializer<DecorativeTankSettingsRecipe> SERIALIZER = new RecipeSerializer<>(MAP_CODEC,
            STREAM_CODEC);

    /** What turns each setting over. */
    private static final Map<BooleanProperty, Predicate<ItemStack>> TOGGLES = Map.of(
            DecorativeTankBlock.CLEAR, s -> s.is(Items.GLASS_PANE),
            DecorativeTankBlock.UNTINTED, s -> s.has(DataComponents.DYE),
            DecorativeTankBlock.GLOWING, s -> s.is(Items.GLOWSTONE_DUST),
            DecorativeTankBlock.RESISTANT, s -> s.is(Items.OBSIDIAN));

    private DecorativeTankSettingsRecipe() {
    }

    /* One tank and at least one other item, each of which turns a setting over */
    @Override
    public boolean matches(CraftingInput input, Level level) {
        int tanks = 0;
        for (int i = 0; i < input.size(); i++) {
            ItemStack s = input.getItem(i);
            if (s.is(TorsionItems.DECORATIVE_TANK.get())) {
                tanks++;
            } else if (!s.isEmpty() && TOGGLES.values().stream().noneMatch(t -> t.test(s))) {
                return false;
            }
        }
        return tanks == 1 && input.ingredientCount() > 1;
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack tank = ItemStack.EMPTY;
        for (int i = 0; i < input.size(); i++) {
            if (input.getItem(i).is(TorsionItems.DECORATIVE_TANK.get())) {
                tank = input.getItem(i);
            }
        }
        if (tank.isEmpty()) {
            return ItemStack.EMPTY;
        }
        BlockItemStateProperties s = tank.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        for (var e : TOGGLES.entrySet()) {
            if (present(input, e.getValue())) {
                s = s.with(e.getKey(), !Boolean.TRUE.equals(s.get(e.getKey())));
            }
        }
        ItemStack out = tank.copyWithCount(1);
        Map<String, String> on = new HashMap<>(s.properties());
        on.values().removeIf("false"::equals);
        if (on.isEmpty()) {
            out.remove(DataComponents.BLOCK_STATE);
        } else {
            out.set(DataComponents.BLOCK_STATE, new BlockItemStateProperties(on));
        }
        return out;
    }

    private static boolean present(CraftingInput input, Predicate<ItemStack> toggle) {
        for (int i = 0; i < input.size(); i++) {
            if (toggle.test(input.getItem(i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public RecipeSerializer<DecorativeTankSettingsRecipe> getSerializer() {
        return SERIALIZER;
    }
}
