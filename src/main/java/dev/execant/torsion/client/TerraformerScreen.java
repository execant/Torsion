/*
 * Terraformer screen: a button for every biome it knows, those it can
 * make from the biome under it lit, what the chosen change costs, and
 * its seed stock
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.world.TerraformerMenu;
import dev.execant.torsion.world.Terraforms;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;

public final class TerraformerScreen extends MachineScreen<TerraformerMenu> {
    private static final int TOP = 18;
    private static final int LINE = 58;
    private static final int NEEDS = 67;
    /* One for each of Terraforms.BIOMES, in order */
    private static final List<Item> ICONS = List.of(Items.SAND, Items.ACACIA_SAPLING, Items.SHORT_GRASS,
            Items.OAK_SAPLING, Items.JUNGLE_SAPLING, Items.LILY_PAD, Items.WATER_BUCKET, Items.ICE, Items.STONE,
            Items.SNOW_BLOCK, Items.RED_MUSHROOM, Items.SPRUCE_SAPLING, Items.SNOWBALL, Items.DARK_OAK_SAPLING,
            Items.BIRCH_SAPLING, Items.PODZOL, Items.RED_SAND, Items.PRISMARINE_SHARD);

    public TerraformerScreen(TerraformerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, TerraformerMenu.HEIGHT);
        for (int i = 0; i < Terraforms.BIOMES.size(); i++) {
            ResourceKey<Biome> b = Terraforms.BIOMES.get(i);
            addToggle(new Toggle(8 + i % 9 * 18, TOP + i / 9 * 18, i, new ItemStack(ICONS.get(i)),
                    () -> b == menu.target(), () -> name(b)));
        }
    }

    static Component name(@Nullable ResourceKey<Biome> b) {
        return b == null ? Component.translatable("gui.torsion.terraformer.elsewhere")
                : Component.translatable(b.identifier().toLanguageKey("biome"));
    }

    private Terraforms.@Nullable Change change() {
        return Terraforms.find(menu.central(), menu.target());
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < Terraforms.BIOMES.size(); i++) {
            if (Terraforms.find(menu.central(), Terraforms.BIOMES.get(i)) == null) {
                int bx = x + 8 + i % 9 * 18;
                int by = y + TOP + i / 9 * 18;
                g.fill(bx, by, bx + 18, by + 18, 0xA0C2C5CA);
            }
        }
        Terraforms.Change c = change();
        if (c == null) {
            return;
        }
        for (int i = 0; i < c.needs().size(); i++) {
            g.item(new ItemStack(c.needs().get(i).item()), x + 8 + 18 * i, y + NEEDS);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        Component water = Component.translatable("gui.torsion.terraformer.water", String.format("%,d", menu.water()));
        g.text(font, water, imageWidth - 8 - font.width(water), titleLabelY, INK, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INK, false);
        Component line;
        int colour = INK;
        if (menu.target() == null) {
            line = Component.translatable("gui.torsion.terraformer.pick", name(menu.central()));
        } else if (!menu.signal()) {
            line = Component.translatable("gui.torsion.terraformer.signal");
            colour = 0xFFB03A2E;
        } else {
            line = Component.translatable("gui.torsion.terraformer.left", name(menu.target()), menu.left());
        }
        g.text(font, line, 8, LINE, colour, false);
        Terraforms.Change c = change();
        if (c != null) {
            Component cost = c.water() > 0
                    ? Component.translatable("gui.torsion.terraformer.cost", Units.si(c.power(), "W"), c.water())
                    : Component.literal(Units.si(c.power(), "W"));
            g.text(font, cost, 8 + 18 * c.needs().size() + 2, NEEDS + 4, INK, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        Terraforms.Change c = change();
        if (c == null) {
            return;
        }
        for (int i = 0; i < c.needs().size(); i++) {
            Terraforms.Need n = c.needs().get(i);
            if (isHovering(8 + 18 * i, NEEDS, 16, 16, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.terraformer.need",
                        new ItemStack(n.item()).getHoverName(), Math.round(n.chance() * 100)), mx, my);
            }
        }
    }
}
