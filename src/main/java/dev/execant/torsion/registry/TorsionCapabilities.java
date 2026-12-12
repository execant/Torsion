/*
 * Capabilities Torsion's block entities offer to other mods and to pipes
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.function.Supplier;

import dev.execant.torsion.convert.DynamoBlockEntity;
import dev.execant.torsion.convert.MagnetostaticEngineBlockEntity;
import dev.execant.torsion.piping.FluidPort;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class TorsionCapabilities {
    private TorsionCapabilities() {
    }

    private static <T extends BlockEntity & FluidPort> void port(RegisterCapabilitiesEvent event,
            Supplier<BlockEntityType<T>> type) {
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, type.get(), FluidPort::handler);
    }

    public static void register(RegisterCapabilitiesEvent event) {
        port(event, TorsionBlockEntities.STEAM_ENGINE);
        port(event, TorsionBlockEntities.GAS_ENGINE);
        port(event, TorsionBlockEntities.PERFORMANCE_ENGINE);
        port(event, TorsionBlockEntities.HYDRO_ENGINE);
        port(event, TorsionBlockEntities.MICROTURBINE);
        port(event, TorsionBlockEntities.FLAME_TURRET);
        port(event, TorsionBlockEntities.GAS_TURBINE);
        port(event, TorsionBlockEntities.GEARBOX);
        port(event, TorsionBlockEntities.CVT);
        port(event, TorsionBlockEntities.HIGH_RATIO_GEARBOX);
        port(event, TorsionBlockEntities.BUS_CONTROLLER);
        port(event, TorsionBlockEntities.FRACTIONATOR);
        port(event, TorsionBlockEntities.FERMENTER);
        port(event, TorsionBlockEntities.GRINDER);
        port(event, TorsionBlockEntities.ENGINE_CONTROL_UNIT);
        port(event, TorsionBlockEntities.SOLAR_TOWER);
        port(event, TorsionBlockEntities.EXTRACTOR);
        port(event, TorsionBlockEntities.PULSE_JET_FURNACE);
        port(event, TorsionBlockEntities.CENTRIFUGE);
        port(event, TorsionBlockEntities.OBSIDIAN_MAKER);
        port(event, TorsionBlockEntities.ROCK_MELTER);
        port(event, TorsionBlockEntities.CRYSTALLIZER);
        port(event, TorsionBlockEntities.DRYING_BED);
        port(event, TorsionBlockEntities.BUCKET_FILLER);
        port(event, TorsionBlockEntities.FILLING_STATION);
        port(event, TorsionBlockEntities.SPILLER);
        port(event, TorsionBlockEntities.SPILLWAY);
        port(event, TorsionBlockEntities.GRINDSTONE);
        port(event, TorsionBlockEntities.REFRIGERATOR);
        port(event, TorsionBlockEntities.AGGREGATOR);
        port(event, TorsionBlockEntities.WETTER);
        port(event, TorsionBlockEntities.BIG_FURNACE);
        port(event, TorsionBlockEntities.PUMP);
        port(event, TorsionBlockEntities.RESERVOIR);
        port(event, TorsionBlockEntities.SPRINKLER);
        port(event, TorsionBlockEntities.LAWN_SPRINKLER);
        port(event, TorsionBlockEntities.HYDRATOR);
        port(event, TorsionBlockEntities.FERTILIZER);
        port(event, TorsionBlockEntities.DEFOLIATOR);
        port(event, TorsionBlockEntities.TERRAFORMER);
        port(event, TorsionBlockEntities.MAGNETOSTATIC_ENGINE);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, TorsionBlockEntities.MAGNETOSTATIC_ENGINE.get(),
                MagnetostaticEngineBlockEntity::energy);
        event.registerBlockEntity(Capabilities.Energy.BLOCK, TorsionBlockEntities.DYNAMO.get(),
                DynamoBlockEntity::energy);
    }
}
