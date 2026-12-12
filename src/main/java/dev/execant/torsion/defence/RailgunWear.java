/*
 * Hits railgun rounds have left on blocks that take more than one to
 * break, kept with the chunk. A mark is dropped once its block is gone
 * or another has taken its place.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import dev.execant.torsion.registry.TorsionAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;

public final class RailgunWear {
    private record Mark(BlockPos pos, Block block, int hits) {
        static final Codec<Mark> CODEC = RecordCodecBuilder.create(i -> i.group(
                BlockPos.CODEC.fieldOf("pos").forGetter(Mark::pos),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").forGetter(Mark::block),
                Codec.INT.fieldOf("hits").forGetter(Mark::hits)).apply(i, Mark::new));
    }

    public static final MapCodec<RailgunWear> CODEC = Mark.CODEC.listOf().fieldOf("marks")
            .xmap(RailgunWear::new, w -> w.marks);

    private final List<Mark> marks;

    public RailgunWear() {
        this(List.of());
    }

    private RailgunWear(List<Mark> marks) {
        this.marks = new ArrayList<>(marks);
    }

    public boolean isEmpty() {
        return marks.isEmpty();
    }

    /** Hits the block at {@code pos} had taken before this one, which is counted. */
    static int hit(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        RailgunWear wear = chunk.getData(TorsionAttachments.RAILGUN_WEAR);
        Block block = level.getBlockState(pos).getBlock();
        int before = 0;
        for (int i = 0; i < wear.marks.size(); i++) {
            Mark m = wear.marks.get(i);
            if (m.pos.equals(pos)) {
                wear.marks.remove(i);
                before = m.block == block ? m.hits : 0;
                break;
            }
        }
        wear.marks.add(new Mark(pos.immutable(), block, before + 1));
        wear.marks.removeIf(m -> level.getBlockState(m.pos).getBlock() != m.block);
        chunk.markUnsaved();
        return before;
    }
}
