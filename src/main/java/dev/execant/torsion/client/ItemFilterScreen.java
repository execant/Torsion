/*
 * Item filter screen: a button for each rule, a page of the template's tags
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import dev.execant.torsion.logistics.ItemFilterBlockEntity;
import dev.execant.torsion.logistics.ItemFilterBlockEntity.Rule;
import dev.execant.torsion.logistics.ItemFilterMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;

public final class ItemFilterScreen extends MachineScreen<ItemFilterMenu> {
    private static final String[] BASIC = {"item", "components", "mod", "tags"};
    private static final int ROWS = 4;

    private final Button[] basic = new Button[BASIC.length];
    private final Button[] tagButtons = new Button[ROWS];
    private Button previous;
    private Button next;
    private int page;

    public ItemFilterScreen(ItemFilterMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, ItemFilterMenu.INVENTORY_Y + 82);
    }

    static Component ruleName(Rule r) {
        ChatFormatting colour = switch (r) {
            case MATCH -> ChatFormatting.DARK_GREEN;
            case MISMATCH -> ChatFormatting.DARK_RED;
            case IGNORE -> ChatFormatting.GOLD;
        };
        return Component.translatable("gui.torsion.rule." + r.name().toLowerCase()).withStyle(colour);
    }

    private Button button(int x, int y, int w, int id) {
        return addRenderableWidget(Button.builder(Component.empty(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                .bounds(leftPos + x, topPos + y, w, 16).build());
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < BASIC.length; i++) {
            basic[i] = button(28, 17 + i * 18, 70, i);
        }
        for (int i = 0; i < ROWS; i++) {
            int row = i;
            tagButtons[i] = addRenderableWidget(Button.builder(Component.empty(), b -> minecraft.gameMode
                            .handleInventoryButtonClick(menu.containerId, ItemFilterBlockEntity.TAG_RULES
                                    + page * ROWS + row))
                    .bounds(leftPos + 102, topPos + 17 + i * 18, 66, 16).build());
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), b -> page--)
                .bounds(leftPos + 102, topPos + 89, 16, 12).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), b -> page++)
                .bounds(leftPos + 152, topPos + 89, 16, 12).build());
        refresh();
    }

    private void refresh() {
        for (int i = 0; i < BASIC.length; i++) {
            basic[i].setMessage(Component.translatable("gui.torsion.item_filter." + BASIC[i],
                    ruleName(menu.rule(i))));
        }
        List<TagKey<Item>> tags = ItemFilterBlockEntity.tags(menu.template());
        int pages = Math.max(1, (tags.size() + ROWS - 1) / ROWS);
        page = Math.clamp(page, 0, pages - 1);
        for (int i = 0; i < ROWS; i++) {
            int t = page * ROWS + i;
            Button b = tagButtons[i];
            b.visible = t < tags.size();
            if (b.visible) {
                String name = font.plainSubstrByWidth(tags.get(t).location().getPath(), 58);
                b.setMessage(Component.literal(name).withStyle(ruleName(menu.rule(ItemFilterBlockEntity.TAG_RULES
                        + t)).getStyle()));
                b.setTooltip(Tooltip.create(Component.literal("#" + tags.get(t).location())));
            }
        }
        previous.visible = next.visible = pages > 1;
        previous.active = page > 0;
        next.active = page < pages - 1;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.item_filter.blacklist"), x + 17,
                y + ItemFilterMenu.BLACKLIST_Y - 10, INK, false);
        if (!menu.powered()) {
            g.text(font, Component.translatable("gui.torsion.item_filter.unpowered"), x + 8, y + 76, 0xFFA03030,
                    false);
        }
    }
}
