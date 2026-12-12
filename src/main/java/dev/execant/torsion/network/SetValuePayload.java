/*
 * A number typed into a machine screen, sent to the server
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.network;

import dev.execant.torsion.Torsion;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetValuePayload(int containerId, int index, int value) implements CustomPacketPayload {
    public static final Type<SetValuePayload> TYPE = new Type<>(Torsion.id("set_value"));
    public static final StreamCodec<ByteBuf, SetValuePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SetValuePayload::containerId,
            ByteBufCodecs.VAR_INT, SetValuePayload::index,
            ByteBufCodecs.VAR_INT, SetValuePayload::value,
            SetValuePayload::new);

    @Override
    public Type<SetValuePayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, STREAM_CODEC, SetValuePayload::handle);
    }

    /* Only the menu the player has open, and only while it is still valid */
    private static void handle(SetValuePayload p, IPayloadContext ctx) {
        Player player = ctx.player();
        if (player.containerMenu.containerId == p.containerId
                && player.containerMenu instanceof ValueMenu menu && player.containerMenu.stillValid(player)) {
            menu.setValue(p.index, p.value);
        }
    }
}
