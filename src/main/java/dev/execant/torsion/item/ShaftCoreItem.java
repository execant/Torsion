/*
 * Shaft core: magnetized, it stirs a current in AC engines its carrier
 * passes, turning them a little without any redstone
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.engine.AcEngineBlockEntity;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class ShaftCoreItem extends Item {
    /* How far, along each axis, an engine feels it */
    private static final int REACH = 6;

    public ShaftCoreItem(Properties props) {
        super(props);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        int field = MagnetizerBlockEntity.magnetization(stack);
        if (field <= 0) {
            return;
        }
        BlockPos at = owner.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-REACH, -REACH, -REACH),
                at.offset(REACH, REACH, REACH))) {
            if (level.getBlockEntity(pos) instanceof AcEngineBlockEntity engine) {
                engine.induce(field, Vec3.atCenterOf(pos).distanceTo(Vec3.atLowerCornerOf(at)));
            }
        }
    }
}
