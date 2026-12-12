/*
 * Data maps Torsion reads: per-item and per-mob values that data packs
 * can change
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.world.Bait;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public final class TorsionDataMaps {
    /** Sludge the fermenter makes from one of a plant. */
    public static final DataMapType<Item, Integer> SLUDGE = DataMapType
            .builder(Torsion.id("sludge"), Registries.ITEM, ExtraCodecs.POSITIVE_INT)
            .synced(ExtraCodecs.POSITIVE_INT, false)
            .build();

    /** How much lubricant a seed presses into, as a share of a canola seed's. */
    public static final DataMapType<Item, Float> SEED_OIL = DataMapType
            .builder(Torsion.id("seed_oil"), Registries.ITEM, ExtraCodecs.POSITIVE_FLOAT)
            .synced(ExtraCodecs.POSITIVE_FLOAT, false)
            .build();

    /** Compost the composter makes from one of an item. */
    public static final DataMapType<Item, Integer> COMPOST = DataMapType
            .builder(Torsion.id("compost"), Registries.ITEM, ExtraCodecs.POSITIVE_INT)
            .synced(ExtraCodecs.POSITIVE_INT, false)
            .build();

    /** What lures a kind of mob to the bait box and what drives it off. */
    public static final DataMapType<EntityType<?>, Bait> BAIT = DataMapType
            .builder(Torsion.id("bait"), Registries.ENTITY_TYPE, Bait.CODEC)
            .build();

    private TorsionDataMaps() {
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(SLUDGE);
        event.register(SEED_OIL);
        event.register(COMPOST);
        event.register(BAIT);
    }
}
