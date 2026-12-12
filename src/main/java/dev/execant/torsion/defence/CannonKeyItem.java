/*
 * Cannon key: bound to the first player to carry it. Its owner opens the
 * list of players their turrets spare with it; anyone else holding it
 * is spared by its owner's turret it is used on, and gives the key up.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.jspecify.annotations.Nullable;

public final class CannonKeyItem extends Item {
    public CannonKeyItem(Properties p) {
        super(p.stacksTo(1));
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (owner instanceof Player p && !stack.has(TorsionComponents.KEY_OWNER.get())) {
            stack.set(TorsionComponents.KEY_OWNER.get(), new NameAndId(p.getGameProfile()));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel().getBlockEntity(ctx.getClickedPos()) instanceof TurretBlockEntity t)
                || ctx.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        if (!(ctx.getPlayer() instanceof ServerPlayer p)) {
            return InteractionResult.SUCCESS;
        }
        if (t.placedBy(p)) {
            t.openSpared(p);
            return InteractionResult.SUCCESS;
        }
        NameAndId owner = ctx.getItemInHand().get(TorsionComponents.KEY_OWNER.get());
        if (owner == null || !t.placedBy(owner.id())) {
            p.sendOverlayMessage(Component.translatable("message.torsion.cannon_key.not_theirs",
                    owner == null ? "?" : owner.name()));
            return InteractionResult.FAIL;
        }
        if (t.spares(p)) {
            p.sendOverlayMessage(Component.translatable("message.torsion.cannon_key.already", p.getName()));
            return InteractionResult.FAIL;
        }
        t.spare(new NameAndId(p.getGameProfile()));
        p.sendOverlayMessage(Component.translatable("message.torsion.cannon_key.spared", p.getName()));
        ctx.getItemInHand().consume(1, p);
        return InteractionResult.SUCCESS;
    }
}
