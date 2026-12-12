/*
 * Centrifuge recipe: one item in, items and a fluid out, each by chance
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * @param perOperation how many of the input one operation may work through
 */
public record CentrifugeRecipe(Ingredient input, List<Output> outputs, Optional<FluidOutput> fluid,
        int perOperation) implements Recipe<SingleRecipeInput> {
    /** A stack that comes out {@code chance} percent of the time. */
    public record Output(ItemStackTemplate result, float chance) {
        static final Codec<Output> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(Output::result),
                Codec.floatRange(0, 100).fieldOf("chance").forGetter(Output::chance)
        ).apply(i, Output::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Output> STREAM_CODEC = StreamCodec.composite(
                ItemStackTemplate.STREAM_CODEC, Output::result, ByteBufCodecs.FLOAT, Output::chance, Output::new);
    }

    /** {@code amount} mB of {@code fluid}, {@code chance} percent of the time. */
    public record FluidOutput(Fluid fluid, int amount, float chance) {
        static final Codec<FluidOutput> CODEC = RecordCodecBuilder.create(i -> i.group(
                BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").forGetter(FluidOutput::fluid),
                ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidOutput::amount),
                Codec.floatRange(0, 100).fieldOf("chance").forGetter(FluidOutput::chance)
        ).apply(i, FluidOutput::new));
        static final StreamCodec<RegistryFriendlyByteBuf, FluidOutput> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.registry(Registries.FLUID), FluidOutput::fluid,
                ByteBufCodecs.VAR_INT, FluidOutput::amount, ByteBufCodecs.FLOAT, FluidOutput::chance,
                FluidOutput::new);
    }

    public static final MapCodec<CentrifugeRecipe> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC.fieldOf("input").forGetter(CentrifugeRecipe::input),
            Output.CODEC.listOf().optionalFieldOf("outputs", List.of()).forGetter(CentrifugeRecipe::outputs),
            FluidOutput.CODEC.optionalFieldOf("fluid").forGetter(CentrifugeRecipe::fluid),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("per_operation", 1).forGetter(CentrifugeRecipe::perOperation)
    ).apply(i, CentrifugeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CentrifugeRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, CentrifugeRecipe::input,
            Output.STREAM_CODEC.apply(ByteBufCodecs.list()), CentrifugeRecipe::outputs,
            ByteBufCodecs.optional(FluidOutput.STREAM_CODEC), CentrifugeRecipe::fluid,
            ByteBufCodecs.VAR_INT, CentrifugeRecipe::perOperation,
            CentrifugeRecipe::new);

    public static final RecipeSerializer<CentrifugeRecipe> SERIALIZER =
            new RecipeSerializer<>(MAP_CODEC, STREAM_CODEC);

    @Override
    public boolean matches(SingleRecipeInput in, Level level) {
        return input.test(in.item());
    }

    /* The first output, for recipe books; the machine rolls them all itself */
    @Override
    public ItemStack assemble(SingleRecipeInput in) {
        return outputs.isEmpty() ? ItemStack.EMPTY : outputs.get(0).result().create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<CentrifugeRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public RecipeType<CentrifugeRecipe> getType() {
        return TorsionRecipes.CENTRIFUGE.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return TorsionRecipes.CENTRIFUGE_BOOK.get();
    }
}
