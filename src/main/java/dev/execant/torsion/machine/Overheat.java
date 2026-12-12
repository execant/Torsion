/*
 * An engine pushed past its temperature limit
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

public final class Overheat {
    private Overheat() {
    }

    /** Takes the engine out with a blast of {@code power}, scattering up to {@code scrap} pieces. */
    public static void blowUp(ServerLevel level, BlockPos pos, float power, boolean fire, int scrap) {
        /* Gone before the blast, or the explosion would drop it whole */
        level.removeBlock(pos, false);
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, power, fire,
                Level.ExplosionInteraction.BLOCK);
        int n = level.getRandom().nextInt(scrap + 1);
        for (int i = 0; i < n; i++) {
            Block.popResource(level, pos, new ItemStack(TorsionItems.SCRAP.get()));
        }
    }
}
