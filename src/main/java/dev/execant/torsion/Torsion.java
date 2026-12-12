/*
 * Mod entry point
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion;

import dev.execant.torsion.defence.FrozenEffect;
import dev.execant.torsion.defence.GatlingRound;
import dev.execant.torsion.gear.BedrockArmourItem;
import dev.execant.torsion.gear.BreakOverride;
import dev.execant.torsion.gear.NightSight;
import dev.execant.torsion.gear.SpringBootsItem;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.network.CameraViewPayload;
import dev.execant.torsion.network.SetValuePayload;
import dev.execant.torsion.registry.TorsionAttachments;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionCapabilities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionDataMaps;
import dev.execant.torsion.registry.TorsionEffects;
import dev.execant.torsion.registry.TorsionEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionMenus;
import dev.execant.torsion.registry.TorsionRecipes;
import dev.execant.torsion.registry.TorsionSounds;
import dev.execant.torsion.registry.TorsionTabs;
import dev.execant.torsion.transmission.GearboxBlock;
import dev.execant.torsion.transmission.PortalShafts;
import dev.execant.torsion.world.ChunkLoaderBlockEntity;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;

@Mod(Torsion.MODID)
public final class Torsion {
    public static final String MODID = "torsion";

    public Torsion(IEventBus bus) {
        TorsionComponents.COMPONENTS.register(bus);
        TorsionFluids.TYPES.register(bus);
        TorsionFluids.FLUIDS.register(bus);
        TorsionBlocks.BLOCKS.register(bus);
        TorsionItems.ITEMS.register(bus);
        TorsionBlockEntities.BLOCK_ENTITIES.register(bus);
        TorsionEntities.ENTITIES.register(bus);
        TorsionEffects.EFFECTS.register(bus);
        TorsionSounds.SOUNDS.register(bus);
        TorsionAttachments.ATTACHMENTS.register(bus);
        TorsionMenus.MENUS.register(bus);
        TorsionRecipes.TYPES.register(bus);
        TorsionRecipes.SERIALIZERS.register(bus);
        TorsionRecipes.BOOK_CATEGORIES.register(bus);
        TorsionTabs.TABS.register(bus);
        bus.addListener(TorsionComponents::tooltips);
        bus.addListener(SetValuePayload::register);
        bus.addListener(CameraViewPayload::register);
        bus.addListener(PortalShafts::register);
        bus.addListener(TorsionCapabilities::register);
        bus.addListener(TorsionDataMaps::register);
        bus.addListener(ChunkLoaderBlockEntity::register);
        NeoForge.EVENT_BUS.addListener(GearboxBlock::onRightClick);
        NeoForge.EVENT_BUS.addListener(MachineEnchantments::rightClick);
        NeoForge.EVENT_BUS.addListener(BreakOverride::onBreak);
        NeoForge.EVENT_BUS.addListener(BedrockArmourItem::onIncomingDamage);
        NeoForge.EVENT_BUS.addListener(BedrockArmourItem::onEnderManAnger);
        NeoForge.EVENT_BUS.addListener(NightSight::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(SpringBootsItem::onEquipmentChange);
        NeoForge.EVENT_BUS.addListener(GatlingRound::dropRounds);
        NeoForge.EVENT_BUS.addListener(FrozenEffect::keep);
        NeoForge.EVENT_BUS.addListener(FrozenEffect::stay);
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }
}
