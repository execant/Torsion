/*
 * Recipe type, serializer and recipe book category registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.function.Supplier;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.bench.EngineeringRecipe;
import dev.execant.torsion.bench.RecyclingRecipe;
import dev.execant.torsion.decor.DecorativeTankSettingsRecipe;
import dev.execant.torsion.decor.SlideDyeingRecipe;
import dev.execant.torsion.foundry.AlloyingRecipe;
import dev.execant.torsion.foundry.ForgingRecipe;
import dev.execant.torsion.processing.CentrifugeRecipe;
import dev.execant.torsion.processing.CompactingRecipe;
import dev.execant.torsion.processing.CrystallizingRecipe;
import dev.execant.torsion.processing.DryingRecipe;
import dev.execant.torsion.processing.FrictionRecipe;
import dev.execant.torsion.processing.GrindingRecipe;
import dev.execant.torsion.processing.MeltingRecipe;
import dev.execant.torsion.processing.PulseJetRecipe;
import dev.execant.torsion.processing.WettingRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionRecipes {
    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Torsion.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Torsion.MODID);
    public static final DeferredRegister<RecipeBookCategory> BOOK_CATEGORIES =
            DeferredRegister.create(Registries.RECIPE_BOOK_CATEGORY, Torsion.MODID);

    public static final Supplier<RecipeType<AlloyingRecipe>> ALLOYING = type("alloying");
    public static final Supplier<RecipeType<ForgingRecipe>> FORGING = type("forging");
    public static final Supplier<RecipeType<EngineeringRecipe>> ENGINEERING = type("engineering");
    public static final Supplier<RecipeType<RecyclingRecipe>> RECYCLING = type("recycling");
    public static final Supplier<RecipeType<GrindingRecipe>> GRINDING = type("grinding");
    public static final Supplier<RecipeType<PulseJetRecipe>> PULSE_JET = type("pulse_jet");
    public static final Supplier<RecipeType<CentrifugeRecipe>> CENTRIFUGE = type("centrifuge");
    public static final Supplier<RecipeType<CompactingRecipe>> COMPACTING = type("compacting");
    public static final Supplier<RecipeType<FrictionRecipe>> FRICTION = type("friction");
    public static final Supplier<RecipeType<MeltingRecipe>> MELTING = type("melting");
    public static final Supplier<RecipeType<CrystallizingRecipe>> CRYSTALLIZING = type("crystallizing");
    public static final Supplier<RecipeType<DryingRecipe>> DRYING = type("drying");
    public static final Supplier<RecipeType<WettingRecipe>> WETTING = type("wetting");

    static {
        SERIALIZERS.register("alloying", () -> AlloyingRecipe.SERIALIZER);
        SERIALIZERS.register("forging", () -> ForgingRecipe.SERIALIZER);
        SERIALIZERS.register("engineering", () -> EngineeringRecipe.SERIALIZER);
        SERIALIZERS.register("recycling", () -> RecyclingRecipe.SERIALIZER);
        SERIALIZERS.register("grinding", () -> GrindingRecipe.SERIALIZER);
        SERIALIZERS.register("pulse_jet", () -> PulseJetRecipe.SERIALIZER);
        SERIALIZERS.register("centrifuge", () -> CentrifugeRecipe.SERIALIZER);
        SERIALIZERS.register("compacting", () -> CompactingRecipe.SERIALIZER);
        SERIALIZERS.register("friction", () -> FrictionRecipe.SERIALIZER);
        SERIALIZERS.register("melting", () -> MeltingRecipe.SERIALIZER);
        SERIALIZERS.register("crystallizing", () -> CrystallizingRecipe.SERIALIZER);
        SERIALIZERS.register("drying", () -> DryingRecipe.SERIALIZER);
        SERIALIZERS.register("wetting", () -> WettingRecipe.SERIALIZER);
        SERIALIZERS.register("slide_dyeing", () -> SlideDyeingRecipe.SERIALIZER);
        SERIALIZERS.register("decorative_tank_settings", () -> DecorativeTankSettingsRecipe.SERIALIZER);
    }

    public static final Supplier<RecipeBookCategory> FOUNDRY_BOOK =
            BOOK_CATEGORIES.register("foundry", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> BENCH_BOOK =
            BOOK_CATEGORIES.register("engineering_bench", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> GRINDER_BOOK =
            BOOK_CATEGORIES.register("grinder", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> PULSE_JET_BOOK =
            BOOK_CATEGORIES.register("pulse_jet_furnace", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> CENTRIFUGE_BOOK =
            BOOK_CATEGORIES.register("centrifuge", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> COMPACTOR_BOOK =
            BOOK_CATEGORIES.register("compactor", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> FRICTION_BOOK =
            BOOK_CATEGORIES.register("friction_heater", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> ROCK_MELTER_BOOK =
            BOOK_CATEGORIES.register("rock_melter", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> CRYSTALLIZER_BOOK =
            BOOK_CATEGORIES.register("crystallizer", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> DRYING_BED_BOOK =
            BOOK_CATEGORIES.register("drying_bed", RecipeBookCategory::new);
    public static final Supplier<RecipeBookCategory> WETTER_BOOK =
            BOOK_CATEGORIES.register("wetter", RecipeBookCategory::new);

    private TorsionRecipes() {
    }

    private static <T extends Recipe<?>> Supplier<RecipeType<T>> type(String name) {
        return TYPES.register(name, id -> RecipeType.simple(id));
    }
}
