/*
 * Ground-penetrating radar screen: the slice under the GPR, two pixels a
 * block, read from the world the client holds once a second, as the
 * GPR itself would see it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.Map;

import dev.execant.torsion.surveying.GprBlock;
import dev.execant.torsion.surveying.GprBlockEntity;
import dev.execant.torsion.surveying.GprMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;

public final class GprScreen extends MachineScreen<GprMenu> {
    private static final int UNIT = 2;
    private static final int WIDTH = 2 * GprBlockEntity.MAX_RANGE + 1;
    private static final int MAP_X = 7;
    private static final int MAP_Y = 17;
    private static final int TEXT_X = MAP_X + UNIT * WIDTH + 8;
    private static final int SCAN_TICKS = 20;
    private static final int GROUND = 0xFF101014;
    /* Ores stand out in colours of their own; everything else takes its map colour */
    private static final Map<TagKey<Block>, Integer> ORES = Map.ofEntries(
            Map.entry(Tags.Blocks.ORES_COAL, 0xFF343434),
            Map.entry(Tags.Blocks.ORES_IRON, 0xFFD8AF93),
            Map.entry(Tags.Blocks.ORES_COPPER, 0xFFE0773C),
            Map.entry(Tags.Blocks.ORES_GOLD, 0xFFFCEE4B),
            Map.entry(Tags.Blocks.ORES_REDSTONE, 0xFFFF1A1A),
            Map.entry(Tags.Blocks.ORES_LAPIS, 0xFF1F43B5),
            Map.entry(Tags.Blocks.ORES_DIAMOND, 0xFF5DECF5),
            Map.entry(Tags.Blocks.ORES_EMERALD, 0xFF17DD62),
            Map.entry(Tags.Blocks.ORES_QUARTZ, 0xFFEAE5DE),
            Map.entry(Tags.Blocks.ORES_NETHERITE_SCRAP, 0xFF7A4E3C));
    private static final int OTHER_ORE = 0xFFFF00FF;
    private static final int SPAWNER = 0xFFFF6A00;

    private final int[][] colours = new int[GprBlockEntity.DEPTH][WIDTH];
    private int scanned = -1;
    private int ticks;

    public GprScreen(GprMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 300, MAP_Y + UNIT * GprBlockEntity.DEPTH + 7);
    }

    @Override
    protected void init() {
        super.init();
        Axis axis = axis();
        Direction back = axis == Axis.X ? Direction.NORTH : Direction.WEST;
        button(Component.translatable("gui.torsion.gpr.move", dir(back)), 0, GprMenu.BACK);
        button(Component.translatable("gui.torsion.gpr.move", dir(back.getOpposite())), 1, GprMenu.FORWARD);
        button(Component.translatable("gui.torsion.gpr.centre"), 2, GprMenu.CENTRE);
    }

    private static Component dir(Direction d) {
        return Component.translatable("gui.torsion.gpr." + d.getName());
    }

    private void button(Component label, int row, int id) {
        addRenderableWidget(Button.builder(label, b -> minecraft.gameMode.handleInventoryButtonClick(
                menu.containerId, id)).bounds(leftPos + TEXT_X, topPos + 110 + 22 * row, 100, 20).build());
    }

    private Axis axis() {
        BlockState state = minecraft.level.getBlockState(menu.pos());
        return state.hasProperty(GprBlock.AXIS) ? state.getValue(GprBlock.AXIS) : Axis.X;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (ticks-- <= 0) {
            scan();
            ticks = SCAN_TICKS;
        }
    }

    private void scan() {
        scanned = menu.range();
        Level level = minecraft.level;
        Axis axis = axis();
        for (int j = -scanned; j <= scanned; j++) {
            for (int d = 1; d <= GprBlockEntity.DEPTH; d++) {
                BlockPos p = GprBlockEntity.cell(menu.pos(), axis, menu.offsetX(), menu.offsetZ(), j, d);
                colours[d - 1][j + GprBlockEntity.MAX_RANGE] = colour(level, p);
            }
        }
    }

    private static int colour(Level level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) {
            return 0xFF000000;
        }
        if (s.is(Blocks.SPAWNER)) {
            return SPAWNER;
        }
        if (s.is(Tags.Blocks.ORES)) {
            return ORES.entrySet().stream().filter(e -> s.is(e.getKey())).map(Map.Entry::getValue).findFirst()
                    .orElse(OTHER_ORE);
        }
        int col = s.getMapColor(level, p).col;
        return 0xFF000000 | (col == 0 ? 0x2A2A30 : col);
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        int mapX = x + MAP_X;
        int mapY = y + MAP_Y;
        g.fill(mapX, mapY, mapX + UNIT * WIDTH, mapY + UNIT * GprBlockEntity.DEPTH, GROUND);
        bevel(g, mapX - 1, mapY - 1, UNIT * WIDTH + 2, UNIT * GprBlockEntity.DEPTH + 2, SHADOW, LIGHT);
        for (int j = -scanned; j <= scanned; j++) {
            int cx = mapX + UNIT * (j + GprBlockEntity.MAX_RANGE);
            for (int d = 0; d < GprBlockEntity.DEPTH; d++) {
                int cy = mapY + UNIT * d;
                g.fill(cx, cy, cx + UNIT, cy + UNIT, colours[d][j + GprBlockEntity.MAX_RANGE]);
            }
        }
        int tx = x + TEXT_X;
        if (menu.range() < 0) {
            g.text(font, Component.translatable("gui.torsion.gpr.unpowered"), tx, y + MAP_Y, INK, false);
            return;
        }
        Axis axis = axis();
        BlockPos centre = GprBlockEntity.cell(menu.pos(), axis, menu.offsetX(), menu.offsetZ(), 0, 0);
        int along = axis == Axis.X ? centre.getX() : centre.getZ();
        String across = axis == Axis.X ? "x" : "z";
        g.text(font, Component.translatable("gui.torsion.gpr.range", menu.range()), tx, y + MAP_Y, INK, false);
        g.text(font, Component.translatable("gui.torsion.gpr.across", across, along - menu.range(),
                along + menu.range()), tx, y + MAP_Y + 14, INK, false);
        g.text(font, Component.translatable("gui.torsion.gpr.at", axis == Axis.X ? "z" : "x",
                axis == Axis.X ? centre.getZ() : centre.getX()), tx, y + MAP_Y + 28, INK, false);
        g.text(font, Component.translatable("gui.torsion.gpr.depth", centre.getY() - 1,
                centre.getY() - GprBlockEntity.DEPTH), tx, y + MAP_Y + 42, INK, false);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
