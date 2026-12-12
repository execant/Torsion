/*
 * Fuel tank: a can of ethanol or jet fuel, filled at the filling station,
 * that pours into a machine's tank or, empty, draws fuel back out of one;
 * used in the air, it refuels a jetpack
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import dev.execant.torsion.gear.Jetpack;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class FuelTankItem extends Item implements FuelHolder {
    public static final int CAPACITY = 16000;

    public FuelTankItem(Properties p) {
        super(p.stacksTo(1));
    }

    @Override
    public int capacity() {
        return CAPACITY;
    }

    @Override
    public boolean accepts(Fluid fluid) {
        return FuelHolder.burns(fluid);
    }

    /* Used in the air, it tops up the first jetpack its holder carries or wears that takes its fuel */
    @Override
    public InteractionResult use(Level level, Player p, InteractionHand hand) {
        ItemStack can = p.getItemInHand(hand);
        FluidStack held = FuelHolder.fuel(can);
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && !held.isEmpty(); i++) {
            ItemStack pack = inv.getItem(i);
            if (pack.getItem() instanceof Jetpack && FuelHolder.takes(pack, held.getFluid())) {
                if (!level.isClientSide()) {
                    FuelHolder.drain(can, FuelHolder.fill(pack, held.getFluid(), held.getAmount()));
                }
                return InteractionResult.SUCCESS;
            }
        }
        return InteractionResult.PASS;
    }

    /* Engines take fuel on one side only, so the can tries the face it is used on and then the rest */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        List<ResourceHandler<FluidResource>> tanks = new ArrayList<>();
        for (Direction d : Stream.concat(Stream.of(ctx.getClickedFace()), Arrays.stream(Direction.values()))
                .distinct().toList()) {
            ResourceHandler<FluidResource> t = ctx.getLevel().getCapability(Capabilities.Fluid.BLOCK,
                    ctx.getClickedPos(), d);
            if (t != null) {
                tanks.add(t);
            }
        }
        if (tanks.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!ctx.getLevel().isClientSide()) {
            ItemStack stack = ctx.getItemInHand();
            for (ResourceHandler<FluidResource> t : tanks) {
                if (FuelHolder.fuel(stack).isEmpty() ? draw(stack, t) : pour(stack, t)) {
                    break;
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static boolean pour(ItemStack stack, ResourceHandler<FluidResource> tank) {
        FluidStack held = FuelHolder.fuel(stack);
        try (Transaction tx = Transaction.openRoot()) {
            int n = tank.insert(FluidResource.of(held.getFluid()), held.getAmount(), tx);
            if (n > 0) {
                tx.commit();
                FuelHolder.drain(stack, n);
            }
            return n > 0;
        }
    }

    private boolean draw(ItemStack stack, ResourceHandler<FluidResource> tank) {
        for (int i = 0; i < tank.size(); i++) {
            FluidResource r = tank.getResource(i);
            if (r.isEmpty() || !accepts(r.getFluid())) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int n = tank.extract(r, CAPACITY, tx);
                if (n > 0) {
                    tx.commit();
                    FuelHolder.set(stack, r.getFluid(), n);
                    return true;
                }
            }
        }
        return false;
    }
}
