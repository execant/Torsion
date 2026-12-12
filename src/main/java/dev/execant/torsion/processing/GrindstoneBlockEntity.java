/*
 * Grindstone: a water-fed wheel that hones the wear out of blades and
 * tools, a little less each time
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GrindstoneBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort {
    static final int MIN_TORQUE = 256;
    static final long MIN_POWER = 16384;
    static final Duration DURATION = new Duration(80, 6);
    public static final int CAPACITY = 1000;
    /** Water a point of wear takes. */
    public static final int WATER_PER_POINT = 100;

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int WATER = 2;
    static final int DATA = 3;

    private static final int[] SLOTS = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private int ticks;
    private int water;
    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
                case WATER -> water;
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

    public GrindstoneBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.GRINDSTONE.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(GrindstoneBlock.FACING);
    }

    public int water() {
        return water;
    }

    /** Whether {@code stack} is a blade or tool the wheel can hone. */
    public static boolean hones(ItemStack stack) {
        return stack.isDamageableItem() && stack.has(DataComponents.TOOL);
    }

    /**
     * Points of honing left in {@code stack}: twice its durability at first,
     * one fewer each point honed.
     */
    public static int honesLeft(ItemStack stack) {
        return stack.getOrDefault(TorsionComponents.HONES_LEFT.get(), 2 * stack.getMaxDamage());
    }

    /**
     * The least wear {@code stack} can be honed down to: none at first, then
     * a point more for every two honed.
     */
    public static int floor(ItemStack stack) {
        return stack.getMaxDamage() - (honesLeft(stack) + 1) / 2;
    }

    private boolean canHone() {
        ItemStack tool = items.get(0);
        return water >= WATER_PER_POINT && hones(tool) && tool.getDamageValue() > floor(tool);
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == facing() ? null : tank;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        if (in.torque() < MIN_TORQUE || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            if (!canHone()) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            hone();
        }
    }

    private void hone() {
        ItemStack tool = items.get(0);
        tool.set(TorsionComponents.HONES_LEFT.get(), honesLeft(tool) - 1);
        tool.setDamageValue(tool.getDamageValue() - 1);
        water -= WATER_PER_POINT;
        setChanged();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing() ? MIN_TORQUE : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return hones(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    /* Hoppers take a tool once it is as sharp as it will get */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return stack.getDamageValue() <= floor(stack);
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
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new GrindstoneMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
        out.putInt("water", water);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
    }
}
