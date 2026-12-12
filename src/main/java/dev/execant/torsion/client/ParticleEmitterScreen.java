/*
 * Particle emitter screen: a button for each particle, one for the
 * redstone switch, and the coil slot
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import dev.execant.torsion.decor.ParticleEmitterBlockEntity;
import dev.execant.torsion.decor.ParticleEmitterMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ParticleEmitterScreen extends MachineScreen<ParticleEmitterMenu> {
    /* One for each of ParticleEmitterBlockEntity.PARTICLES, in order */
    private static final List<Item> ICONS = List.of(Items.CAMPFIRE, Items.COAL, Items.BLAZE_POWDER, Items.POPPY,
            Items.NOTE_BLOCK, Items.OBSIDIAN, Items.BOOK, Items.GUNPOWDER, Items.LAVA_BUCKET, Items.WATER_BUCKET,
            Items.ARROW, Items.ENCHANTED_BOOK, Items.EMERALD, Items.IRON_SWORD, Items.TNT, Items.FIREWORK_ROCKET,
            Items.SNOWBALL, Items.GLASS_BOTTLE);

    public ParticleEmitterScreen(ParticleEmitterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, ParticleEmitterMenu.HEIGHT);
        for (int i = 0; i < ParticleEmitterBlockEntity.PARTICLES.size(); i++) {
            int type = i;
            String name = BuiltInRegistries.PARTICLE_TYPE.getKey(ParticleEmitterBlockEntity.PARTICLES.get(i))
                    .getPath();
            addToggle(new Toggle(8 + i % 9 * 18, 18 + i / 9 * 18, i, new ItemStack(ICONS.get(i)),
                    () -> menu.type() == type, () -> Component.translatable("gui.torsion.particle." + name)));
        }
        addToggle(new Toggle(8, 62, ParticleEmitterBlockEntity.REDSTONE, new ItemStack(Items.REDSTONE),
                menu::redstone, () -> Component.translatable(menu.redstone() ? "gui.torsion.particle_emitter.signal"
                        : "gui.torsion.particle_emitter.always")));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
    }
}
