/*
 * Protection dome: a sphere of force about the block, driven from
 * below. Past its least power it reaches 2 blocks and one more for
 * each step of power over that, no farther than 128 or than the radius
 * it is set to. Anything above it that stops light, as high as that
 * radius, keeps it down altogether.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.UUID;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class DomeBlockEntity extends DriveBlockEntity implements Ranged, MenuProvider {
    public static final int MAX_RANGE = 128;
    static final int BASE_RANGE = 2;
    static final int SPARKS = 4;

    public static final int SET = 0;
    public static final int REACH = 1;
    public static final int CLEAR = 2;
    public static final int DATA = 3;

    private int set = MAX_RANGE;
    private int reach;
    private boolean clear = true;
    /* The radius in force, kept on the client for drawing the sphere */
    private int radius;
    protected @Nullable UUID placer;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case SET -> set;
                case REACH -> reach;
                case CLEAR -> clear ? 1 : 0;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    protected DomeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    abstract long minPower();

    abstract int falloff();

    abstract ParticleOptions spark();

    /** The sphere's colour, opaque. */
    public abstract int colour();

    /** Acts on what the field holds, {@code radius} blocks out. */
    abstract void guard(ServerLevel level, long power, int radius);

    void placer(UUID id) {
        placer = id;
        setChanged();
    }

    public int radius() {
        return radius;
    }

    public void setRange(int blocks) {
        set = Math.clamp(blocks, 0, MAX_RANGE);
        setChanged();
    }

    /** How far {@code power} holds its field out, before its setting and anything over it. */
    public int reach(long power) {
        if (power < minPower()) {
            return 0;
        }
        return (int) Math.min(BASE_RANGE + (power - minPower()) / falloff() + boost(), MAX_RANGE);
    }

    /** Blocks of reach it has over what its power gives. */
    int boost() {
        return 0;
    }

    private boolean clear(Level level) {
        for (int i = 1; i <= set; i++) {
            if (level.getBlockState(worldPosition.above(i)).getLightDampening() > 0) {
                return false;
            }
        }
        return true;
    }

    Vec3 centre() {
        return Vec3.atCenterOf(worldPosition);
    }

    AABB box(int r) {
        return new AABB(worldPosition).inflate(r);
    }

    double distance(Entity e) {
        return e.position().distanceTo(centre());
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        clear = clear(level);
        reach = clear ? reach(in.power()) : 0;
        int r = Math.min(set, reach);
        if (r != radius) {
            radius = r;
            setChanged();
            sync();
        }
        if (in.power() < minPower()) {
            return;
        }
        RandomSource rand = level.getRandom();
        for (int i = 0; i < SPARKS; i++) {
            level.sendParticles(spark(), worldPosition.getX() + rand.nextDouble(),
                    worldPosition.getY() + rand.nextDouble() - 0.5, worldPosition.getZ() + rand.nextDouble(), 0,
                    rand.nextDouble() - 0.5, rand.nextDouble(), rand.nextDouble() - 0.5, 1);
        }
        if (radius > 0) {
            guard(level, in.power(), radius);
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
        return new DomeMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("range", set);
        out.putInt("radius", radius);
        if (placer != null) {
            out.store("placer", UUIDUtil.CODEC, placer);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        set = Math.clamp(in.getIntOr("range", MAX_RANGE), 0, MAX_RANGE);
        radius = in.getIntOr("radius", 0);
        placer = in.read("placer", UUIDUtil.CODEC).orElse(null);
    }

    @Override
    public int range() {
        return radius();
    }

    @Override
    public int maxRange() {
        return reach(input().power());
    }
}
