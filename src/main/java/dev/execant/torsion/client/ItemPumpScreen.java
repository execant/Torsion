/*
 * Item pump screen: the filter rows under switches for what the filter
 * lets through and how it matches
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.logistics.ItemPumpBlockEntity;
import dev.execant.torsion.logistics.ItemPumpMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class ItemPumpScreen extends MachineScreen<ItemPumpMenu> {
    private final Button[] switches = new Button[ItemPumpBlockEntity.DATA];

    public ItemPumpScreen(ItemPumpMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 192);
    }

    @Override
    protected void init() {
        super.init();
        /* The list switch across the top, the two match rules side by side under it */
        for (int i = 0; i < switches.length; i++) {
            int id = i;
            int x = i == 2 ? leftPos + 89 : leftPos + 8;
            int w = i == 0 ? 160 : 79;
            switches[i] = addRenderableWidget(Button.builder(Component.empty(),
                            b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id))
                    .bounds(x, topPos + (i == 0 ? 15 : 36), w, 18).build());
        }
        refresh();
    }

    private void refresh() {
        boolean only = menu.on(ItemPumpBlockEntity.WHITELIST);
        switches[ItemPumpBlockEntity.WHITELIST].setMessage(Component.translatable(
                only ? "gui.torsion.item_pump.only" : "gui.torsion.item_pump.except"));
        switches[ItemPumpBlockEntity.TAGS].setMessage(toggle(ItemPumpBlockEntity.TAGS, "tags"));
        switches[ItemPumpBlockEntity.COMPONENTS].setMessage(toggle(ItemPumpBlockEntity.COMPONENTS, "data"));
    }

    private Component toggle(int i, String name) {
        return Component.translatable(menu.on(i) ? "gui.torsion.on" : "gui.torsion.off",
                Component.translatable("gui.torsion.item_pump." + name));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refresh();
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
    }
}
