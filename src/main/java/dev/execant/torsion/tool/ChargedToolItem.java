/*
 * Spring-charged tools: each use takes kJ from the spring wound into
 * them, and they warn as it runs down
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import java.util.List;
import java.util.function.Predicate;

import dev.execant.torsion.item.ChargeableItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class ChargedToolItem extends ChargeableItem {
    protected ChargedToolItem(Properties p) {
        super(p);
    }

    /** Runs the tool once for {@code player}; false if it did nothing, and took no charge. */
    protected abstract boolean fire(ServerLevel level, Player player, ItemStack stack);

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level instanceof ServerLevel server && ready(stack, player)) {
            fire(server, player, stack);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * The entities {@code wanted} finds nearest along the holder's gaze, in half-block steps out to
     * {@code reach}, that the holder can see.
     */
    protected static <T extends Entity> List<T> nearestInSight(ServerLevel level, Player player, double reach,
            Class<T> type, Predicate<? super T> wanted) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        for (double d = 1; d <= reach; d += 0.5) {
            List<T> found = level.getEntitiesOfClass(type, AABB.ofSize(eye.add(look.scale(d)), 1, 1, 1),
                    e -> e != player && !e.isSpectator() && wanted.test(e) && player.hasLineOfSight(e));
            if (!found.isEmpty()) {
                return found;
            }
        }
        return List.of();
    }
}
