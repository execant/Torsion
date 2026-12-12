/*
 * Tells a client to look through a CCTV camera
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.network;

import dev.execant.torsion.Torsion;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public record CameraViewPayload(BlockPos camera) implements CustomPacketPayload {
    public static final Type<CameraViewPayload> TYPE = new Type<>(Torsion.id("camera_view"));
    public static final StreamCodec<ByteBuf, CameraViewPayload> STREAM_CODEC =
            BlockPos.STREAM_CODEC.map(CameraViewPayload::new, CameraViewPayload::camera);

    @Override
    public Type<CameraViewPayload> type() {
        return TYPE;
    }

    /* The client registers what to do with it */
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, STREAM_CODEC);
    }
}
