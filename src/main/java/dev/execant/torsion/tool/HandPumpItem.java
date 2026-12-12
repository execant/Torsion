/*
 * Hand pump: a spring-driven pump with a reservoir's tank. Draining, it
 * takes up the liquid source looked at within 5 blocks for a kJ, and
 * with Aqua Affinity every source of that liquid within 2 blocks of it;
 * placing, it sets a source down against the face it is used on, also
 * for a kJ. Used on a tank, it pours into it while draining and draws
 * out of it while placing, for no charge. Crouching switches the two.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.piping.ReservoirBlockEntity;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class HandPumpItem extends ChargeableItem {
    public static final int CAPACITY = ReservoirBlockEntity.CAPACITY;
    public static final double REACH = 5;
    static final int SOURCE = 1000;
    static final int AQUA_REACH = 2;

    public HandPumpItem(Properties p) {
        super(p);
    }

    public static boolean placing(ItemStack stack) {
        return stack.has(TorsionComponents.PUMP_PLACES);
    }

    public static FluidStack held(ItemStack stack) {
        return stack.getOrDefault(TorsionComponents.STORED_FLUID, SimpleFluidContent.EMPTY).copy();
    }

    private static void hold(ItemStack stack, Fluid fluid, int amount) {
        if (amount > 0) {
            stack.set(TorsionComponents.STORED_FLUID, SimpleFluidContent.copyOf(new FluidStack(fluid, amount)));
        } else {
            stack.remove(TorsionComponents.STORED_FLUID);
        }
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSecondaryUseActive()) {
            if (!level.isClientSide()) {
                if (placing(stack)) {
                    stack.remove(TorsionComponents.PUMP_PLACES);
                } else {
                    stack.set(TorsionComponents.PUMP_PLACES, Unit.INSTANCE);
                }
                player.sendOverlayMessage(mode(stack));
            }
            return InteractionResult.SUCCESS;
        }
        if (placing(stack)) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && ready(stack, player)) {
            drain(server, player, stack);
        }
        return InteractionResult.SUCCESS;
    }

    public static Component mode(ItemStack stack) {
        return Component.translatable(placing(stack) ? "message.torsion.hand_pump.place"
                : "message.torsion.hand_pump.drain");
    }

    private static void drain(ServerLevel level, Player player, ItemStack stack) {
        HitResult hit = player.pick(REACH, 1, true);
        if (!(hit instanceof BlockHitResult b) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos at = b.getBlockPos();
        Fluid f = source(level, at);
        FluidStack held = held(stack);
        if (f == null || !held.isEmpty() && !held.getFluid().isSame(f) || held.getAmount() >= CAPACITY) {
            return;
        }
        take(level, at, stack, f);
        if (aquaAffinity(level, stack)) {
            for (BlockPos p : BlockPos.betweenClosed(at.offset(-AQUA_REACH, -AQUA_REACH, -AQUA_REACH),
                    at.offset(AQUA_REACH, AQUA_REACH, AQUA_REACH))) {
                if (held(stack).getAmount() >= CAPACITY || TensionCoilItem.charge(stack) <= 0) {
                    break;
                }
                if (f.isSame(source(level, p))) {
                    take(level, p.immutable(), stack, f);
                }
            }
        }
        level.playSound(null, at, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 1, 1);
    }

    /* The liquid whose source block stands at {@code p}, if one does */
    private static @Nullable Fluid source(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        FluidState f = s.getFluidState();
        return s.getBlock() instanceof LiquidBlock && f.isSource() ? f.getType() : null;
    }

    private static void take(ServerLevel level, BlockPos p, ItemStack stack, Fluid f) {
        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
        hold(stack, f, held(stack).getAmount() + SOURCE);
        drain(stack, 1);
    }

    private static boolean aquaAffinity(Level level, ItemStack stack) {
        Holder<Enchantment> e = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.AQUA_AFFINITY);
        return stack.getEnchantmentLevel(e) > 0;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();
        List<ResourceHandler<FluidResource>> tanks = tanks(level, ctx.getClickedPos(), ctx.getClickedFace());
        if (!tanks.isEmpty()) {
            if (!level.isClientSide()) {
                for (ResourceHandler<FluidResource> t : tanks) {
                    if (placing(stack) ? draw(stack, t) : pour(stack, t)) {
                        break;
                    }
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (!placing(stack) || ctx.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && ready(stack, ctx.getPlayer())) {
            place(server, ctx.getClickedPos().relative(ctx.getClickedFace()), stack);
        }
        return InteractionResult.SUCCESS;
    }

    /* A machine may trade liquid on some faces only, so the face used comes first and then the rest */
    private static List<ResourceHandler<FluidResource>> tanks(Level level, BlockPos pos, Direction face) {
        List<ResourceHandler<FluidResource>> tanks = new ArrayList<>();
        for (Direction d : Stream.concat(Stream.of(face), Arrays.stream(Direction.values())).distinct().toList()) {
            ResourceHandler<FluidResource> t = level.getCapability(Capabilities.Fluid.BLOCK, pos, d);
            if (t != null) {
                tanks.add(t);
            }
        }
        return tanks;
    }

    /* Out of the tank, as much as the pump has room for of the liquid it holds, or of any if empty */
    private static boolean draw(ItemStack stack, ResourceHandler<FluidResource> tank) {
        FluidStack held = held(stack);
        for (int i = 0; i < tank.size(); i++) {
            FluidResource r = tank.getResource(i);
            if (r.isEmpty() || !held.isEmpty() && !held.getFluid().isSame(r.getFluid())) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int n = tank.extract(r, CAPACITY - held.getAmount(), tx);
                if (n > 0) {
                    tx.commit();
                    hold(stack, r.getFluid(), held.getAmount() + n);
                    return true;
                }
            }
        }
        return false;
    }

    /* Into the tank, true once the pump is empty */
    private static boolean pour(ItemStack stack, ResourceHandler<FluidResource> tank) {
        FluidStack held = held(stack);
        if (held.isEmpty()) {
            return true;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int n = tank.insert(FluidResource.of(held.getFluid()), held.getAmount(), tx);
            tx.commit();
            hold(stack, held.getFluid(), held.getAmount() - n);
            return n == held.getAmount();
        }
    }

    /* A source where there is air or a flow of the same liquid */
    private static void place(ServerLevel level, BlockPos p, ItemStack stack) {
        FluidStack held = held(stack);
        if (held.getAmount() < SOURCE) {
            return;
        }
        BlockState s = level.getBlockState(p);
        BlockState liquid = held.getFluid().defaultFluidState().createLegacyBlock();
        boolean flow = s.getBlock() == liquid.getBlock() && !s.getFluidState().isSource();
        if (!(liquid.getBlock() instanceof LiquidBlock) || !s.isAir() && !flow) {
            return;
        }
        level.setBlockAndUpdate(p, liquid);
        hold(stack, held.getFluid(), held.getAmount() - SOURCE);
        drain(stack, 1);
        level.playSound(null, p, SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 1, 1);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.AQUA_AFFINITY);
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return supportsEnchantment(stack, enchantment);
    }
}
