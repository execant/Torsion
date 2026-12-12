/*
 * Spawner item: a monster spawner taken whole, its creature with it,
 * which sets down again where it is used
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.EventHooks;
import org.jspecify.annotations.Nullable;

public final class SpawnerItem extends Item {
    /* Blocks out from the spawner its creatures may appear, as a vanilla spawner places them */
    private static final int RANGE = 4;

    public SpawnerItem(Properties props) {
        super(props);
    }

    public static ItemStack of(@Nullable EntityType<?> mob) {
        ItemStack stack = new ItemStack(TorsionItems.SPAWNER.get());
        if (mob != null) {
            stack.set(TorsionComponents.SPAWNER_MOB.get(), mob);
        }
        return stack;
    }

    /** The creature of the spawner at {@code pos}, or null if it has none. */
    public static @Nullable EntityType<?> mob(ServerLevel level, BlockPos pos, SpawnerBlockEntity be) {
        Entity e = be.getSpawner().getOrCreateDisplayEntity(level, pos);
        return e == null ? null : e.getType();
    }

    /**
     * Sets up to {@code n} of {@code mob} loose round {@code pos}, where they fit, as a spawner does
     * but heedless of light and of how many are about.
     */
    public static void release(ServerLevel level, BlockPos pos, EntityType<?> mob, int n) {
        RandomSource r = level.getRandom();
        for (int i = 0; i < n; i++) {
            double x = pos.getX() + 0.5 + (r.nextDouble() - r.nextDouble()) * RANGE;
            double y = pos.getY() + r.nextInt(3) - 1;
            double z = pos.getZ() + 0.5 + (r.nextDouble() - r.nextDouble()) * RANGE;
            if (!level.noCollision(mob.getSpawnAABB(x, y, z))) {
                continue;
            }
            Entity e = mob.create(level, EntitySpawnReason.SPAWNER);
            if (e == null) {
                return;
            }
            e.snapTo(x, y, z, r.nextFloat() * 360, 0);
            if (e instanceof Mob m) {
                EventHooks.finalizeMobSpawn(m, level, level.getCurrentDifficultyAt(e.blockPosition()),
                        EntitySpawnReason.SPAWNER, null);
            }
            level.addFreshEntityWithPassengers(e);
        }
        level.levelEvent(LevelEvent.PARTICLES_MOBBLOCK_SPAWN, pos, 0);
    }

    @Override
    public Component getName(ItemStack stack) {
        EntityType<?> mob = stack.get(TorsionComponents.SPAWNER_MOB.get());
        return mob == null ? super.getName(stack)
                : Component.translatable("item.torsion.spawner.mob", mob.getDescription());
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockPlaceContext place = new BlockPlaceContext(ctx);
        Level level = ctx.getLevel();
        BlockPos pos = place.getClickedPos();
        BlockState state = Blocks.SPAWNER.defaultBlockState();
        if (!place.canPlace() || !level.isUnobstructed(state, pos, ctx.getPlayer() == null ? CollisionContext.empty()
                : CollisionContext.placementContext(ctx.getPlayer()))) {
            return InteractionResult.FAIL;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        level.setBlockAndUpdate(pos, state);
        EntityType<?> mob = ctx.getItemInHand().get(TorsionComponents.SPAWNER_MOB.get());
        if (mob != null && level.getBlockEntity(pos) instanceof SpawnerBlockEntity be) {
            be.setEntityId(mob, level.getRandom());
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
        SoundType sound = state.getSoundType(level, pos, ctx.getPlayer());
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2,
                sound.getPitch() * 0.8F);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(ctx.getPlayer(), state));
        ctx.getItemInHand().consume(1, ctx.getPlayer());
        return InteractionResult.SUCCESS_SERVER;
    }
}
