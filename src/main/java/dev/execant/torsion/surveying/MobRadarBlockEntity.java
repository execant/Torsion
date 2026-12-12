/*
 * Mob radar: driven from below, it reaches 8 blocks out at 8 kW and a
 * block further for every kW past that, up to 256, over the whole
 * height of the world; its screen maps what lives there
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import java.util.List;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public final class MobRadarBlockEntity extends DriveBlockEntity implements Ranged, MenuProvider {
    static final long MIN_POWER = 8192;
    static final int BASE_RANGE = 8;
    /* Watts for each block past the base range */
    static final int FALLOFF = 1024;
    public static final int MAX_RANGE = 256;

    private int range;
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return range;
        }

        @Override
        public void set(int i, int v) {
        }

        @Override
        public int getCount() {
            return 1;
        }
    };

    public MobRadarBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.MOB_RADAR.get(), pos, state);
    }

    @Override
    public int range() {
        return range;
    }

    static int range(Drive in) {
        if (in.power() < MIN_POWER) {
            return 0;
        }
        return (int) Math.min(BASE_RANGE + (in.power() - MIN_POWER) / FALLOFF, MAX_RANGE);
    }

    /** The column the radar covers at {@code range}, from the bottom of the world to the top. */
    public static AABB zone(Level level, BlockPos pos, int range) {
        return new AABB(pos.getX() - range, level.getMinY(), pos.getZ() - range, pos.getX() + 1 + range,
                level.getMaxY() + 1, pos.getZ() + 1 + range);
    }

    /** What the radar shows: mobs and players, alive and not spectating. */
    public static List<LivingEntity> seen(Level level, BlockPos pos, int range) {
        return level.getEntitiesOfClass(LivingEntity.class, zone(level, pos, range),
                e -> (e instanceof Mob || e instanceof Player) && EntitySelector.NO_SPECTATORS.test(e));
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        range = range(in);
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
        return new MobRadarMenu(id, inv, this, worldPosition, data);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
