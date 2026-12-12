/*
 * Music box: sixteen channels of notes, each played on in step with the
 * rest. Given 1024 W or more from any side it plays them over and over;
 * else a rising redstone signal plays them through once.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.decor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.decor.MusicNote.Length;
import dev.execant.torsion.decor.MusicNote.Voice;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class MusicBoxBlockEntity extends DriveBlockEntity implements MenuProvider {
    public static final int CHANNELS = 16;
    public static final long LOOP_POWER = 1024;
    /* Notes a channel holds at most, to keep a box and its disc within reason */
    public static final int MAX_NOTES = 4096;
    /* Ode to Joy, its tune over a bass of whole notes */
    private static final int[][] DEMO = {
        {24, 12, 24, 12, 25, 12, 27, 12, 27, 12, 25, 12, 24, 12, 22, 12, 20, 12, 20, 12, 22, 12, 24, 12,
            24, 12, -1, 6, 22, 6, 22, 24, 24, 12, 24, 12, 25, 12, 27, 12, 27, 12, 25, 12, 24, 12, 22, 12,
            20, 12, 20, 12, 22, 12, 24, 12, 22, 12, -1, 6, 20, 6, 20, 24},
        {8, 48, 3, 48, 8, 48, 3, 48, 8, 48, 3, 48, 8, 48, 8, 48},
    };

    private final List<List<MusicNote>> channels = new ArrayList<>();
    private final int[] index = new int[CHANNELS];
    private final int[] delay = new int[CHANNELS];
    private boolean once;
    private boolean powered;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return channels.get(i).size();
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return CHANNELS;
        }
    };

    public MusicBoxBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.MUSIC_BOX.get(), pos, state);
        for (int i = 0; i < CHANNELS; i++) {
            channels.add(new ArrayList<>());
        }
    }

    public List<MusicNote> channel(int c) {
        return List.copyOf(channels.get(c));
    }

    /** How many notes of channel {@code c} have been played since the music last started over. */
    public int position(int c) {
        return index[c];
    }

    public void add(int c, MusicNote note) {
        if (channels.get(c).size() < MAX_NOTES) {
            channels.get(c).add(note);
            setChanged();
        }
    }

    public void backspace(int c) {
        List<MusicNote> notes = channels.get(c);
        if (!notes.isEmpty()) {
            notes.removeLast();
            setChanged();
        }
    }

    public void clear(int c) {
        channels.get(c).clear();
        setChanged();
    }

    public void clearAll() {
        channels.forEach(List::clear);
        restart();
        setChanged();
    }

    /** Puts in the demo tune and plays it through once. */
    public void loadDemo() {
        clearAll();
        for (int c = 0; c < DEMO.length; c++) {
            for (int i = 0; i < DEMO[c].length; i += 2) {
                Length length = switch (DEMO[c][i + 1]) {
                    case 6 -> Length.EIGHTH;
                    case 12 -> Length.QUARTER;
                    case 24 -> Length.HALF;
                    default -> Length.WHOLE;
                };
                channels.get(c).add(new MusicNote(length, DEMO[c][i], c == 0 ? Voice.HARP : Voice.BASS));
            }
        }
        once = true;
    }

    /** The music as packed notes, channel by channel, for a disc. */
    public List<List<Integer>> score() {
        return channels.stream().map(ch -> ch.stream().map(MusicNote::pack).toList()).toList();
    }

    /** Replaces the music with a disc's. */
    public void load(List<List<Integer>> score) {
        clearAll();
        for (int c = 0; c < Math.min(CHANNELS, score.size()); c++) {
            for (int packed : score.get(c)) {
                MusicNote n = MusicNote.unpack(packed);
                if (n != null) {
                    add(c, n);
                }
            }
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        boolean signal = level.hasNeighborSignal(worldPosition);
        if (signal && !powered) {
            once = true;
            restart();
        }
        if (signal != powered) {
            powered = signal;
            setChanged();
        }
        boolean looping = in.power() >= LOOP_POWER;
        if (!looping && !once) {
            restart();
            return;
        }
        for (int c = 0; c < CHANNELS; c++) {
            if (delay[c] > 0) {
                delay[c]--;
            }
        }
        if (finished()) {
            restart();
            once = false;
            if (!looping) {
                return;
            }
        }
        for (int c = 0; c < CHANNELS; c++) {
            List<MusicNote> notes = channels.get(c);
            if (delay[c] == 0 && index[c] < notes.size()) {
                MusicNote n = notes.get(index[c]++);
                if (!n.rest()) {
                    n.play(level, worldPosition);
                }
                delay[c] = n.length().ticks;
            }
        }
    }

    /* Every channel through its notes, the last of them sounded out */
    private boolean finished() {
        for (int c = 0; c < CHANNELS; c++) {
            if (delay[c] > 0 || index[c] < channels.get(c).size()) {
                return false;
            }
        }
        return true;
    }

    private void restart() {
        Arrays.fill(index, 0);
        Arrays.fill(delay, 0);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MusicBoxMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        for (int c = 0; c < CHANNELS; c++) {
            if (!channels.get(c).isEmpty()) {
                out.putIntArray("channel_" + c, channels.get(c).stream().mapToInt(MusicNote::pack).toArray());
            }
        }
        out.putBoolean("once", once);
        out.putBoolean("powered", powered);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        for (int c = 0; c < CHANNELS; c++) {
            List<MusicNote> notes = channels.get(c);
            notes.clear();
            for (int packed : in.getIntArray("channel_" + c).orElse(new int[0])) {
                MusicNote n = MusicNote.unpack(packed);
                if (n != null && notes.size() < MAX_NOTES) {
                    notes.add(n);
                }
            }
        }
        once = in.getBooleanOr("once", false);
        powered = in.getBooleanOr("powered", false);
    }
}
