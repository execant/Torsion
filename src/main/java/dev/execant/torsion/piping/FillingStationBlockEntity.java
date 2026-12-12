/*
 * Filling station: fills fuel tanks and jetpacks from its tank, faster
 * the faster its shaft turns; ethanol crystals and full containers top
 * the tank up, as do pipes on any side but the shaft's and the bottom
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.piping;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.FuelHolder;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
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
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class FillingStationBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider,
        FluidPort {
    static final long MIN_POWER = 1024;
    public static final int CAPACITY = 32000;
    public static final int PER_CRYSTAL = 1000;

    /* Slots: the item being filled, what tops the tank up, what is done, what waits its turn */
    public static final int FILLING = 0;
    public static final int FUEL = 1;
    public static final int OUTPUT = 2;
    public static final int INPUT = 3;
    public static final int SIZE = 4;
    private static final int[] SLOTS = {FUEL, OUTPUT, INPUT};

    /* Menu data */
    public static final int AMOUNT = 0;
    static final int DATA = 1;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int signal = 15;

    private final IntTank in = IntTank.anyOf(f -> true, () -> fluid, f -> fluid = f, () -> CAPACITY, () -> amount,
            this::setAmount, this::setChanged);
    private final IntTank out = IntTank.output(() -> fluid, () -> CAPACITY, () -> amount, this::setAmount,
            this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return amount;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public FillingStationBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FILLING_STATION.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(FillingStationBlock.FACING);
    }

    public int amount() {
        return amount;
    }

    public Fluid fluid() {
        return fluid;
    }

    /** Comparator output: none while it has something it can fill, full strength otherwise. */
    public int signal() {
        return signal;
    }

    /** The mB it pours a tick at {@code omega}: 4 for each doubling of the speed. */
    public static int rate(int omega) {
        return omega < 1 ? 0 : 4 * (31 - Integer.numberOfLeadingZeros(omega));
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    /** Whether {@code stack} can top the tank up: ethanol crystals, or a container with fluid in it. */
    public static boolean fuel(ItemStack stack) {
        return stack.is(TorsionItems.ETHANOL_CRYSTALS.get()) || BucketFillerBlockEntity.holdsFluid(stack);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        if (in.power() >= MIN_POWER) {
            topUp();
            ItemStack held = items.get(FILLING);
            if (held.isEmpty() && items.get(INPUT).getItem() instanceof FuelHolder) {
                items.set(FILLING, items.get(INPUT).split(1));
                setChanged();
            } else if (!held.isEmpty()) {
                fill(held, in.omega());
            }
        }
        int s = fillable() ? 0 : 15;
        if (s != signal) {
            signal = s;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private boolean fillable() {
        return amount > 0 && FuelHolder.takes(items.get(FILLING), fluid);
    }

    private void fill(ItemStack held, int omega) {
        int n = fillable() ? FuelHolder.fill(held, fluid, Math.min(rate(omega), amount)) : 0;
        if (n > 0) {
            setAmount(amount - n);
            setChanged();
        }
        if (FuelHolder.full(held) && items.get(OUTPUT).isEmpty()) {
            items.set(OUTPUT, held);
            items.set(FILLING, ItemStack.EMPTY);
            setChanged();
        }
    }

    /* A crystal makes 1000 mB of ethanol; a container pours in all it holds, if there is room */
    private void topUp() {
        ItemStack stack = items.get(FUEL);
        if (stack.is(TorsionItems.ETHANOL_CRYSTALS.get())) {
            Fluid ethanol = TorsionFluids.ETHANOL.source().get();
            if (CAPACITY - amount >= PER_CRYSTAL && (amount == 0 || fluid.isSame(ethanol))) {
                fluid = ethanol;
                setAmount(amount + PER_CRYSTAL);
                stack.shrink(1);
                setChanged();
            }
            return;
        }
        if (stack.isEmpty()) {
            return;
        }
        ResourceHandler<FluidResource> c = ItemAccess.forHandlerIndex(VanillaContainerWrapper.of(this), FUEL)
                .oneByOne().getCapability(Capabilities.Fluid.ITEM);
        if (c == null) {
            return;
        }
        for (int i = 0; i < c.size(); i++) {
            FluidResource r = c.getResource(i);
            if (r.isEmpty() || amount > 0 && !r.getFluid().isSame(fluid)
                    || c.getAmountAsLong(i) > CAPACITY - amount) {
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

    /* Pipes feed it from the top and sides, and draw from it below; the shaft's side has none */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        if (side == Direction.DOWN) {
            return out;
        }
        return side == facing() ? null : in;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    /** What {@code slot} takes: items to fill while they wait, fuel for the tank, and nothing else. */
    public static boolean accepts(int slot, ItemStack stack) {
        return slot == INPUT ? stack.getItem() instanceof FuelHolder : slot == FUEL && fuel(stack);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(slot, stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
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
        return new FillingStationMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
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
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
