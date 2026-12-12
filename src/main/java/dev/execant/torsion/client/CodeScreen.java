/*
 * Screen for the cameras and the screen that calls them: their dye code,
 * and a camera's coil
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.surveying.CameraMenu;
import dev.execant.torsion.surveying.ScreenMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public class CodeScreen<T extends AbstractContainerMenu> extends MachineScreen<T> {
    private final int codeX;
    private final boolean coil;

    private CodeScreen(T menu, Inventory inv, Component title, int codeX, boolean coil) {
        super(menu, inv, title, 176, 166);
        this.codeX = codeX;
        this.coil = coil;
    }

    static final class Camera extends CodeScreen<CameraMenu> {
        Camera(CameraMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, CameraMenu.CODE_X, true);
        }
    }

    static final class Monitor extends CodeScreen<ScreenMenu> {
        Monitor(ScreenMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, ScreenMenu.CODE_X, false);
        }
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.camera.code"), x + codeX, y + CameraMenu.ROW_Y - 11, INK,
                false);
        if (coil) {
            g.text(font, Component.translatable("gui.torsion.camera.coil"), x + CameraMenu.COIL_X,
                    y + CameraMenu.ROW_Y - 11, INK, false);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        g.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, INK, false);
    }
}
