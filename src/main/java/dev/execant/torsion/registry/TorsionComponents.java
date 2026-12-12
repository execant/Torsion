/*
 * Item data component registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.decor.DecorativeTankItem;
import dev.execant.torsion.decor.MusicNote;
import dev.execant.torsion.decor.SlideDyeingRecipe;
import dev.execant.torsion.defence.RailgunRound;
import dev.execant.torsion.engine.IntegratedGearboxItem;
import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.logistics.StoredStack;
import dev.execant.torsion.machine.UpgradeItem;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.tool.CraftingPattern;
import dev.execant.torsion.tool.CraftingPatternItem;
import dev.execant.torsion.tool.GravelGunItem;
import dev.execant.torsion.tool.HandPumpItem;
import dev.execant.torsion.transmission.GearWear;
import dev.execant.torsion.transmission.GearboxBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.players.NameAndId;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.tooltip.TooltipAppender;
import net.neoforged.neoforge.common.tooltip.TooltipLocation;
import net.neoforged.neoforge.event.RegisterTooltipAppendersEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Torsion.MODID);

    private static final Codec<Integer> RATIO_CODEC = Codec.INT.validate(r -> GearboxBlockEntity.isValidRatio(r)
            ? DataResult.success(r)
            : DataResult.error(() -> "invalid gear ratio " + r + ", must be 2, 4, 8 or 16"));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RATIO =
            COMPONENTS.registerComponentType("ratio",
                    b -> b.persistent(RATIO_CODEC).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Gearbox wear, see {@link dev.execant.torsion.transmission.GearWear}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> WEAR =
            COMPONENTS.registerComponentType("wear",
                    b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Lubricant held by a gearbox, in millibuckets. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> LUBRICANT =
            COMPONENTS.registerComponentType("lubricant",
                    b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Bearing fitted to a gearbox, when it is not the gearbox's own. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ShaftMaterial>> BEARING =
            COMPONENTS.registerComponentType("bearing",
                    b -> b.persistent(ShaftMaterial.CODEC).networkSynchronized(ShaftMaterial.STREAM_CODEC));

    /** Bedrock gears in a splitter, which let it merge any number of engines. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> BEDROCK_GEARS =
            COMPONENTS.registerComponentType("bedrock_gears",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Wear a grindstone can still hone out of a tool, in points. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> HONES_LEFT =
            COMPONENTS.registerComponentType("hones_left",
                    b -> b.persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Energy wound into a spring accumulator, in its own units of twenty to the joule. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> STORED_ENERGY =
            COMPONENTS.registerComponentType("stored_energy",
                    b -> b.persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** Liquid a reservoir held when it was broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> STORED_FLUID =
            COMPONENTS.registerComponentType("stored_fluid",
                    b -> b.persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC));

    /** Stacks a scalable chest held when it was broken. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<StoredStack>>> STORED_ITEMS =
            COMPONENTS.registerComponentType("stored_items",
                    b -> b.persistent(StoredStack.LIST_CODEC).networkSynchronized(StoredStack.LIST_STREAM_CODEC));

    /** First pulley a belt or chain was used on, until it is used on the second. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> BELT_END =
            COMPONENTS.registerComponentType("belt_end",
                    b -> b.persistent(BlockPos.CODEC).networkSynchronized(BlockPos.STREAM_CODEC));

    /** Turns wound onto a tension coil. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGE =
            COMPONENTS.registerComponentType("charge",
                    b -> b.persistent(ExtraCodecs.intRange(0, 32000)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Bedrock shaft fitted to a hydrokinetic engine, which lets it bear four times the torque. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> BEDROCK_SHAFT =
            COMPONENTS.registerComponentType("bedrock_shaft",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Night vision fitted to a bedrock helmet from a pair of goggles. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> NIGHT_VISION =
            COMPONENTS.registerComponentType("night_vision",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** A visor fitted to a bedrock helmet, which endermen take no offence at. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> VISOR =
            COMPONENTS.registerComponentType("visor",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Wings fitted to a jetpack: spread when true, folded away when false. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> PACK_WINGS =
            COMPONENTS.registerComponentType("pack_wings",
                    b -> b.persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL));

    /** A gas turbine fitted to a jetpack, which quadruples its thrust on jet fuel. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> PACK_TURBINE =
            COMPONENTS.registerComponentType("pack_turbine",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Cooling fins fitted to a jetpack, which keep its fuel from going off in lava or fire. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> PACK_FINS =
            COMPONENTS.registerComponentType("pack_fins",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Terraformer a tile selector chooses columns for. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlobalPos>> TERRAFORMER =
            COMPONENTS.registerComponentType("terraformer",
                    b -> b.persistent(GlobalPos.CODEC).networkSynchronized(GlobalPos.STREAM_CODEC));

    /** A hand pump set to put liquid out rather than take it up. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> PUMP_PLACES =
            COMPONENTS.registerComponentType("pump_places",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** The player a cannon key belongs to, set on the first tick it is carried. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<NameAndId>> KEY_OWNER =
            COMPONENTS.registerComponentType("key_owner",
                    b -> b.persistent(NameAndId.CODEC).networkSynchronized(StreamCodec.composite(
                            UUIDUtil.STREAM_CODEC, NameAndId::id, ByteBufCodecs.STRING_UTF8, NameAndId::name,
                            NameAndId::new)));

    /** Music taken down from a music box: each channel's notes, packed as {@link MusicNote#pack()}. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<List<Integer>>>> MUSIC =
            COMPONENTS.registerComponentType("music", b -> b.persistent(Codec.INT.listOf().listOf())
                    .networkSynchronized(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list())
                            .apply(ByteBufCodecs.list())));

    /** Afterburner fitted to a gas turbine. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> AFTERBURNER =
            COMPONENTS.registerComponentType("afterburner",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Foreign object damage a gas turbine has taken, 1 to 8. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> TURBINE_DAMAGE =
            COMPONENTS.registerComponentType("turbine_damage",
                    b -> b.persistent(ExtraCodecs.POSITIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Magnetization of a shaft core, in microteslas. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> MAGNETIZATION =
            COMPONENTS.registerComponentType("magnetization",
                    b -> b.persistent(ExtraCodecs.POSITIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Tier of a magnetostatic engine, 1 to 5; none at tier 0. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CONVERTER_TIER =
            COMPONENTS.registerComponentType("converter_tier",
                    b -> b.persistent(ExtraCodecs.intRange(1, 5)).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Efficiency upgrade fitted to a magnetostatic engine. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> EFFICIENCY_BOOST =
            COMPONENTS.registerComponentType("efficiency_boost",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Flux upgrade fitted to a dynamo. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Unit>> FLUX =
            COMPONENTS.registerComponentType("flux",
                    b -> b.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    /** Forge Energy a magnetostatic engine holds. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> STORED_FE =
            COMPONENTS.registerComponentType("stored_fe",
                    b -> b.persistent(ExtraCodecs.POSITIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    /** Which of the projector's 24 pictures a slide bears, from 0. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SLIDE =
            COMPONENTS.registerComponentType("slide",
                    b -> b.persistent(ExtraCodecs.intRange(0, SlideDyeingRecipe.PICTURES - 1))
                            .networkSynchronized(ByteBufCodecs.VAR_INT));

    /** A crafting pattern's grid, mode and input limit. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CraftingPattern>> CRAFTING_PATTERN =
            COMPONENTS.registerComponentType("crafting_pattern",
                    b -> b.persistent(CraftingPattern.CODEC).networkSynchronized(CraftingPattern.STREAM_CODEC));

    /** The creature a spawner item sets its spawner to make. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<EntityType<?>>> SPAWNER_MOB =
            COMPONENTS.registerComponentType("spawner_mob",
                    b -> b.persistent(BuiltInRegistries.ENTITY_TYPE.byNameCodec())
                            .networkSynchronized(ByteBufCodecs.registry(Registries.ENTITY_TYPE)));

    private TorsionComponents() {
    }

    private static void line(Consumer<Component> out, String key, Object arg) {
        out.accept(Component.translatable(key, arg).withStyle(ChatFormatting.GRAY));
    }

    /* NeoForge asks every component appender about every stack, so each checks the stack carries its component */
    private static void appender(RegisterTooltipAppendersEvent event, Supplier<? extends DataComponentType<?>> type,
            TooltipAppender appender) {
        event.registerComponentAppenderBeforeAll(type, (stack, context, display, player, flag, out) -> {
            if (stack.has(type.get()) && display.shows(type.get())) {
                appender.append(stack, context, display, player, flag, out);
            }
        });
    }

    private static void pattern(CraftingPattern p, Consumer<Component> out) {
        ItemStack made = p.result();
        if (p.grid().nonEmptyItemCopyStream().findAny().isEmpty()) {
            out.accept(Component.translatable("tooltip.torsion.crafting_pattern.blank").withStyle(ChatFormatting.GRAY));
        } else if (made.isEmpty()) {
            out.accept(Component.translatable("tooltip.torsion.crafting_pattern.nothing")
                    .withStyle(ChatFormatting.GRAY));
        } else {
            out.accept(Component.translatable("tooltip.torsion.crafting_pattern.makes", made.getCount(),
                    made.getHoverName()).withStyle(ChatFormatting.GRAY));
        }
        line(out, "tooltip.torsion.crafting_pattern.mode", p.mode().title());
        if (p.limit() < CraftingPattern.MAX_LIMIT) {
            line(out, "tooltip.torsion.crafting_pattern.limit", p.limit());
        }
    }

    public static void tooltips(RegisterTooltipAppendersEvent event) {
        event.registerAppender(TooltipLocation.HEAD, (stack, context, display, player, flag, out) -> {
            if (stack.getItem() instanceof RailgunRound r) {
                line(out, "tooltip.torsion.railgun_round", RailgunRound.torque(r.weight()));
            }
            if (stack.getItem() instanceof IntegratedGearboxItem g) {
                int gear = IntegratedGearboxItem.gear(stack);
                String key = g.ratio() == 0 ? "bare" : gear > 0 ? "torque" : gear < 0 ? "speed" : "dry";
                line(out, "tooltip.torsion.integrated_gearbox." + key, key.equals("dry")
                        ? IntegratedGearboxItem.CAPACITY : g.ratio());
            } else if (stack.getItem() instanceof UpgradeItem) {
                out.accept(Component.translatable(stack.getItem().getDescriptionId() + ".use")
                        .withStyle(ChatFormatting.GRAY));
            }
            if (stack.getItem() instanceof CraftingPatternItem) {
                pattern(CraftingPattern.of(stack), out);
            }
            if (stack.getItem() instanceof HandPumpItem) {
                out.accept(HandPumpItem.mode(stack).copy().withStyle(ChatFormatting.GRAY));
            }
            if (stack.getItem() instanceof DecorativeTankItem) {
                DecorativeTankItem.settings(stack, out);
            }
            if (stack.getItem() instanceof GravelGunItem) {
                float hearts = GravelGunItem.damage(stack.getOrDefault(CHARGE, 0)) / 2;
                line(out, "tooltip.torsion.gravel_gun", String.format(Locale.ROOT, "%.1f", hearts));
            }
        });
        appender(event, WEAR, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.gearbox.wear", GearWear.damagePercent(stack.getOrDefault(WEAR, 0))));
        appender(event, LUBRICANT, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.gearbox.lubricant", stack.getOrDefault(LUBRICANT, 0)));
        appender(event, CHARGE, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.charge", stack.getOrDefault(CHARGE, 0)));
        appender(event, TURBINE_DAMAGE, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.turbine_damage", stack.getOrDefault(TURBINE_DAMAGE, 0)));
        appender(event, AFTERBURNER, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.afterburner").withStyle(ChatFormatting.GRAY)));
        appender(event, MAGNETIZATION, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.magnetization", stack.getOrDefault(MAGNETIZATION, 0)));
        appender(event, CONVERTER_TIER, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.converter_tier", stack.getOrDefault(CONVERTER_TIER, 0)));
        appender(event, EFFICIENCY_BOOST, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.efficiency_boost").withStyle(ChatFormatting.GRAY)));
        appender(event, FLUX, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.flux").withStyle(ChatFormatting.GRAY)));
        appender(event, STORED_FE, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.stored_fe", String.format("%,d", stack.getOrDefault(STORED_FE, 0))));
        appender(event, BELT_END, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.belt_end", stack.getOrDefault(BELT_END, BlockPos.ZERO).toShortString()));
        appender(event, TERRAFORMER, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.terraformer", stack.get(TERRAFORMER).pos().toShortString()));
        appender(event, STORED_ENERGY, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.stored_energy", stack.getOrDefault(STORED_ENERGY, 0L) / 20));
        appender(event, STORED_FLUID, (stack, context, display, player, flag, out) -> {
            FluidStack f = stack.getOrDefault(STORED_FLUID, SimpleFluidContent.EMPTY).copy();
            out.accept(Component.translatable("tooltip.torsion.stored_fluid", String.format("%,d", f.getAmount()),
                    f.getFluidType().getDescription()).withStyle(ChatFormatting.GRAY));
        });
        appender(event, STORED_ITEMS, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.stored_items", stack.getOrDefault(STORED_ITEMS, List.of()).size()));
        appender(event, MUSIC, (stack, context, display, player, flag, out) -> {
            List<List<Integer>> music = stack.getOrDefault(MUSIC, List.of());
            out.accept(Component.translatable("tooltip.torsion.music").withStyle(ChatFormatting.GRAY));
            for (int c = 0; c < music.size(); c++) {
                if (!music.get(c).isEmpty()) {
                    out.accept(Component.translatable("tooltip.torsion.music.channel", c + 1, music.get(c).size())
                            .withStyle(ChatFormatting.GRAY));
                }
            }
        });
        appender(event, SLIDE, (stack, context, display, player, flag, out) ->
                line(out, "tooltip.torsion.slide", stack.getOrDefault(SLIDE, 0) + 1));
        appender(event, BEDROCK_GEARS, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.bedrock_gears").withStyle(ChatFormatting.GRAY)));
        appender(event, BEDROCK_SHAFT, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.bedrock_shaft").withStyle(ChatFormatting.GRAY)));
        appender(event, NIGHT_VISION, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.night_vision").withStyle(ChatFormatting.GRAY)));
        appender(event, VISOR, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.visor").withStyle(ChatFormatting.GRAY)));
        appender(event, PACK_WINGS, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable(stack.getOrDefault(PACK_WINGS, true)
                        ? "tooltip.torsion.pack_wings" : "tooltip.torsion.pack_wings.folded")
                        .withStyle(ChatFormatting.GRAY)));
        appender(event, PACK_TURBINE, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.pack_turbine").withStyle(ChatFormatting.GRAY)));
        appender(event, PACK_FINS, (stack, context, display, player, flag, out) ->
                out.accept(Component.translatable("tooltip.torsion.pack_fins").withStyle(ChatFormatting.GRAY)));
        appender(event, KEY_OWNER, (stack, context, display, player, flag, out) -> {
            NameAndId owner = stack.get(KEY_OWNER);
            if (owner != null) {
                out.accept(Component.translatable("tooltip.torsion.key_owner", owner.name())
                        .withStyle(ChatFormatting.GRAY));
            }
        });
        appender(event, BEARING, (stack, context, display, player, flag, out) -> {
            ShaftMaterial m = stack.get(BEARING);
            if (m != null) {
                Item part = TorsionItems.part(GearPart.BEARING, m);
                line(out, "tooltip.torsion.gearbox.fitted", part.getName(new ItemStack(part)));
            }
        });
    }
}
