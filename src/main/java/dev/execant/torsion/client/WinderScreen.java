/*
 * Coil winder screen: the coil, how far it is wound, and the mode
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.transmission.WinderMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class WinderScreen extends MachineScreen<WinderMenu> {
    private Button mode;

    public WinderScreen(WinderMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
    }

    @Override
    protected void init() {
        super.init();
        mode = addRenderableWidget(Button.builder(Component.empty(),
                        b -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WinderMenu.MODE_BUTTON))
                .bounds(leftPos + 8, topPos + 44, 70, 18).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        mode.setMessage(Component.translatable(menu.winding() ? "gui.torsion.winder.winding"
                : "gui.torsion.winder.unwinding"));
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        slotWell(g, x + WinderMenu.SLOT_X - 1, y + WinderMenu.SLOT_Y - 1);
        gauge(g, x + 104, y + 18, 6, 26, menu.charge(), TensionCoilItem.MAX_CHARGE, 0xFF2F6FB0, 0xFF8CC8FF);
        Component info = menu.winding()
                ? Component.translatable("gui.torsion.winder.wound", menu.charge(), menu.limit())
                : Component.translatable("gui.torsion.winder.left", menu.charge());
        g.text(font, info, x + 84, y + 50, INK, false);
    }
}
