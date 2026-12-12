/*
 * Enchantments a machine takes from enchanted books used on it, kept on
 * its item when it is broken
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import java.util.Set;

import dev.execant.torsion.power.DriveBlockEntity;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class MachineEnchantments {
    public static final String KEY = "enchantments";
    private static final double EFFICIENCY = 1.3;

    private final Set<ResourceKey<Enchantment>> takes;
    private ItemEnchantments held = ItemEnchantments.EMPTY;

    public MachineEnchantments(Set<ResourceKey<Enchantment>> takes) {
        this.takes = takes;
    }

    private boolean takes(Holder<Enchantment> e) {
        return takes.stream().anyMatch(e::is);
    }

    /** Raises each enchantment it takes to the book's level where the book's is higher; true if any rose. */
    public boolean enchant(ItemStack book) {
        ItemEnchantments.Mutable next = new ItemEnchantments.Mutable(held);
        boolean rose = false;
        for (Object2IntMap.Entry<Holder<Enchantment>> e
                : book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).entrySet()) {
            if (takes(e.getKey()) && e.getIntValue() > next.getLevel(e.getKey())) {
                next.set(e.getKey(), e.getIntValue());
                rose = true;
            }
        }
        held = next.toImmutable();
        return rose;
    }

    public int level(ResourceKey<Enchantment> key) {
        for (Object2IntMap.Entry<Holder<Enchantment>> e : held.entrySet()) {
            if (e.getKey().is(key)) {
                return e.getIntValue();
            }
        }
        return 0;
    }

    /** {@code stack} enchanted as this is, to stand for it where the game asks for a tool. */
    public ItemStack onto(ItemStack stack) {
        stack.set(DataComponents.ENCHANTMENTS, held);
        return stack;
    }

    /** How much faster Efficiency on it makes its work: 1.3 to the power of its level. */
    public double efficiency() {
        return Math.pow(EFFICIENCY, level(Enchantments.EFFICIENCY));
    }

    public void save(ValueOutput out) {
        if (!held.isEmpty()) {
            out.store(KEY, ItemEnchantments.CODEC, held);
        }
    }

    public void load(ValueInput in) {
        held = in.read(KEY, ItemEnchantments.CODEC).orElse(ItemEnchantments.EMPTY);
    }

    public void collect(DataComponentMap.Builder components) {
        if (!held.isEmpty()) {
            components.set(DataComponents.ENCHANTMENTS, held);
        }
    }

    public void apply(DataComponentGetter components) {
        held = components.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
    }

    /**
     * An enchanted book used on a machine that takes enchantments: spent on it, save in creative, if it raises
     * any. True if the machine takes books, whether or not this one raised anything.
     */
    public static boolean useBook(Level level, BlockPos pos, Player p, ItemStack book) {
        if (!book.is(Items.ENCHANTED_BOOK) || !(level.getBlockEntity(pos) instanceof DriveBlockEntity be)
                || be.enchantments() == null) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        MachineEnchantments e = be.enchantments();
        if (!e.enchant(book)) {
            p.sendOverlayMessage(Component.translatable("message.torsion.machine_enchanted.none"));
            return true;
        }
        book.consume(1, p);
        be.setChanged();
        p.sendOverlayMessage(Component.translatable("message.torsion.machine_enchanted",
                level.getBlockState(pos).getBlock().getName(), e.describe()));
        level.playSound(null, pos, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 1, 1);
        return true;
    }

    public static void rightClick(PlayerInteractEvent.RightClickBlock event) {
        if (useBook(event.getLevel(), event.getPos(), event.getEntity(), event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    /* Its enchantments by name and level, comma between */
    private Component describe() {
        MutableComponent out = Component.empty();
        for (Object2IntMap.Entry<Holder<Enchantment>> e : held.entrySet()) {
            if (!out.getSiblings().isEmpty()) {
                out.append(", ");
            }
            out.append(Enchantment.getFullname(e.getKey(), e.getIntValue()));
        }
        return out;
    }
}
