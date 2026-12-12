/*
 * Spy camera screen: the ground round the camera from above, three
 * pixels a block and north up, darker the further below the camera it
 * lies, with the creatures in range marked by kind
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import dev.execant.torsion.surveying.SpyCamBlockEntity;
import dev.execant.torsion.surveying.SpyCamMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class SpyCamScreen extends MachineScreen<SpyCamMenu> {
    private static final int UNIT = 3;
    private static final int SIDE = 2 * SpyCamBlockEntity.RANGE + 1;
    private static final int MAP_X = 8;
    private static final int MAP_Y = 17;
    private static final int SCAN_TICKS = 20;
    private static final int MONSTER = 0xFFE04030;
    private static final int PLAYER = 0xFF50A0FF;
    private static final int OTHER = 0xFF60E070;

    private final int[][] colours = new int[SIDE][SIDE];
    private int ticks;

    public SpyCamScreen(SpyCamMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, MAP_X * 2 + UNIT * SIDE, MAP_Y + UNIT * SIDE + 8);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (ticks-- <= 0) {
            scan();
            ticks = SCAN_TICKS;
        }
    }

    /* The highest block below the camera in each column */
    private void scan() {
        Level level = minecraft.level;
        BlockPos cam = menu.pos();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                int x = cam.getX() + i - SpyCamBlockEntity.RANGE;
                int z = cam.getZ() + j - SpyCamBlockEntity.RANGE;
                int y = cam.getY() - 1;
                BlockState s = level.getBlockState(p.set(x, y, z));
                while (s.isAir() && y > level.getMinY()) {
                    s = level.getBlockState(p.set(x, --y, z));
                }
                int col = s.isAir() ? 0 : s.getMapColor(level, p).col;
                colours[i][j] = ARGB.scaleRGB(0xFF000000 | col, shade(cam.getY() - y, cam.getY() - level.getMinY()));
            }
        }
    }

    /* Full brightness at the camera, black four fifths of the way down to the bottom of the world */
    private static float shade(int depth, int height) {
        return Math.max(0, 1 - 1.25F * depth / height);
    }

    private static int colour(LivingEntity e) {
        return e instanceof Enemy ? MONSTER : e instanceof Player ? PLAYER : OTHER;
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int left = x + MAP_X;
        int top = y + MAP_Y;
        g.fill(left, top, left + UNIT * SIDE, top + UNIT * SIDE, 0xFF000000);
        bevel(g, left - 1, top - 1, UNIT * SIDE + 2, UNIT * SIDE + 2, SHADOW, LIGHT);
        for (int i = 0; i < SIDE; i++) {
            for (int j = 0; j < SIDE; j++) {
                g.fill(left + UNIT * i, top + UNIT * j, left + UNIT * (i + 1), top + UNIT * (j + 1), colours[i][j]);
            }
        }
        BlockPos cam = menu.pos();
        int r = SpyCamBlockEntity.RANGE;
        AABB zone = new AABB(cam.getX() - r, minecraft.level.getMinY(), cam.getZ() - r, cam.getX() + r + 1,
                cam.getY() + 1, cam.getZ() + r + 1);
        for (LivingEntity e : minecraft.level.getEntitiesOfClass(LivingEntity.class, zone, LivingEntity::isAlive)) {
            int i = e.getBlockX() - cam.getX() + r;
            int j = e.getBlockZ() - cam.getZ() + r;
            if (i >= 0 && i < SIDE && j >= 0 && j < SIDE) {
                g.fill(left + UNIT * i, top + UNIT * j, left + UNIT * (i + 1), top + UNIT * (j + 1), colour(e));
            }
        }
        int c = left + UNIT * r;
        g.fill(c, top + UNIT * r, c + UNIT, top + UNIT * (r + 1), 0xFFFFFFFF);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
