/*
 * Foundry screen
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import static dev.execant.torsion.foundry.FoundryBlockEntity.MAX_TEMPERATURE;
import static dev.execant.torsion.foundry.FoundryBlockEntity.OUTPUTS;

import dev.execant.torsion.foundry.FoundryMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FoundryScreen extends MachineScreen<FoundryMenu> {
    private static final int LOCK_MODE = -1;

    private boolean locking;

    public FoundryScreen(FoundryMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 166);
        addToggle(new Toggle(154, 15, FoundryMenu.KEEP_LAST_BUTTON, new ItemStack(Items.HOPPER),
                menu::keepLast, () -> Component.translatable("gui.torsion.foundry.keep_last")));
        addToggle(new Toggle(154, 52, LOCK_MODE, new ItemStack(Items.TRIPWIRE_HOOK),
                () -> locking, () -> Component.translatable("gui.torsion.foundry.lock")));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (isHovering(154, 52, 18, 18, event.x(), event.y())) {
            locking = !locking;
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    protected void slotClicked(Slot slot, int slotId, int button, ContainerInput input) {
        if (locking && slot != null && slot.index < OUTPUTS) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, FoundryMenu.LOCK_BUTTONS + slot.index);
            return;
        }
        super.slotClicked(slot, slotId, button, input);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        for (int i = 0; i < OUTPUTS; i++) {
            if (menu.isLocked(i)) {
                Slot s = menu.slots.get(i);
                g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFFB46A64);
            }
        }
        arrow(g, x + 93, y + 35, menu.progress(), menu.duration());
        gauge(g, x + 144, y + 17, 6, 52, menu.temperature(), MAX_TEMPERATURE, 0xFFE8B040, 0xFFF0401C);
        if (isHovering(143, 16, 8, 54, mx, my)) {
            var tip = Component.translatable("gui.torsion.temperature", menu.temperature());
            g.setTooltipForNextFrame(font, tip, mx, my);
        }
    }
}
