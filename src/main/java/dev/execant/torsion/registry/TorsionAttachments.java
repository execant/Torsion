/*
 * Data attachment registrations
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.registry;

import java.util.function.Supplier;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.defence.RailgunWear;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class TorsionAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Torsion.MODID);

    /** Hits railgun rounds have left on blocks in a chunk. */
    public static final Supplier<AttachmentType<RailgunWear>> RAILGUN_WEAR = ATTACHMENTS.register("railgun_wear",
            () -> AttachmentType.builder(() -> new RailgunWear())
                    .serialize(RailgunWear.CODEC, w -> !w.isEmpty()).build());

    private TorsionAttachments() {
    }
}
