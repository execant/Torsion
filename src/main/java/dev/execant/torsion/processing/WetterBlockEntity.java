/*
 * Wetter: stirs an item in a fluid until it soaks it up and turns into
 * another
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.PipeKind;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionRecipes;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class WetterBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider, FluidPort {
    static final int MIN_SPEED = 1024;
    static final long MIN_POWER = 4096;
    public static final int CAPACITY = 1000;
    /* Ticks after soaking before hoppers may take the item */
    private static final int SETTLING = 10;

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int AMOUNT = 2;
    static final int DATA = 3;

    private static final int[] SLOTS = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int progress;
    private int needed;
    private int settling;
    private final IntTank tank = IntTank.anyOf(this::wets, () -> fluid, f -> fluid = f, () -> CAPACITY,
            () -> amount, this::setAmount, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> progress;
                case NEEDED -> needed;
                case AMOUNT -> amount;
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

    public WetterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.WETTER.get(), pos, state);
    }

    public int amount() {
        return amount;
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    /** Ticks {@code r} takes at {@code omega}: five fewer for every multiple of the least speed past the first. */
    public static int duration(WettingRecipe r, double omega) {
        return Math.max(1, r.time() - 5 * ((int) (omega / MIN_SPEED) - 1));
    }

    /** Progress a tick at {@code omega}: 1 and 4 more for every doubling past the least speed. */
    public static int step(double omega) {
        int doublings = 31 - Integer.numberOfLeadingZeros(Math.max(1, (int) (omega / MIN_SPEED)));
        return 1 + 4 * doublings;
    }

    /* Some recipe takes {@code f}, with the item it holds if it holds one */
    private boolean wets(Fluid f) {
        if (progress > 0 || !(level instanceof ServerLevel s)) {
            return false;
        }
        ItemStack held = items.get(0);
        for (RecipeHolder<WettingRecipe> h : s.recipeAccess().recipeMap().byType(TorsionRecipes.WETTING.get())) {
            if (h.value().fluid().isSame(f) && (held.isEmpty() || h.value().input().test(held))) {
                return true;
            }
        }
        return false;
    }

    private @Nullable WettingRecipe recipe(ServerLevel level) {
        ItemStack held = items.get(0);
        if (held.isEmpty() || amount <= 0) {
            return null;
        }
        var in = new WettingRecipe.Input(held, fluid);
        return level.recipeAccess().recipeMap().getRecipesFor(TorsionRecipes.WETTING.get(), in, level)
                .map(RecipeHolder::value).filter(r -> amount >= r.amount()).findFirst().orElse(null);
    }

    /* Fluids come in at the sides, by any kind of pipe */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? tank : null;
    }

    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return side.getAxis().isHorizontal();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        WettingRecipe r = in.omega() >= MIN_SPEED && in.power() >= MIN_POWER ? recipe(level) : null;
        if (r == null) {
            progress = 0;
            needed = 0;
            if (settling > 0) {
                settling--;
            }
            return;
        }
        settling = SETTLING;
        needed = duration(r, in.omega());
        if (progress < needed) {
            progress += step(in.omega());
            return;
        }
        progress = 0;
        setAmount(amount - r.amount());
        items.set(0, r.result().create());
        setChanged();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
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
        if (!(level instanceof ServerLevel s)) {
            return false;
        }
        for (RecipeHolder<WettingRecipe> h : s.recipeAccess().recipeMap().byType(TorsionRecipes.WETTING.get())) {
            if (h.value().input().test(stack) && (amount == 0 || h.value().fluid().isSame(fluid))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    /* Not while it is soaking, nor just after */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return progress == 0 && settling == 0;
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
        return new WetterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("progress", progress);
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
        progress = Math.max(0, in.getIntOr("progress", 0));
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
