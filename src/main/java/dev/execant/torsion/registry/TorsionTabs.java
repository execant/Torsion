/*
 * Creative tab
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.Objects;
import java.util.function.Supplier;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.decor.DecorativeTankItem;
import dev.execant.torsion.decor.SlideDyeingRecipe;
import dev.execant.torsion.gear.BedrockGear;
import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.item.SpawnerItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Torsion.MODID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.torsion"))
            .icon(() -> new ItemStack(TorsionItems.GEARBOXES.get(ShaftMaterial.STEEL).get()))
            .displayItems((params, out) -> {
                out.accept(TorsionItems.DC_ENGINE.get());
                out.accept(TorsionItems.WIND_ENGINE.get());
                out.accept(TorsionItems.STEAM_ENGINE.get());
                out.accept(TorsionItems.GASOLINE_ENGINE.get());
                out.accept(TorsionItems.AC_ENGINE.get());
                out.accept(TorsionItems.PERFORMANCE_ENGINE.get());
                out.accept(TorsionItems.HYDROKINETIC_ENGINE.get());
                out.accept(TorsionItems.MICROTURBINE.get());
                out.accept(TorsionItems.GAS_TURBINE.get());
                out.accept(TorsionItems.MAGNETOSTATIC_ENGINE.get());
                out.accept(TorsionItems.DYNAMO.get());
                out.accept(TorsionItems.PIPE.get());
                out.accept(TorsionItems.FUEL_LINE.get());
                out.accept(TorsionItems.HOSE.get());
                out.accept(TorsionItems.BEDROCK_PIPE.get());
                out.accept(TorsionItems.VALVE_PIPE.get());
                out.accept(TorsionItems.BYPASS_PIPE.get());
                out.accept(TorsionItems.SEPARATOR_PIPE.get());
                out.accept(TorsionItems.SUCTION_PIPE.get());
                out.accept(TorsionItems.CANOLA_SEEDS.get());
                out.accept(TorsionItems.DENSE_CANOLA_SEEDS.get());
                for (ShaftMaterial m : ShaftMaterial.values()) {
                    out.accept(TorsionItems.SHAFTS.get(m).get());
                }
                out.accept(TorsionItems.CROSS_SHAFT.get());
                for (ShaftMaterial m : ShaftMaterial.values()) {
                    for (int r : GearboxBlockEntity.RATIOS) {
                        ItemStack stack = new ItemStack(TorsionItems.GEARBOXES.get(m).get());
                        stack.set(TorsionComponents.RATIO, r);
                        out.accept(stack);
                    }
                }
                out.accept(TorsionItems.BEVEL_GEARS.get());
                out.accept(TorsionItems.CLUTCH.get());
                TorsionItems.FLYWHEELS.values().forEach(out::accept);
                out.accept(TorsionItems.WORM_GEARBOX.get());
                out.accept(TorsionItems.HIGH_RATIO_GEARBOX.get());
                out.accept(TorsionItems.PULLEY.get());
                out.accept(TorsionItems.SPROCKET.get());
                out.accept(TorsionItems.TAKEOFF_PULLEY.get());
                out.accept(TorsionItems.DYNAMOMETER.get());
                out.accept(TorsionItems.BUS_CONTROLLER.get());
                out.accept(TorsionItems.POWER_BUS.get());
                out.accept(TorsionItems.WINDER.get());
                out.accept(TorsionItems.CVT.get());
                out.accept(TorsionItems.ACCUMULATOR.get());
                out.accept(TorsionItems.BEDROCK_ACCUMULATOR.get());
                out.accept(TorsionItems.SELECTOR_CLUTCH.get());
                out.accept(TorsionItems.DISTRIBUTION_CLUTCH.get());
                out.accept(TorsionItems.SPLITTER.get());
                ItemStack hardened = new ItemStack(TorsionItems.SPLITTER.get());
                hardened.set(TorsionComponents.BEDROCK_GEARS, Unit.INSTANCE);
                out.accept(hardened);
                TorsionItems.MACHINES.forEach(out::accept);
                out.accept(TorsionItems.DECORATIVE_TANK.get());
                for (Fluid f : new Fluid[] {Fluids.WATER, Fluids.LAVA}) {
                    ItemStack tank = new ItemStack(TorsionItems.DECORATIVE_TANK.get());
                    FuelHolder.fill(tank, f, DecorativeTankItem.FILL);
                    out.accept(tank);
                }
                out.accept(TorsionItems.MUSIC_DISC.get());
                for (int i = 0; i < SlideDyeingRecipe.PICTURES; i++) {
                    ItemStack slide = new ItemStack(TorsionItems.SLIDE.get());
                    slide.set(TorsionComponents.SLIDE, i);
                    out.accept(slide);
                }
            })
            .build());

    public static final Supplier<CreativeModeTab> TOOLS = TABS.register("tools", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.torsion.tools"))
            .icon(() -> new ItemStack(TorsionItems.SCREWDRIVER.get()))
            .withTabsBefore(Torsion.id("main"))
            .displayItems((params, out) -> {
                out.accept(TorsionItems.SCREWDRIVER.get());
                out.accept(TorsionItems.POWER_GAUGE.get());
                out.accept(TorsionItems.HANDBOOK.get());
                TorsionItems.GEAR.forEach(i -> out.accept(shown(i.get(), params.holders())));
            })
            .build());

    public static final Supplier<CreativeModeTab> PARTS = TABS.register("parts", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.torsion.parts"))
            .icon(() -> new ItemStack(TorsionItems.part(GearPart.GEAR, ShaftMaterial.STEEL)))
            .withTabsBefore(Torsion.id("tools"))
            .displayItems((params, out) -> {
                TorsionItems.INGREDIENTS.forEach(i -> out.accept(i.get()));
                TorsionFluids.ALL.forEach(f -> out.accept(f.bucket().get()));
            })
            .build());

    /* A spawner for each creature that has a spawn egg */
    public static final Supplier<CreativeModeTab> SPAWNERS = TABS.register("spawners", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.torsion.spawners"))
            .icon(() -> SpawnerItem.of(EntityTypes.ZOMBIE))
            .withTabsBefore(Torsion.id("parts"))
            .displayItems((params, out) -> BuiltInRegistries.ITEM.stream()
                    .map(i -> SpawnEggItem.getType(new ItemStack(i)))
                    .filter(Objects::nonNull)
                    .forEach(t -> out.accept(SpawnerItem.of(t))))
            .build());

    private TorsionTabs() {
    }

    /* Gear as it comes: bedrock pieces enchanted, spring tools wound full */
    private static ItemStack shown(Item item, HolderLookup.Provider lookup) {
        ItemStack stack = BedrockGear.stack(item, lookup);
        if (item instanceof ChargeableItem) {
            TensionCoilItem.setCharge(stack, TensionCoilItem.MAX_CHARGE);
        }
        return stack;
    }
}
