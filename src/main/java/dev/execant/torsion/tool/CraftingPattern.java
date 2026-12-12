/*
 * What a crafting pattern holds: a grid of single items, what they make
 * at a crafting table, engineering bench or foundry, and how far a
 * machine following it may fill each slot
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.execant.torsion.foundry.FoundryInput;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionRecipes;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

public record CraftingPattern(Mode mode, int limit, ItemContainerContents grid, Optional<ItemStackTemplate> output) {
    public static final int SIZE = 9;
    public static final int MAX_LIMIT = 64;
    public static final CraftingPattern BLANK =
            new CraftingPattern(Mode.CRAFTING, MAX_LIMIT, ItemContainerContents.EMPTY, Optional.empty());

    public static final Codec<CraftingPattern> CODEC = RecordCodecBuilder.create(i -> i.group(
            Mode.CODEC.optionalFieldOf("mode", Mode.CRAFTING).forGetter(CraftingPattern::mode),
            ExtraCodecs.intRange(1, MAX_LIMIT).optionalFieldOf("limit", MAX_LIMIT).forGetter(CraftingPattern::limit),
            ItemContainerContents.CODEC.optionalFieldOf("grid", ItemContainerContents.EMPTY)
                    .forGetter(CraftingPattern::grid),
            ItemStackTemplate.CODEC.optionalFieldOf("output").forGetter(CraftingPattern::output))
            .apply(i, CraftingPattern::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CraftingPattern> STREAM_CODEC = StreamCodec.composite(
            Mode.STREAM_CODEC, CraftingPattern::mode,
            ByteBufCodecs.VAR_INT, CraftingPattern::limit,
            ItemContainerContents.STREAM_CODEC, CraftingPattern::grid,
            ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC), CraftingPattern::output,
            CraftingPattern::new);

    /** Which machine's recipes the grid is read against. */
    public enum Mode implements StringRepresentable {
        CRAFTING, BENCH, FOUNDRY;

        public static final Codec<Mode> CODEC = StringRepresentable.fromEnum(Mode::values);
        public static final StreamCodec<ByteBuf, Mode> STREAM_CODEC =
                ByteBufCodecs.idMapper(i -> values()[i], Mode::ordinal);

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public Component title() {
            return Component.translatable("gui.torsion.crafting_pattern.mode." + getSerializedName());
        }

        public ItemStack icon() {
            return new ItemStack(switch (this) {
                case CRAFTING -> Items.CRAFTING_TABLE;
                case BENCH -> TorsionBlocks.ENGINEERING_BENCH.get();
                case FOUNDRY -> TorsionBlocks.FOUNDRY.get();
            });
        }
    }

    public static CraftingPattern of(ItemStack stack) {
        return stack.getOrDefault(TorsionComponents.CRAFTING_PATTERN.get(), BLANK);
    }

    public NonNullList<ItemStack> items() {
        NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        grid.copyInto(items);
        return items;
    }

    public ItemStack result() {
        return output.map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }

    /**
     * Whether a machine reading patterns in {@code machine} mode lets {@code stack} into grid slot
     * {@code slot}, which holds {@code held}: only the pattern's item, and only up to its limit.
     */
    public boolean admits(Mode machine, int slot, ItemStack stack, ItemStack held) {
        ItemStack want = items().get(slot);
        return mode == machine && !want.isEmpty() && ItemStack.isSameItemSameComponents(stack, want)
                && held.getCount() + stack.getCount() <= Math.min(stack.getMaxStackSize(), limit);
    }

    /** What {@code grid} makes in {@code mode}; a foundry pattern is read as if hot enough. */
    public static ItemStack result(Mode mode, ServerLevel level, List<ItemStack> grid) {
        var recipes = level.recipeAccess();
        CraftingInput in = CraftingInput.of(3, 3, grid);
        Optional<ItemStack> out = switch (mode) {
            case CRAFTING -> Optional.empty();
            case BENCH -> recipes.getRecipeFor(TorsionRecipes.ENGINEERING.get(), in, level)
                    .map(r -> r.value().assemble(in));
            case FOUNDRY -> {
                FoundryInput f = new FoundryInput(grid, NonNullList.withSize(3, ItemStack.EMPTY), Integer.MAX_VALUE);
                yield recipes.getRecipeFor(TorsionRecipes.FORGING.get(), f, level).map(r -> r.value().assemble(f));
            }
        };
        if (mode == Mode.FOUNDRY || out.isPresent()) {
            return out.orElse(ItemStack.EMPTY);
        }
        return recipes.getRecipeFor(RecipeType.CRAFTING, in, level).map(r -> r.value().assemble(in))
                .orElse(ItemStack.EMPTY);
    }
}
