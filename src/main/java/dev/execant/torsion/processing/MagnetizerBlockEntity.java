/*
 * Magnetizer: charges a shaft core a microtesla at a time while it turns
 * fast enough and its redstone signal alternates
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.RedstoneCycle;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class MagnetizerBlockEntity extends DriveBlockEntity implements Cycled, MenuProvider, Upgradeable {
    static final int MIN_SPEED = 2048;
    static final long MIN_POWER = 16384;
    private static final int MIN_TICKS = 2;

    /* Menu data */
    static final int PROGRESS = 0;
    static final int NEEDED = 1;
    static final int CORE = 2;
    static final int STATE = 3;
    static final int DATA = 4;

    /* Values of STATE */
    static final int RUNNING = 0;
    static final int NO_CORE = 1;
    static final int NO_POWER = 2;
    static final int STEADY = 3;

    private final SimpleContainer slot = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize(ItemStack stack) {
            Charge c = charge(stack);
            return c != null && c.stacks ? stack.getMaxStackSize() : 1;
        }

        @Override
        public boolean canPlaceItem(int i, ItemStack stack) {
            return charge(stack) != null;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            MagnetizerBlockEntity.this.setChanged();
        }
    };
    private final RedstoneCycle redstone = new RedstoneCycle();
    private int ticks;
    private int state = NO_CORE;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> operationTicks(input().omega());
                case CORE -> Math.min(Short.MAX_VALUE, magnetization(slot.getItem(0)));
                case STATE -> state;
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

    public MagnetizerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.MAGNETIZER.get(), pos, state);
    }

    public static int magnetization(ItemStack stack) {
        return stack.getOrDefault(TorsionComponents.MAGNETIZATION, 0);
    }

    public static void magnetize(ItemStack stack, int ut) {
        if (ut > 0) {
            stack.set(TorsionComponents.MAGNETIZATION, ut);
        } else {
            stack.remove(TorsionComponents.MAGNETIZATION);
        }
    }

    /**
     * How an item takes a charge: one in {@code odds} operations adds a
     * microtesla, up to one per {@code speedPerUt} rad/s, at {@code minSpeed}
     * or faster; only items that {@code stacks} are charged more than one
     * at a time.
     */
    record Charge(int odds, int speedPerUt, int minSpeed, boolean stacks) {
    }

    /** How {@code stack} takes a charge, or null if it takes none. */
    static @Nullable Charge charge(ItemStack stack) {
        if (stack.is(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.STEEL).get())) {
            return new Charge(2, 2, 0, false);
        }
        if (stack.is(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.TUNGSTEN).get())) {
            return new Charge(1, 2, 0, false);
        }
        if (stack.is(TorsionItems.magnetostaticUpgrade(2))) {
            return new Charge(4, 1, 32768, true);
        }
        return null;
    }

    /** Whether {@code stack} is a shaft core that takes a charge. */
    public static boolean core(ItemStack stack) {
        Charge c = charge(stack);
        return c != null && !c.stacks;
    }

    static boolean charges(ItemStack stack) {
        return charge(stack) != null;
    }

    /** Ticks between operations at {@code omega} rad/s. */
    static int operationTicks(int omega) {
        double t = 400 - 20 * (Math.log(Math.max(omega, 1)) / Math.log(2));
        return (int) Math.max(MIN_TICKS, t);
    }

    public Direction facing() {
        return getBlockState().getValue(MagnetizerBlock.FACING);
    }

    public Container slot() {
        return slot;
    }

    public int signal() {
        return charges(slot.getItem(0)) ? 0 : 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        ItemStack stack = slot.getItem(0);
        Charge c = charge(stack);
        state = c == null ? NO_CORE : RUNNING;
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER || c != null && in.omega() < c.minSpeed) {
            ticks = 0;
            state = state == NO_CORE ? NO_CORE : NO_POWER;
            return;
        }
        redstone.update(level, worldPosition);
        if (!redstone.alternating()) {
            state = state == NO_CORE ? NO_CORE : STEADY;
            return;
        }
        if (++ticks < operationTicks(in.omega())) {
            return;
        }
        ticks = 0;
        if (state == RUNNING && level.getRandom().nextInt(c.odds) == 0) {
            int ut = magnetization(stack);
            if (ut < in.omega() / c.speedPerUt) {
                magnetize(stack, ut + 1);
                slot.setChanged();
            }
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (redstone.clock() || !upgrade.is(TorsionItems.REDSTONE_UPGRADE)) {
            return false;
        }
        redstone.clock(true);
        setChanged();
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, slot);
        if (redstone.clock()) {
            Upgradeable.drop(level, pos, TorsionItems.REDSTONE_UPGRADE);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MagnetizerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, slot.getItems());
        out.putInt("ticks", ticks);
        out.putBoolean("clock", redstone.clock());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        slot.setItem(0, items.get(0));
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        redstone.clock(in.getBooleanOr("clock", false));
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return operationTicks(input().omega());
    }
}
