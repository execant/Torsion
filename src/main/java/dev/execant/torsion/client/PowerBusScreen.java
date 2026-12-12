/*
 * Power bus screen: the four sides' gear units around the block, each
 * with a switch between speed and torque
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.transmission.PowerBusMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class PowerBusScreen extends MachineScreen<PowerBusMenu> {
    /* Each side's switch sits on the far side of its slot from the centre */
    private static final int[][] TOGGLES = {{100, 53}, {36, 34}, {100, 15}, {124, 34}};

    public PowerBusScreen(PowerBusMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 176, 176);
        for (int i = 0; i < 4; i++) {
            int side = i;
            Component name = Component.translatable("gui.torsion.side." + Direction.from2DDataValue(i).getName());
            addToggle(new Toggle(TOGGLES[i][0], TOGGLES[i][1], i, new ItemStack(Items.FEATHER),
                    () -> menu.speedMode(side), () -> Component.translatable(menu.speedMode(side)
                            ? "gui.torsion.power_bus.speed" : "gui.torsion.power_bus.torque", name)));
        }
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        bevel(g, x + 79, y + 34, 18, 18, LIGHT, SHADOW);
        Component info = menu.sides() > 0
                ? Component.translatable("gui.torsion.power_bus.shared", menu.sides())
                : Component.translatable("gui.torsion.power_bus.idle");
        g.text(font, info, x + 8, y + 72, INK, false);
    }
}
