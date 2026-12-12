/*
 * Mob radar screen: a map seen from above with the radar at its middle,
 * a mark for each creature the client knows of in range, red for
 * monsters, blue for players and green for the rest
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import dev.execant.torsion.surveying.MobRadarBlockEntity;
import dev.execant.torsion.surveying.MobRadarMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class MobRadarScreen extends MachineScreen<MobRadarMenu> {
    /* The map's side, in pixels, and where it sits */
    private static final int MAP = 200;
    private static final int MAP_X = 8;
    private static final int MAP_Y = 18;
    private static final int SCREEN = 0xFF0E2A16;
    private static final int RING = 0xFF1F5A30;
    private static final int MONSTER = 0xFFE04030;
    private static final int PLAYER = 0xFF50A0FF;
    private static final int OTHER = 0xFF60E070;
    private static final int SHORT = 0xFFB03A2E;

    private List<LivingEntity> seen = List.of();

    public MobRadarScreen(MobRadarMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, MAP + 16, MAP + 26);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int range = menu.range();
        seen = range == 0 ? List.of() : MobRadarBlockEntity.seen(minecraft.level, menu.pos(), range);
    }

    private static int colour(LivingEntity e) {
        return e instanceof Enemy ? MONSTER : e instanceof Player ? PLAYER : OTHER;
    }

    /* Where on the map, from the screen's corner, an entity's mark goes */
    private int[] mark(LivingEntity e) {
        BlockPos p = menu.pos();
        int range = menu.range();
        int dx = Mth.floor(MAP / 2.0 * (e.getX() - p.getX() - 0.5) / range);
        int dz = Mth.floor(MAP / 2.0 * (e.getZ() - p.getZ() - 0.5) / range);
        return new int[] {MAP_X + MAP / 2 + Mth.clamp(dx, -MAP / 2, MAP / 2 - 1),
                MAP_Y + MAP / 2 + Mth.clamp(dz, -MAP / 2, MAP / 2 - 1)};
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int left = x + MAP_X;
        int top = y + MAP_Y;
        g.fill(left, top, left + MAP, top + MAP, SCREEN);
        bevel(g, left - 1, top - 1, MAP + 2, MAP + 2, SHADOW, LIGHT);
        if (menu.range() == 0) {
            Component off = Component.translatable("gui.torsion.mob_radar.unpowered");
            g.text(font, off, left + (MAP - font.width(off)) / 2, top + MAP / 2 - 4, SHORT, false);
            return;
        }
        for (int r = MAP / 8; r <= MAP / 2; r += MAP / 8) {
            g.outline(left + MAP / 2 - r, top + MAP / 2 - r, 2 * r, 2 * r, RING);
        }
        g.fill(left + MAP / 2 - 1, top + MAP / 2 - 1, left + MAP / 2 + 2, top + MAP / 2 + 2, 0xFFFFFFFF);
        for (LivingEntity e : seen) {
            int[] m = mark(e);
            g.fill(x + m[0] - 1, y + m[1] - 1, x + m[0] + 2, y + m[1] + 2, colour(e));
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
        if (menu.range() > 0) {
            Component range = Component.translatable("gui.torsion.mob_radar.range", menu.range());
            g.text(font, range, imageWidth - 8 - font.width(range), titleLabelY, INK, false);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        for (LivingEntity e : seen) {
            int[] m = mark(e);
            if (isHovering(m[0] - 2, m[1] - 2, 5, 5, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.mob_radar.mark", e.getName(),
                        Mth.floor(Math.sqrt(e.distanceToSqr(Vec3.atCenterOf(menu.pos()))))), mx, my);
                return;
            }
        }
    }
}
