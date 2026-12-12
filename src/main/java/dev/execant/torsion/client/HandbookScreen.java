/*
 * Handbook screen: the chapters, a chapter's pages as icons under its
 * introduction, and a page's text over the items it covers, with the way
 * back from each
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.Handbook;
import dev.execant.torsion.item.Handbook.Chapter;
import dev.execant.torsion.item.Handbook.Page;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class HandbookScreen extends Screen {
    private static final int W = 256;
    private static final int H = 200;
    private static final int PAD = 10;
    private static final int LINE = 10;
    private static final int CELL = 20;
    private static final int COLUMNS = 11;
    private static final int ROW = 20;
    private static final int LINK = 0xFF2F5E9E;

    /* Where the book was left, so it opens there again */
    private static @Nullable Chapter openChapter;
    private static @Nullable Page openPage;

    private int left;
    private int top;

    private HandbookScreen() {
        super(Component.translatable("item.torsion.handbook"));
    }

    /** Opens the book where it was left. */
    public static void open() {
        Minecraft.getInstance().gui.setScreen(new HandbookScreen());
    }

    /** Opens the book at {@code page} of {@code chapter}, or at the chapter or contents if null. */
    public static void open(@Nullable Chapter chapter, @Nullable Page page) {
        openChapter = chapter;
        openPage = chapter == null ? null : page;
        open();
    }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private Component heading() {
        if (openPage != null) {
            return openPage.title();
        }
        return openChapter != null ? openChapter.title() : title;
    }

    private @Nullable ItemStack headingIcon() {
        if (openPage != null) {
            return new ItemStack(Handbook.icon(openPage.icon()));
        }
        return openChapter != null ? new ItemStack(Handbook.icon(openChapter.icon())) : null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        g.fill(left, top, left + W, top + H, MachineScreen.PANEL);
        MachineScreen.bevel(g, left, top, W, H, MachineScreen.LIGHT, MachineScreen.SHADOW);
        ItemStack icon = headingIcon();
        int tx = left + PAD;
        if (icon != null) {
            g.item(icon, tx, top + PAD - 4);
            tx += 20;
        }
        g.text(font, heading(), tx, top + PAD, MachineScreen.INK, false);
        if (openPage != null) {
            page(g, openPage, mx, my);
        } else if (openChapter != null) {
            chapter(g, openChapter, mx, my);
        } else {
            contents(g, mx, my);
        }
        if (openChapter != null) {
            Component back = Component.translatable("handbook.torsion.back");
            g.text(font, back, left + PAD, top + H - PAD - 8, LINK, false);
        }
        super.extractRenderState(g, mx, my, a);
    }

    private int text(GuiGraphicsExtractor g, Component text, int y) {
        for (String line : wrap(text)) {
            g.text(font, line, left + PAD, y, MachineScreen.INK, false);
            y += LINE;
        }
        return y;
    }

    /*
     * Wraps at spaces but not at no-break spaces, which keep a number with
     * its unit; the font has no glyph for them, so they are drawn as spaces.
     */
    private List<String> wrap(Component text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.getString().split(" ")) {
            word = word.replace('\u00a0', ' ');
            if (!line.isEmpty() && font.width(line + " " + word) > W - 2 * PAD) {
                lines.add(line.toString());
                line.setLength(0);
            }
            line.append(line.isEmpty() ? "" : " ").append(word);
        }
        lines.add(line.toString());
        return lines;
    }

    private void contents(GuiGraphicsExtractor g, int mx, int my) {
        List<Chapter> chapters = Handbook.CHAPTERS;
        for (int i = 0; i < chapters.size(); i++) {
            int x = left + PAD + i % 2 * (W - 2 * PAD) / 2;
            int y = top + 30 + i / 2 * ROW;
            g.item(new ItemStack(Handbook.icon(chapters.get(i).icon())), x, y);
            g.text(font, chapters.get(i).title(), x + 20, y + 5, LINK, false);
        }
    }

    private void chapter(GuiGraphicsExtractor g, Chapter c, int mx, int my) {
        int y = text(g, c.intro(), top + 30) + 6;
        List<Page> pages = c.pages();
        for (int i = 0; i < pages.size(); i++) {
            int x = left + PAD + i % COLUMNS * CELL;
            int cy = y + i / COLUMNS * CELL;
            cell(g, new ItemStack(Handbook.icon(pages.get(i).icon())), pages.get(i).title(), x, cy, mx, my);
        }
    }

    /* A page's text, and for a page on several items a grid of them at its foot */
    private void page(GuiGraphicsExtractor g, Page p, int mx, int my) {
        text(g, p.text(), top + 30);
        List<String> covers = p.covers();
        if (covers.size() < 2) {
            return;
        }
        int y = top + H - PAD - 14 - (covers.size() + COLUMNS - 1) / COLUMNS * CELL;
        for (int i = 0; i < covers.size(); i++) {
            ItemStack stack = new ItemStack(Handbook.icon(covers.get(i)));
            cell(g, stack, stack.getHoverName(), left + PAD + i % COLUMNS * CELL, y + i / COLUMNS * CELL, mx, my);
        }
    }

    private void cell(GuiGraphicsExtractor g, ItemStack stack, Component tip, int x, int y, int mx, int my) {
        MachineScreen.slotWell(g, x, y);
        g.item(stack, x + 1, y + 1);
        if (mx >= x && mx < x + 18 && my >= y && my < y + 18) {
            g.setTooltipForNextFrame(font, tip, mx, my);
        }
    }

    /* The top of a chapter's grid, below its introduction */
    private int gridTop(Chapter c) {
        return top + 30 + wrap(c.intro()).size() * LINE + 6;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        if (openChapter != null && my >= top + H - PAD - 10 && my < top + H - PAD + 2 && mx >= left + PAD
                && mx < left + PAD + 60) {
            if (openPage != null) {
                openPage = null;
            } else {
                openChapter = null;
            }
            return true;
        }
        if (openChapter == null) {
            List<Chapter> chapters = Handbook.CHAPTERS;
            for (int i = 0; i < chapters.size(); i++) {
                int x = left + PAD + i % 2 * (W - 2 * PAD) / 2;
                int y = top + 30 + i / 2 * ROW;
                if (mx >= x && mx < x + (W - 2 * PAD) / 2 && my >= y && my < y + 18) {
                    openChapter = chapters.get(i);
                    return true;
                }
            }
        } else if (openPage == null) {
            int y = gridTop(openChapter);
            List<Page> pages = openChapter.pages();
            for (int i = 0; i < pages.size(); i++) {
                int x = left + PAD + i % COLUMNS * CELL;
                int cy = y + i / COLUMNS * CELL;
                if (mx >= x && mx < x + 18 && my >= cy && my < cy + 18) {
                    openPage = pages.get(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
