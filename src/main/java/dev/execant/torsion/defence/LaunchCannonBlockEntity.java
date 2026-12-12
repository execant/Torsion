/*
 * Launch cannon: driven from any side at once, the torques of shafts
 * turning together adding up, it fires once every 10 ticks from its
 * top, aimed either by azimuth, elevation and speed or at a point it
 * works the aim out for.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.function.Predicate;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class LaunchCannonBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, MenuProvider {
    public static final int SIZE = 11;
    static final int PERIOD = 10;
    static final long MIN_POWER = 65536;
    static final int MAX_ELEVATION = 90;
    /* Speeds are set in blocks a second */
    static final double TICKS_PER_SECOND = 20;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    /* What the menu sets, by index */
    public static final int AZIMUTH = 0;
    public static final int ELEVATION = 1;
    public static final int SPEED = 2;
    public static final int FUSE = 3;
    public static final int AIMED = 4;
    public static final int TARGET_X = 5;
    public static final int TARGET_Y = 6;
    public static final int TARGET_Z = 7;

    /* What the menu shows, by data slot; values past a short take two slots, low half first */
    public static final int MAX_SPEED = 5;
    public static final int MAX_ELEVATION_SLOT = 6;
    public static final int FUSED = 7;
    public static final int LOADED = 8;
    public static final int WIDE_TARGET_X = 9;
    public static final int WIDE_TARGET_Y = 11;
    public static final int WIDE_TARGET_Z = 13;
    public static final int WIDE_REACH = 15;
    public static final int DATA = 17;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    protected int azimuth;
    protected int elevation;
    protected int speed;
    protected int fuse;
    protected boolean aimed;
    protected BlockPos target = BlockPos.ZERO;
    private int count;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            Drive in = input();
            return switch (i) {
                case AZIMUTH -> azimuth;
                case ELEVATION -> elevation;
                case SPEED -> speed;
                case FUSE -> fuse;
                case AIMED -> aimed ? 1 : 0;
                case MAX_SPEED -> maxSpeed(in);
                case MAX_ELEVATION_SLOT -> Math.min(MAX_ELEVATION, maxElevation(in));
                case FUSED -> fused() ? 1 : 0;
                case LOADED -> loaded() >= 0 ? 1 : 0;
                default -> wide(i, in);
            };
        }

        private int wide(int i, Drive in) {
            int base = i - (i - WIDE_TARGET_X) % 2;
            int v = switch (base) {
                case WIDE_TARGET_X -> target.getX();
                case WIDE_TARGET_Y -> target.getY();
                case WIDE_TARGET_Z -> target.getZ();
                case WIDE_REACH -> (int) Math.min(reach(in), Integer.MAX_VALUE);
                default -> 0;
            };
            return i == base ? v & 0xFFFF : v >> 16;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    protected LaunchCannonBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Fastest it can be set to fire, in blocks a second. */
    abstract int maxSpeed(Drive in);

    abstract int maxElevation(Drive in);

    /** How far off a target may lie, in blocks across the ground. */
    abstract double reach(Drive in);

    /** Whether it takes a fuse setting. */
    abstract boolean fused();

    /** The slot it would fire from next, or -1. */
    abstract int loaded();

    /** Fires from {@code slot}, true if anything left the barrel. */
    abstract boolean fire(ServerLevel level, Drive in, int slot);

    /** Before firing in aimed mode, works out the speed, elevation and azimuth. */
    abstract void aim(Drive in);

    public int signal() {
        return 0;
    }

    public int speed() {
        return speed;
    }

    public int elevation() {
        return elevation;
    }

    /* Out of the top, from the middle of the block above */
    Vec3 muzzle() {
        return Vec3.atBottomCenterOf(worldPosition.above()).add(0, 0.5, 0);
    }

    /* The launch velocity per tick: elevation up from level, azimuth round from east toward south */
    Vec3 velocity() {
        double v = speed / TICKS_PER_SECOND;
        double up = Math.toRadians(elevation);
        double round = Math.toRadians(azimuth);
        return new Vec3(v * Math.cos(up) * Math.cos(round), v * Math.sin(up), v * Math.cos(up) * Math.sin(round));
    }

    boolean inReach(Drive in) {
        double dx = target.getX() - worldPosition.getX();
        double dz = target.getZ() - worldPosition.getZ();
        return Math.sqrt(dx * dx + dz * dz) <= reach(in);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        if (++count < PERIOD) {
            return;
        }
        count = 0;
        if (aimed) {
            if (!inReach(in)) {
                return;
            }
            aim(in);
        }
        int slot = loaded();
        if (slot >= 0 && fire(level, in, slot)) {
            setChanged();
        }
        volleyed(level);
    }

    /** After each firing time, whether or not anything was fired. */
    void volleyed(ServerLevel level) {
    }

    /** Takes a value typed into the menu, checked against what the drive allows. */
    public void set(int index, int value) {
        Drive in = input();
        switch (index) {
            case AZIMUTH -> azimuth = Math.floorMod(value, 360);
            case ELEVATION -> elevation = Math.clamp(value, 0, Math.min(MAX_ELEVATION, maxElevation(in)));
            case SPEED -> speed = Math.clamp(value, 0, maxSpeed(in));
            case FUSE -> fuse = Math.max(0, value);
            /* Only the TNT cannon, the one with a fuse, aims at a point */
            case AIMED -> aimed = value != 0 && fused();
            case TARGET_X -> target = new BlockPos(value, target.getY(), target.getZ());
            case TARGET_Y -> target = new BlockPos(target.getX(), value, target.getZ());
            case TARGET_Z -> target = new BlockPos(target.getX(), target.getY(), value);
            default -> {
                return;
            }
        }
        setChanged();
    }

    public boolean aimed() {
        return aimed;
    }

    public BlockPos target() {
        return target;
    }

    /** Takes {@code at} as its point if it aims at one, as the target designator sets it. */
    public boolean designate(BlockPos at) {
        if (!aimed) {
            return false;
        }
        target = at.immutable();
        setChanged();
        return true;
    }

    /** Switches between aiming by angle and at a point, true if now at a point. */
    public boolean switchAim() {
        set(AIMED, aimed ? 0 : 1);
        return aimed;
    }

    /* The first slot whose stack passes {@code ok}, or -1 */
    int first(Predicate<ItemStack> ok) {
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty() && ok.test(items.get(i))) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new LaunchCannonMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("azimuth", azimuth);
        out.putInt("elevation", elevation);
        out.putInt("speed", speed);
        out.putInt("fuse", fuse);
        out.putBoolean("aimed", aimed);
        out.store("target", BlockPos.CODEC, target);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        azimuth = in.getIntOr("azimuth", 0);
        elevation = in.getIntOr("elevation", 0);
        speed = in.getIntOr("speed", 0);
        fuse = in.getIntOr("fuse", 0);
        aimed = in.getBooleanOr("aimed", false);
        target = in.read("target", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return PERIOD;
    }
}
