/*
 * Selector clutch: one input, an output face for each redstone level
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.Arrays;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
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
import org.jspecify.annotations.Nullable;

public final class SelectorClutchBlockEntity extends DriveBlockEntity implements MenuProvider {
    public static final int LEVELS = 16;
    /* A level never set sends power straight through */
    private static final int IN_LINE = -1;

    private final int[] table = new int[LEVELS];
    private Direction out;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return side(i).ordinal();
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return LEVELS;
        }
    };

    public SelectorClutchBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SELECTOR_CLUTCH.get(), pos, state);
        Arrays.fill(table, IN_LINE);
        out = inFace().getOpposite();
    }

    public Direction inFace() {
        return getBlockState().getValue(SelectorClutchBlock.INPUT);
    }

    /** The face power leaves by; the input face itself means nowhere. */
    public Direction out() {
        return out;
    }

    public Direction side(int level) {
        return table[level] == IN_LINE ? inFace().getOpposite() : Direction.from3DDataValue(table[level]);
    }

    /** Steps the face for a redstone level through down, up, north, south, west, east. */
    public void cycle(int level) {
        table[level] = (side(level).get3DDataValue() + 1) % 6;
        setChanged();
    }

    private void setOut(Direction d) {
        if (d != out) {
            out = d;
            setChanged();
            sync();
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, inFace());
        setInput(in);
        setOut(side(level.getDirectSignalTo(worldPosition)));
        setOutput(out == inFace() ? Drive.NONE : in);
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == inFace() && out != inFace() ? walk.next(level, worldPosition, out) : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == out && out != inFace()) {
            walk.next(level, worldPosition, inFace());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == out ? output() : Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.torsion.selector_clutch");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SelectorClutchMenu(id, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput o) {
        super.saveAdditional(o);
        o.putIntArray("table", table);
        o.putInt("out", out.get3DDataValue());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int[] saved = in.getIntArray("table").orElse(new int[0]);
        for (int i = 0; i < LEVELS; i++) {
            table[i] = i < saved.length && saved[i] >= IN_LINE && saved[i] < 6 ? saved[i] : IN_LINE;
        }
        out = Direction.from3DDataValue(in.getIntOr("out", inFace().getOpposite().get3DDataValue()));
    }
}
