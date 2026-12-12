/*
 * A note in a music box channel: a length, a pitch from 0 (F#2) to 48
 * (F#6) or a rest, and a voice
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public record MusicNote(Length length, int pitch, Voice voice) {
    public static final int REST = -1;
    public static final int HIGHEST = 48;
    /* Pitch 1.0 of a note block sound */
    static final int MIDDLE = 24;
    static final float VOLUME = 2;

    public enum Length {
        WHOLE(48), HALF(24), QUARTER(12), EIGHTH(6), SIXTEENTH(3);

        public final int ticks;

        Length(int ticks) {
            this.ticks = ticks;
        }
    }

    public enum Voice {
        HARP, BASS, PLING, BASS_DRUM, SNARE, HAT
    }

    /* A note block sound and the pitch to play it at */
    public record Sound(Holder<SoundEvent> event, float pitch) {
    }

    public boolean rest() {
        return pitch < 0;
    }

    public int pack() {
        return voice.ordinal() << 12 | length.ordinal() << 8 | pitch + 1;
    }

    public static @Nullable MusicNote unpack(int v) {
        int pitch = (v & 0xFF) - 1;
        int length = v >> 8 & 0xF;
        int voice = v >> 12 & 0xF;
        if (pitch > HIGHEST || length >= Length.values().length || voice >= Voice.values().length
                || v >>> 16 != 0) {
            return null;
        }
        return new MusicNote(Length.values()[length], pitch, Voice.values()[voice]);
    }

    /*
     * A note block sound spans two octaves. Harp notes below it are played on the guitar, an octave
     * down, and above it on the bell, two octaves up; bass notes above it on the guitar, an octave up.
     * Other pitched notes out of reach are played an octave nearer.
     */
    public Sound sound() {
        float f = (float) Math.pow(2, (pitch - MIDDLE) / 12.0);
        boolean low = f < 0.5F;
        boolean high = f > 2;
        return switch (voice) {
            case HARP -> low ? new Sound(SoundEvents.NOTE_BLOCK_GUITAR, f * 2)
                    : high ? new Sound(SoundEvents.NOTE_BLOCK_BELL, f / 4) : new Sound(SoundEvents.NOTE_BLOCK_HARP, f);
            case BASS -> high ? new Sound(SoundEvents.NOTE_BLOCK_GUITAR, f / 2)
                    : new Sound(SoundEvents.NOTE_BLOCK_BASS, low ? f * 2 : f);
            case PLING -> new Sound(SoundEvents.NOTE_BLOCK_PLING, low ? f * 2 : high ? f / 2 : f);
            case BASS_DRUM -> new Sound(SoundEvents.NOTE_BLOCK_BASEDRUM, f);
            case SNARE -> new Sound(SoundEvents.NOTE_BLOCK_SNARE, f);
            case HAT -> new Sound(SoundEvents.NOTE_BLOCK_HAT, f);
        };
    }

    void play(ServerLevel level, BlockPos pos) {
        Sound s = sound();
        level.playSound(null, pos, s.event().value(), SoundSource.RECORDS, VOLUME, s.pitch());
    }
}
