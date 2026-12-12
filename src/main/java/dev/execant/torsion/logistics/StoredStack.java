/*
 * One stack kept in a broken storage block's item, with the slot it
 * came from
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStackTemplate;

public record StoredStack(int slot, ItemStackTemplate stack) {
    public static final Codec<StoredStack> CODEC = RecordCodecBuilder.create(i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("slot").forGetter(StoredStack::slot),
            ItemStackTemplate.MAP_CODEC.forGetter(StoredStack::stack)).apply(i, StoredStack::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, StoredStack> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StoredStack::slot,
            ItemStackTemplate.STREAM_CODEC, StoredStack::stack,
            StoredStack::new);
    public static final Codec<List<StoredStack>> LIST_CODEC = CODEC.listOf();
    public static final StreamCodec<RegistryFriendlyByteBuf, List<StoredStack>> LIST_STREAM_CODEC =
            STREAM_CODEC.apply(ByteBufCodecs.list());
}
