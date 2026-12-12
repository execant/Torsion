/*
 * Entity type registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.defence.FlakShot;
import dev.execant.torsion.defence.FlameShot;
import dev.execant.torsion.defence.FreezeShot;
import dev.execant.torsion.defence.GatlingRound;
import dev.execant.torsion.defence.RailgunShot;
import dev.execant.torsion.engine.EthanolMinecart;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TorsionEntities {
    public static final DeferredRegister.Entities ENTITIES = DeferredRegister.createEntities(Torsion.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<GatlingRound>> GATLING_ROUND =
            ENTITIES.registerEntityType("gatling_round", GatlingRound::new, MobCategory.MISC,
                    b -> b.noLootTable().sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<FreezeShot>> FREEZE_SHOT =
            ENTITIES.registerEntityType("freeze_shot", FreezeShot::new, MobCategory.MISC,
                    b -> b.noLootTable().sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<FlakShot>> FLAK_SHOT =
            ENTITIES.registerEntityType("flak_shot", FlakShot::new, MobCategory.MISC,
                    b -> b.noLootTable().sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<RailgunShot>> RAILGUN_SHOT =
            ENTITIES.registerEntityType("railgun_shot", RailgunShot::new, MobCategory.MISC,
                    b -> b.noLootTable().sized(0.2F, 0.2F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<FlameShot>> FLAME_SHOT =
            ENTITIES.registerEntityType("flame_shot", FlameShot::new, MobCategory.MISC,
                    b -> b.noLootTable().sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(2));
    public static final DeferredHolder<EntityType<?>, EntityType<EthanolMinecart>> ETHANOL_MINECART =
            ENTITIES.registerEntityType("ethanol_minecart", EthanolMinecart::new, MobCategory.MISC,
                    b -> b.noLootTable().sized(0.98F, 0.7F).passengerAttachments(0.1875F).clientTrackingRange(8));

    private TorsionEntities() {
    }
}
