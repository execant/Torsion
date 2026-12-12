/*
 * Item cannon screen: its slots, the coordinates and world it aims at,
 * and whether a cannon waits there
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import dev.execant.torsion.logistics.ItemCannonBlockEntity;
import dev.execant.torsion.logistics.ItemCannonMenu;
import dev.execant.torsion.network.SetValuePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class ItemCannonScreen extends MachineScreen<ItemCannonMenu> {
    private static final String[] AXES = {"X", "Y", "Z"};

    private final EditBox[] boxes = new EditBox[3];
    private Button world;

    public ItemCannonScreen(ItemCannonMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    private List<ResourceKey<Level>> worlds() {
        return ItemCannonBlockEntity.sorted(minecraft.getConnection().levels());
    }

    @Override
    protected void init() {
        super.init();
        for (int i = 0; i < 3; i++) {
            int axis = i;
            EditBox b = new EditBox(font, leftPos + 82, topPos + 16 + i * 18, 60, 14, Component.empty());
            b.setMaxLength(9);
            b.setResponder(s -> send(b, axis, s));
            boxes[i] = addRenderableWidget(b);
        }
        world = addRenderableWidget(Button.builder(Component.empty(), b -> {
            List<ResourceKey<Level>> w = worlds();
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, ItemCannonMenu.WORLD_VALUE,
                    (menu.world() + 1) % Math.max(1, w.size())));
        }).bounds(leftPos + 70, topPos + 70, 98, 12).build());
    }

    /* A whole number, minus sign allowed; anything else typed is taken out again */
    private void send(EditBox b, int axis, String text) {
        String clean = text.replaceAll("(?!^-)[^0-9]", "");
        if (!clean.equals(text)) {
            b.setValue(clean);
        } else if (b.isFocused() && clean.matches("-?\\d+")) {
            ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, axis, Integer.parseInt(clean)));
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int[] v = {menu.target().getX(), menu.target().getY(), menu.target().getZ()};
        for (int i = 0; i < 3; i++) {
            String s = Integer.toString(v[i]);
            if (!boxes[i].isFocused() && !s.equals(boxes[i].getValue())) {
                boxes[i].setValue(s);
            }
        }
        List<ResourceKey<Level>> w = worlds();
        int i = menu.world();
        world.setMessage(Component.literal(i >= 0 && i < w.size() ? w.get(i).identifier().getPath() : "?"));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < 3; i++) {
            g.text(font, AXES[i], x + 72, y + 19 + i * 18, INK, false);
        }
        Component status = Component.translatable(menu.linked() ? "gui.torsion.item_cannon.linked"
                : "gui.torsion.item_cannon.unlinked");
        g.text(font, status, x + imageWidth - 8 - font.width(status), y + 6,
                menu.linked() ? 0xFF2E7D32 : 0xFFA03030, false);
    }
}
