/*
 * Player detector: driven from below, it watches a cube round itself
 * as wide as its power allows, and after a reaction time that shortens
 * with speed it powers every side for as long as a player is there
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import java.util.Locale;
import java.util.function.Consumer;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class PlayerDetectorBlockEntity extends DriveBlockEntity implements Ranged, MenuProvider, Gauged {
    /* Watts for each block of range */
    static final int FALLOFF = 128;
    public static final int MAX_RANGE = 64;
    /* Reaction time: BASE ticks less one for every SPEED rad/s */
    static final int BASE = 100;
    static final int SPEED = 32;

    public static final int DATA = 4;
    public static final int SET = 0;
    public static final int RANGE = 1;
    public static final int REACTION = 2;
    public static final int ACTIVE = 3;

    private int set = MAX_RANGE;
    private int range;
    private int reaction = BASE;
    private int seen;
    private boolean active;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case SET -> set;
                case RANGE -> range;
                case REACTION -> reaction;
                default -> active ? 1 : 0;
            };
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public PlayerDetectorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PLAYER_DETECTOR.get(), pos, state);
    }

    public boolean active() {
        return active;
    }

    @Override
    public int range() {
        return range;
    }

    public void setRange(int blocks) {
        set = Math.clamp(blocks, 0, MAX_RANGE);
        setChanged();
    }

    static int range(Drive in) {
        return (int) Math.min(in.power() / FALLOFF, MAX_RANGE);
    }

    static int reaction(Drive in) {
        return Math.max(1, BASE - in.omega() / SPEED);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        range = Math.min(range(in), set);
        reaction = reaction(in);
        boolean now = false;
        if (in.power() > 0 && !level.getEntitiesOfClass(Player.class, new AABB(worldPosition).inflate(range),
                EntitySelector.NO_SPECTATORS).isEmpty()) {
            now = ++seen >= reaction;
        } else {
            seen = 0;
        }
        if (now != active) {
            active = now;
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new PlayerDetectorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("range", set);
        out.putBoolean("active", active);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        set = Math.clamp(in.getIntOr("range", MAX_RANGE), 0, MAX_RANGE);
        active = in.getBooleanOr("active", false);
    }

    @Override
    public void gauge(Consumer<Component> out) {
        out.accept(PowerGaugeItem.line("reaction", String.format(Locale.ROOT, "%.2f", reaction(input()) / 20F)));
    }

    @Override
    public int maxRange() {
        return range(input());
    }
}
