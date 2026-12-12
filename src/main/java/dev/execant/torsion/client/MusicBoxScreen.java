/*
 * Music box screen: a keyboard of four octaves that adds notes to the
 * chosen channel, at the chosen length and voice, and buttons to add a
 * rest, take back a note, clear a channel or all, or put in the demo
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.client;

import java.util.List;

import dev.execant.torsion.decor.MusicBoxBlockEntity;
import dev.execant.torsion.decor.MusicBoxMenu;
import dev.execant.torsion.decor.MusicNote;
import dev.execant.torsion.decor.MusicNote.Length;
import dev.execant.torsion.decor.MusicNote.Voice;
import dev.execant.torsion.network.SetValuePayload;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public final class MusicBoxScreen extends MachineScreen<MusicBoxMenu> {
    private static final int[] CHANNEL_COLOURS = {
        0xFFE04B4B, 0xFFE08A3C, 0xFFE0C83C, 0xFF9AD13F, 0xFF3FB34F, 0xFF3FC9A0, 0xFF3FB8E0, 0xFF3F7FE0,
        0xFF5B4FE0, 0xFF9B4FE0, 0xFFD94FC9, 0xFFE04F8A, 0xFF8A6A4A, 0xFF7A8A9A, 0xFFB0B0B0, 0xFF505050,
    };
    /* Each length by the fraction of a whole note it is */
    private static final String[] LENGTHS = {"1", "2", "4", "8", "16"};
    /* Under a note block, these blocks give its voices */
    private static final List<ItemStack> VOICES = List.of(new ItemStack(Items.DIRT), new ItemStack(Items.OAK_PLANKS),
            new ItemStack(Items.GLOWSTONE), new ItemStack(Items.STONE), new ItemStack(Items.SAND),
            new ItemStack(Items.GLASS));
    private static final int LENGTH_X = 8;
    private static final int VOICE_X = 138;
    private static final int TOP_ROW = 30;
    private static final int CHANNEL_Y = 66;
    private static final int KEYS_X = 16;
    private static final int KEYS_Y = 96;
    private static final int WHITE_W = 8;
    private static final int WHITE_H = 44;
    private static final int BLACK_W = 6;
    private static final int BLACK_H = 27;
    private static final int BUTTONS_Y = 148;

    private int channel;
    private Length length = Length.QUARTER;
    private Voice voice = Voice.HARP;

    public MusicBoxScreen(MusicBoxMenu menu, Inventory inv, Component title) {
        super(menu, inv, title, 256, 196);
    }

    @Override
    protected void init() {
        super.init();
        button("rest", 8, BUTTONS_Y, 60, () -> send(MusicBoxMenu.REST, MusicBoxMenu.rest(channel, length)));
        button("backspace", 70, BUTTONS_Y, 70, () -> send(MusicBoxMenu.BACKSPACE, channel));
        button("clear_channel", 142, BUTTONS_Y, 106, () -> send(MusicBoxMenu.CLEAR_CHANNEL, channel));
        button("clear_all", 8, BUTTONS_Y + 22, 120, () -> send(MusicBoxMenu.CLEAR_ALL, 0));
        button("demo", 130, BUTTONS_Y + 22, 118, () -> send(MusicBoxMenu.DEMO, 0));
    }

    private void button(String key, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.translatable("gui.torsion.music_box." + key), b -> action.run())
                .bounds(leftPos + x, topPos + y, w, 20).build());
    }

    private void send(int action, int value) {
        ClientPacketDistributor.sendToServer(new SetValuePayload(menu.containerId, action, value));
    }

    private static boolean black(int pitch) {
        int fromC = (pitch + 6) % 12;
        return fromC == 1 || fromC == 3 || fromC == 6 || fromC == 8 || fromC == 10;
    }

    /* Left edge of a key, relative to the screen: white keys side by side, black ones over their seams */
    private static int keyX(int pitch) {
        int whites = 0;
        for (int p = 0; p < pitch; p++) {
            whites += black(p) ? 0 : 1;
        }
        return KEYS_X + whites * WHITE_W - (black(pitch) ? BLACK_W / 2 : 0);
    }

    private int keyAt(double mx, double my) {
        double x = mx - leftPos;
        double y = my - topPos;
        if (y < KEYS_Y || y >= KEYS_Y + WHITE_H) {
            return -1;
        }
        for (int p = 0; p <= MusicNote.HIGHEST; p++) {
            if (black(p) && y < KEYS_Y + BLACK_H && x >= keyX(p) && x < keyX(p) + BLACK_W) {
                return p;
            }
        }
        for (int p = 0; p <= MusicNote.HIGHEST; p++) {
            if (!black(p) && x >= keyX(p) && x < keyX(p) + WHITE_W) {
                return p;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && clicked(event.x() - leftPos, event.y() - topPos)) {
            return true;
        }
        int key = keyAt(event.x(), event.y());
        if (event.button() == 0 && key >= 0) {
            MusicNote n = new MusicNote(length, key, voice);
            send(MusicBoxMenu.NOTE, MusicBoxMenu.note(channel, n));
            MusicNote.Sound s = n.sound();
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(s.event(), s.pitch()));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    /* Picks a length, voice or channel */
    private boolean clicked(double x, double y) {
        for (int i = 0; i < LENGTHS.length; i++) {
            if (inside(x, y, LENGTH_X + 24 * i, TOP_ROW, 22, 18)) {
                length = Length.values()[i];
                return true;
            }
        }
        for (int i = 0; i < VOICES.size(); i++) {
            if (inside(x, y, VOICE_X + 19 * i, TOP_ROW, 18, 18)) {
                voice = Voice.values()[i];
                return true;
            }
        }
        for (int i = 0; i < MusicBoxBlockEntity.CHANNELS; i++) {
            if (inside(x, y, 9 + 15 * i, CHANNEL_Y, 12, 12)) {
                channel = i;
                return true;
            }
        }
        return false;
    }

    private static boolean inside(double x, double y, int bx, int by, int w, int h) {
        return x >= bx && x < bx + w && y >= by && y < by + h;
    }

    @Override
    protected void extractMachine(GuiGraphicsExtractor g, int x, int y, int mx, int my) {
        g.text(font, Component.translatable("gui.torsion.music_box.length"), x + LENGTH_X, y + 19, INK, false);
        g.text(font, Component.translatable("gui.torsion.music_box.voice"), x + VOICE_X, y + 19, INK, false);
        for (int i = 0; i < LENGTHS.length; i++) {
            int bx = x + LENGTH_X + 24 * i;
            boolean on = length.ordinal() == i;
            g.fill(bx, y + TOP_ROW, bx + 22, y + TOP_ROW + 18, on ? 0xFF9FC79A : PANEL);
            bevel(g, bx, y + TOP_ROW, 22, 18, on ? SHADOW : LIGHT, on ? LIGHT : SHADOW);
            g.text(font, LENGTHS[i], bx + 11 - font.width(LENGTHS[i]) / 2, y + TOP_ROW + 5, INK, false);
        }
        for (int i = 0; i < VOICES.size(); i++) {
            int bx = x + VOICE_X + 19 * i;
            boolean on = voice.ordinal() == i;
            g.fill(bx, y + TOP_ROW, bx + 18, y + TOP_ROW + 18, on ? 0xFF9FC79A : PANEL);
            bevel(g, bx, y + TOP_ROW, 18, 18, on ? SHADOW : LIGHT, on ? LIGHT : SHADOW);
            g.item(VOICES.get(i), bx + 1, y + TOP_ROW + 1);
        }
        g.text(font, Component.translatable("gui.torsion.music_box.channel", channel + 1, menu.notes(channel)),
                x + 8, y + CHANNEL_Y - 11, INK, false);
        for (int i = 0; i < MusicBoxBlockEntity.CHANNELS; i++) {
            int bx = x + 9 + 15 * i;
            if (i == channel) {
                g.fill(bx - 2, y + CHANNEL_Y - 2, bx + 14, y + CHANNEL_Y + 14, INK);
            }
            g.fill(bx, y + CHANNEL_Y, bx + 12, y + CHANNEL_Y + 12, CHANNEL_COLOURS[i]);
        }
        keys(g, x, y, keyAt(mx, my));
    }

    private void keys(GuiGraphicsExtractor g, int x, int y, int hovered) {
        int lit = CHANNEL_COLOURS[channel];
        for (int p = 0; p <= MusicNote.HIGHEST; p++) {
            if (!black(p)) {
                int kx = x + keyX(p);
                g.fill(kx, y + KEYS_Y, kx + WHITE_W, y + KEYS_Y + WHITE_H, 0xFF1E1F22);
                g.fill(kx + 1, y + KEYS_Y, kx + WHITE_W - 1, y + KEYS_Y + WHITE_H - 1, p == hovered ? lit : 0xFFF4F4F0);
            }
        }
        for (int p = 0; p <= MusicNote.HIGHEST; p++) {
            if (black(p)) {
                int kx = x + keyX(p);
                g.fill(kx, y + KEYS_Y, kx + BLACK_W, y + KEYS_Y + BLACK_H, p == hovered ? lit : 0xFF1E1F22);
            }
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        super.extractTooltip(g, mx, my);
        for (int i = 0; i < LENGTHS.length; i++) {
            if (isHovering(LENGTH_X + 24 * i, TOP_ROW, 22, 18, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.music_box.length."
                        + Length.values()[i].name().toLowerCase()), mx, my);
            }
        }
        for (int i = 0; i < VOICES.size(); i++) {
            if (isHovering(VOICE_X + 19 * i, TOP_ROW, 18, 18, mx, my)) {
                g.setTooltipForNextFrame(font, Component.translatable("gui.torsion.music_box.voice."
                        + Voice.values()[i].name().toLowerCase()), mx, my);
            }
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {
        g.text(font, title, titleLabelX, titleLabelY, INK, false);
    }
}
