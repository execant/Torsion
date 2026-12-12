/*
 * Bucket filler: fills the containers it holds from its tank, or empties
 * them into it, on power from any side
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class BucketFillerBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort {
    static final int MIN_TORQUE = 1;
    static final int MIN_SPEED = 512;
    static final long MIN_POWER = 2048;
    static final Duration DURATION = new Duration(200, 20);
    public static final int CAPACITY = 24000;
    public static final int SIZE = 18;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    /* Menu data */
    public static final int AMOUNT = 0;
    public static final int FILLING = 1;
    static final int DATA = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private boolean filling = true;
    private int ticks;

    private final IntTank in = IntTank.anyOf(f -> true, () -> fluid, f -> fluid = f, () -> CAPACITY, () -> amount,
            this::setAmount, this::setChanged);
    private final IntTank out = IntTank.output(() -> fluid, () -> CAPACITY, () -> amount, this::setAmount,
            this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == AMOUNT ? amount : filling ? 1 : 0;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public BucketFillerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BUCKET_FILLER.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    public Fluid fluid() {
        return fluid;
    }

    public boolean filling() {
        return filling;
    }

    public void toggleMode() {
        filling = !filling;
        setChanged();
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    /** Whether {@code stack} is something it can fill or empty. */
    public static boolean holdsFluid(ItemStack stack) {
        return !stack.isEmpty() && ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM) != null;
    }

    private static @Nullable FluidResource contents(ResourceHandler<FluidResource> c) {
        for (int i = 0; i < c.size(); i++) {
            if (!c.getResource(i).isEmpty()) {
                return c.getResource(i);
            }
        }
        return null;
    }

    private static boolean full(ItemStack stack) {
        ResourceHandler<FluidResource> c = ItemAccess.forStack(stack).getCapability(Capabilities.Fluid.ITEM);
        return c != null && contents(c) != null;
    }

    /* The container in {@code slot}, one item of it at a time; what it turns into goes back among the slots */
    private @Nullable ResourceHandler<FluidResource> container(ResourceHandler<ItemResource> slots, int slot) {
        return items.get(slot).isEmpty() ? null
                : ItemAccess.forHandlerIndex(slots, slot).oneByOne().getCapability(Capabilities.Fluid.ITEM);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.torque() < MIN_TORQUE || in.omega() < MIN_SPEED || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        if (++ticks < DURATION.ticks(in.omega())) {
            return;
        }
        ticks = 0;
        if (filling) {
            fillAll();
        } else {
            emptyOne();
        }
    }

    /* Every empty container takes what it holds */
    private void fillAll() {
        ResourceHandler<ItemResource> slots = VanillaContainerWrapper.of(this);
        for (int i = 0; i < SIZE && amount > 0; i++) {
            ResourceHandler<FluidResource> c = container(slots, i);
            if (c == null || contents(c) != null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int n = c.insert(FluidResource.of(fluid), amount, tx);
                if (n > 0) {
                    tx.commit();
                    setAmount(amount - n);
                    setChanged();
                }
            }
        }
    }

    /* One full container a cycle, if the tank has room for all of it */
    private void emptyOne() {
        ResourceHandler<ItemResource> slots = VanillaContainerWrapper.of(this);
        for (int i = 0; i < SIZE; i++) {
            ResourceHandler<FluidResource> c = container(slots, i);
            FluidResource r = c == null ? null : contents(c);
            if (r == null || amount > 0 && !r.getFluid().isSame(fluid)) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int n = c.extract(r, CAPACITY - amount, tx);
                if (n > 0) {
                    tx.commit();
                    fluid = r.getFluid();
                    setAmount(amount + n);
                    setChanged();
                    return;
                }
            }
        }
    }

    /* Pipes at its four sides: they feed it while it fills, and draw from it while it empties */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        if (side != null && side.getAxis().isVertical()) {
            return null;
        }
        return filling ? in : out;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return MIN_TORQUE;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, MIN_SPEED, MIN_POWER);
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
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return holdsFluid(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    /* Hoppers take out only what is done: full containers while filling, empty ones while emptying */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return full(stack) == filling;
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
        return new BucketFillerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putBoolean("filling", filling);
        out.putInt("ticks", ticks);
        if (amount > 0) {
            out.store("fluid", BuiltInRegistries.FLUID.byNameCodec(), fluid);
            out.putInt("amount", amount);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        filling = in.getBooleanOr("filling", true);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
