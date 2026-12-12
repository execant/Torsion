/*
 * Fractionator: refines ethanol and six dusts into jet fuel under
 * pressure, driven from below
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;

public final class FractionatorBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort, Gauged {
    static final int MIN_SPEED = 8192;
    static final long MIN_POWER = 65536;
    static final Duration DURATION = new Duration(800, 40);
    public static final int ETHANOL_CAPACITY = 16_000;
    public static final int FUEL_CAPACITY = 240_000;
    static final int ETHANOL_PER_BATCH = 250;
    /* Jet fuel a batch makes at a yield of 1 */
    private static final int LEAST_FUEL = 1000;
    private static final int MOST_FUEL = 2200;
    /* Ingredients a batch uses up, on average */
    private static final float CONSUMED = 1.5F;

    /** Pressure in kPa; the yield is best at the top. */
    public static final int MAX_PRESSURE = 1000;
    private static final int AMBIENT = 101;
    private static final int PRESSURE_TICKS = 20;

    /* Yield against pressure, joined by straight lines */
    private static final int[] PRESSURES = {0, 100, 180, 500, 720, 850, 1000};
    private static final double[] YIELDS = {0.01, 0.05, 0.1, 0.4, 1, 1.5, 2.5};

    public static final int INGREDIENTS = 6;
    /** Slot of the ghast tear, a solvent that is never used up. */
    public static final int SOLVENT = INGREDIENTS;
    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, SOLVENT};

    /* Menu data; jet fuel goes in tens of mB to fit */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int ETHANOL = 2;
    public static final int FUEL = 3;
    public static final int PRESSURE = 4;
    static final int DATA = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final int[] torques = new int[PRESSURE_TICKS];
    private int ethanol;
    private int fuel;
    private int pressure;
    private int ticks;
    private int age;

    private final IntTank ethanolTank = new IntTank(TorsionFluids.ETHANOL.source(), () -> ETHANOL_CAPACITY,
            () -> ethanol, n -> ethanol = n, this::setChanged);
    private final IntTank fuelTank = IntTank.output(TorsionFluids.JET_FUEL.source(), () -> FUEL_CAPACITY,
            () -> fuel, n -> fuel = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
                case ETHANOL -> ethanol;
                case FUEL -> fuel / 10;
                case PRESSURE -> pressure;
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

    public FractionatorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FRACTIONATOR.get(), pos, state);
    }

    /** How much of a jet fuel unit a batch makes at {@code p} kPa. */
    public static double yieldAt(int p) {
        if (p <= PRESSURES[0]) {
            return YIELDS[0];
        }
        for (int i = 1; i < PRESSURES.length; i++) {
            if (p <= PRESSURES[i]) {
                double f = (double) (p - PRESSURES[i - 1]) / (PRESSURES[i] - PRESSURES[i - 1]);
                return YIELDS[i - 1] + f * (YIELDS[i] - YIELDS[i - 1]);
            }
        }
        return YIELDS[YIELDS.length - 1];
    }

    /** How much {@code stack} counts when picking which ingredient a batch uses up, or 0 for none. */
    static float weight(ItemStack stack) {
        if (stack.is(Items.BLAZE_POWDER) || stack.is(TorsionItems.TAR.get())) {
            return 1.5F;
        }
        if (stack.is(TorsionItems.COAL_DUST.get())) {
            return 1;
        }
        if (stack.is(Items.MAGMA_CREAM)) {
            return 0.75F;
        }
        if (stack.is(Tags.Items.DYES_PINK)) {
            return 0.5F;
        }
        return stack.is(TorsionItems.NETHERRACK_DUST.get()) ? 2 : 0;
    }

    public int ethanol() {
        return ethanol;
    }

    public int fuel() {
        return fuel;
    }

    public int pressure() {
        return pressure;
    }

    public int signal() {
        return (int) (yieldAt(pressure) / YIELDS[YIELDS.length - 1] * 15);
    }

    /* Ethanol comes in at the sides, jet fuel leaves at the top */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        if (side == Direction.UP) {
            return fuelTank;
        }
        return side != null && side.getAxis().isHorizontal() ? ethanolTank : null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        torques[age % PRESSURE_TICKS] = in.torque();
        if (++age % PRESSURE_TICKS == 0) {
            updatePressure(level.getRandom());
        }
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            if (!ready()) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            batch(level.getRandom());
        }
    }

    /* Torque presses it up toward a level of its own; idle, it falls back eight times as fast */
    private void updatePressure(RandomSource r) {
        int sum = 0;
        for (int t : torques) {
            sum += t;
        }
        int torque = sum / PRESSURE_TICKS;
        int dp = pressure - AMBIENT;
        int fall = Integer.signum(dp) * Math.max(1, Math.abs(dp / 16));
        int target = pressure - (torque > 0 ? fall : 8 * fall);
        if (torque > 0) {
            target = (int) (target + 1.8 * Math.sqrt(torque));
        }
        target = Math.min(target, MAX_PRESSURE);
        if (pressure < target) {
            pressure += Math.max(1, Math.min(6 + r.nextIntBetweenInclusive(-13, 13), (target - pressure) / 4));
        } else {
            pressure = target;
        }
        setChanged();
    }

    private boolean ready() {
        if (fuel + MOST_FUEL >= FUEL_CAPACITY || ethanol < ETHANOL_PER_BATCH
                || !items.get(SOLVENT).is(Items.GHAST_TEAR)) {
            return false;
        }
        for (int i = 0; i < INGREDIENTS; i++) {
            if (weight(items.get(i)) == 0 || heldElsewhere(items.get(i), i)) {
                return false;
            }
        }
        return true;
    }

    /* Whether a slot other than {@code slot} holds the item of {@code stack} */
    private boolean heldElsewhere(ItemStack stack, int slot) {
        for (int i = 0; i < INGREDIENTS; i++) {
            if (i != slot && items.get(i).is(stack.getItem())) {
                return true;
            }
        }
        return false;
    }

    /* One ingredient goes for certain, picked by weight, and a second one time in two */
    private void batch(RandomSource r) {
        List<Integer> left = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5));
        for (float use = CONSUMED; use > 0 && !left.isEmpty(); use--) {
            float total = 0;
            for (int i : left) {
                total += weight(items.get(i));
            }
            float pick = r.nextFloat() * total;
            int k = 0;
            while (k < left.size() - 1 && (pick -= weight(items.get(left.get(k)))) >= 0) {
                k++;
            }
            int slot = left.remove(k);
            if (use >= 1 || r.nextFloat() < use) {
                items.get(slot).shrink(1);
            }
        }
        ethanol -= ETHANOL_PER_BATCH;
        fuel += (int) (yieldAt(pressure) * r.nextIntBetweenInclusive(LEAST_FUEL, MOST_FUEL));
        setChanged();
    }

    /** Pours an ethanol bucket in or draws a jet fuel bucket out; false if neither. */
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        int added = Tank.pour(stack, TorsionFluids.ETHANOL.bucket().get(), ethanol, ETHANOL_CAPACITY);
        if (added > 0) {
            ethanol += added;
            Tank.swap(player, hand, stack, Items.BUCKET);
        } else if (Tank.draw(stack, fuel)) {
            fuel -= Tank.BUCKET;
            Tank.swap(player, hand, stack, TorsionFluids.JET_FUEL.bucket().get());
        } else {
            return false;
        }
        setChanged();
        return true;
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

    /* Each ingredient has one slot: an empty one only while no other holds it */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SOLVENT) {
            return stack.is(Items.GHAST_TEAR);
        }
        return weight(stack) > 0 && (items.get(slot).is(stack.getItem())
                || items.get(slot).isEmpty() && !heldElsewhere(stack, slot));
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
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new FractionatorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ethanol", ethanol);
        out.putInt("fuel", fuel);
        out.putInt("pressure", pressure);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ethanol = Math.clamp(in.getIntOr("ethanol", 0), 0, ETHANOL_CAPACITY);
        fuel = Math.clamp(in.getIntOr("fuel", 0), 0, FUEL_CAPACITY);
        pressure = Math.clamp(in.getIntOr("pressure", 0), 0, MAX_PRESSURE);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public void gauge(Consumer<Component> out) {
        Drive in = input();
        if (in.omega() >= MIN_SPEED && in.power() >= MIN_POWER) {
            out.accept(PowerGaugeItem.line("yield", String.format(Locale.ROOT, "%.1f", 100 * yieldAt(pressure))));
        }
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }
}
