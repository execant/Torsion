/*
 * Power bus block: shares its controller's input over every output side
 * of the bus, then gears each side up or down by the gear unit it holds
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.Arrays;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Sides are indexed by {@link Direction#get2DDataValue()}: south, west, north, east. */
public final class PowerBusBlockEntity extends DriveBlockEntity implements MenuProvider {
    private static final int[] UNITS = {2, 4, 8, 16};

    /* Menu data */
    static final int MODES = 0;
    static final int SIDES = 1;
    static final int DATA = 2;

    /** A gear unit's ratio and material. */
    public record Gear(int ratio, ShaftMaterial material) {
    }

    private final SimpleContainer gears = new SimpleContainer(4) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return gear(stack) != null;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            PowerBusBlockEntity.this.setChanged();
            if (level != null && !level.isClientSide()) {
                sync();
            }
        }
    };

    /* Bit i set: side i multiplies speed rather than torque */
    private int modes;
    private @Nullable BlockPos controller;
    private @Nullable Direction inputSide;
    private final Drive[] out = new Drive[4];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            BusControllerBlockEntity c = controller();
            return switch (i) {
                case MODES -> modes;
                case SIDES -> c == null ? 0 : c.sides();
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

    public PowerBusBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.POWER_BUS.get(), pos, state);
        Arrays.fill(out, Drive.NONE);
    }

    /** The gear unit {@code stack} is, or null. */
    public static @Nullable Gear gear(ItemStack stack) {
        for (ShaftMaterial m : ShaftMaterial.values()) {
            for (int r : UNITS) {
                GearPart part = GearPart.unit(r);
                if (part.registered(m) && stack.is(TorsionItems.part(part, m))) {
                    return new Gear(r, m);
                }
            }
        }
        return null;
    }

    public SimpleContainer gears() {
        return gears;
    }

    public @Nullable Gear gear(Direction side) {
        return gear(gears.getItem(side.get2DDataValue()));
    }

    public boolean speedMode(Direction side) {
        return (modes >> side.get2DDataValue() & 1) != 0;
    }

    public void toggleMode(Direction side) {
        modes ^= 1 << side.get2DDataValue();
        setChanged();
    }

    public boolean canInsert(Direction side) {
        return side.getAxis().isHorizontal() && gears.getItem(side.get2DDataValue()).isEmpty();
    }

    public void insert(Direction side, ItemStack gear) {
        gears.setItem(side.get2DDataValue(), gear);
    }

    void join(BlockPos c, Direction side) {
        if (!c.equals(controller) || side != inputSide) {
            controller = c;
            inputSide = side;
            setChanged();
        }
    }

    void leave(BlockPos c) {
        if (c.equals(controller)) {
            controller = null;
            inputSide = null;
        }
    }

    /* Whether a live controller other than {@code c} already drives this block */
    boolean claimedByOther(BlockPos c) {
        return controller != null && !controller.equals(c)
                && level.getBlockEntity(controller) instanceof BusControllerBlockEntity o && o.drives(worldPosition);
    }

    private @Nullable BusControllerBlockEntity controller() {
        if (controller == null || level == null
                || !(level.getBlockEntity(controller) instanceof BusControllerBlockEntity c)
                || !c.drives(worldPosition)) {
            return null;
        }
        return c;
    }

    /* Whether power can leave through {@code side}: a gear, not the way in, not into the bus or a disengaged clutch */
    private boolean canOutput(Direction side) {
        if (side == inputSide || gear(side) == null) {
            return false;
        }
        BlockPos n = worldPosition.relative(side);
        BlockEntity be = level.getBlockEntity(n);
        if (be instanceof ClutchBlockEntity clutch) {
            return level.hasNeighborSignal(n) != clutch.inverted();
        }
        return !(be instanceof PowerBusBlockEntity) && !(be instanceof BusControllerBlockEntity);
    }

    int outputSides() {
        int n = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (canOutput(d)) {
                n++;
            }
        }
        return n;
    }

    /** {@code base} shared over {@code sides} and geared by {@code ratio}, up in speed or in torque. */
    static Drive geared(Drive base, int sides, int ratio, boolean speed) {
        long torque = base.torque() / Math.max(sides, 1);
        long omega = base.omega();
        if (speed) {
            torque /= ratio;
            omega *= ratio;
        } else {
            torque *= ratio;
            omega /= ratio;
        }
        if (torque <= 0 || omega <= 0) {
            return Drive.NONE;
        }
        return new Drive((int) Math.min(torque, Drive.LIMIT), (int) Math.min(omega, Drive.LIMIT));
    }

    @Override
    protected void tick(ServerLevel level) {
        BusControllerBlockEntity c = controller();
        Drive shown = Drive.NONE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int i = d.get2DDataValue();
            out[i] = c == null || !canOutput(d) ? Drive.NONE : side(level, d, c);
            if (shown.isZero()) {
                shown = out[i];
            }
        }
        setOutput(shown);
    }

    /* A gear unit past its material's limits breaks, but only with something there to drive */
    private Drive side(ServerLevel level, Direction d, BusControllerBlockEntity c) {
        Gear g = gear(d);
        Drive drive = geared(c.output(), c.sides(), g.ratio(), speedMode(d));
        if (level.getBlockEntity(worldPosition.relative(d)) != null
                && (g.material().failsBySpeed(drive.omega()) || g.material().failsByTorque(drive.torque()))) {
            gears.setItem(d.get2DDataValue(), ItemStack.EMPTY);
            for (int k = 0; k < 3; k++) {
                level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, 2.0F, 1.0F);
            }
            return Drive.NONE;
        }
        return drive;
    }

    @Override
    public Drive driveAt(Direction face) {
        return face.getAxis().isHorizontal() ? out[face.get2DDataValue()] : Drive.NONE;
    }

    /** Torque the controller needs for what this block drives, through each side's gear unit. */
    double load(Load walk) {
        double sum = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (canOutput(d)) {
                Gear g = gear(d);
                double need = walk.next(level, worldPosition, d);
                sum += speedMode(d) ? need * g.ratio() : need / g.ratio();
            }
        }
        return sum;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        BusControllerBlockEntity c = controller();
        if (c != null && !driveAt(face).isZero()) {
            walk.next(level, c.getBlockPos(), c.facing());
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, gears);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new PowerBusMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, gears.getItems());
        out.putInt("modes", modes);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        NonNullList<ItemStack> items = NonNullList.withSize(4, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        for (int i = 0; i < 4; i++) {
            gears.getItems().set(i, items.get(i));
        }
        modes = in.getIntOr("modes", 0) & 0xF;
    }
}
