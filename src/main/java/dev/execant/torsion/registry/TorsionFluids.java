/*
 * Fluid registrations: type, source, flowing form, block and bucket
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.ArrayList;
import java.util.List;

import dev.execant.torsion.Torsion;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class TorsionFluids {
    public static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Torsion.MODID);
    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Torsion.MODID);

    public record Entry(String name, DeferredHolder<FluidType, FluidType> type,
            DeferredHolder<Fluid, BaseFlowingFluid.Source> source,
            DeferredHolder<Fluid, BaseFlowingFluid.Flowing> flowing,
            DeferredBlock<LiquidBlock> block, DeferredItem<BucketItem> bucket) {
    }

    public static final List<Entry> ALL = new ArrayList<>();

    /** Gearbox lubricant, pressed from canola seeds. */
    public static final Entry LUBRICANT = fluid("lubricant", MapColor.COLOR_YELLOW,
            FluidType.Properties.create().density(900).viscosity(3000).canSwim(false));
    /** Engine fuel, from fermented plant matter. */
    public static final Entry ETHANOL = fluid("ethanol", MapColor.COLOR_LIGHT_GRAY,
            FluidType.Properties.create().density(790).viscosity(1200));
    /** Turbine fuel, from the fractionator. */
    public static final Entry JET_FUEL = fluid("jet_fuel", MapColor.COLOR_ORANGE,
            FluidType.Properties.create().density(810).viscosity(800));
    /** Refrigerant from the refrigerator, at 77 K. */
    public static final Entry LIQUID_NITROGEN = fluid("liquid_nitrogen", MapColor.COLOR_LIGHT_BLUE,
            FluidType.Properties.create().density(808).viscosity(160).temperature(77));
    /** Defoliant, poured from poison potions. */
    public static final Entry POISON = fluid("poison", MapColor.COLOR_GREEN,
            FluidType.Properties.create().density(1050).viscosity(1100));

    private TorsionFluids() {
    }

    private static Entry fluid(String name, MapColor colour, FluidType.Properties props) {
        BaseFlowingFluid.Properties[] flow = new BaseFlowingFluid.Properties[1];
        var type = TYPES.register(name, () -> new FluidType(props.descriptionId("fluid_type.torsion." + name)));
        var source = FLUIDS.register(name, () -> new BaseFlowingFluid.Source(flow[0]));
        var flowing = FLUIDS.register("flowing_" + name, () -> new BaseFlowingFluid.Flowing(flow[0]));
        DeferredBlock<LiquidBlock> block = TorsionBlocks.BLOCKS.registerBlock(name,
                p -> new LiquidBlock(source.get(), p),
                p -> p.mapColor(colour).replaceable().noCollision().strength(100.0F)
                        .pushReaction(PushReaction.DESTROY).noLootTable().liquid().sound(SoundType.EMPTY));
        DeferredItem<BucketItem> bucket = TorsionItems.ITEMS.registerItem(name + "_bucket",
                p -> new BucketItem(source.get(), p), p -> p.craftRemainder(Items.BUCKET).stacksTo(1));
        flow[0] = new BaseFlowingFluid.Properties(type, source, flowing).bucket(bucket).block(block);
        Entry e = new Entry(name, type, source, flowing, block, bucket);
        ALL.add(e);
        return e;
    }
}
