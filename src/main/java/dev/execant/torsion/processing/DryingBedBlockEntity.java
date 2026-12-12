/*
 * Drying bed: leaves a piped-in fluid to dry, then gathers what it leaves
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.PipeKind;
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
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DryingBedBlockEntity extends BlockEntity implements MachineContainer, MenuProvider, FluidPort {
    public static final int CAPACITY = 2000;
    /** Ticks a batch takes to dry, all the fluid at once. */
    public static final int DRYING_TICKS = 400;

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int AMOUNT = 1;
    static final int DATA = 2;

    private static final int[] SLOTS = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<FluidInput, DryingRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.DRYING.get());
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int ticks;

    private final IntTank tank = IntTank.anyOf(this::dries, () -> fluid, f -> fluid = f, () -> CAPACITY,
            () -> amount, this::setAmount, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == PROGRESS ? ticks : amount;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public DryingBedBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DRYING_BED.get(), pos, state);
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

    private boolean dries(Fluid f) {
        return level instanceof ServerLevel s && recipes.getRecipeFor(new FluidInput(f), s).isPresent();
    }

    /* Any pipe, at the sides and top */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == Direction.DOWN ? null : tank;
    }

    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return side != Direction.DOWN;
    }

    /* What a measure of the fluid dries into, if there is a measure and room for it */
    private @Nullable DryingRecipe recipe(ServerLevel level) {
        if (amount <= 0) {
            return null;
        }
        DryingRecipe r = recipes.getRecipeFor(new FluidInput(fluid), level).map(RecipeHolder::value)
                .orElse(null);
        if (r == null || amount < r.amount()) {
            return null;
        }
        ItemStack out = r.result().create();
        ItemStack held = items.get(0);
        boolean room = held.isEmpty() || ItemStack.isSameItemSameComponents(held, out)
                && held.getCount() + out.getCount() <= held.getMaxStackSize();
        return room ? r : null;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DryingBedBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        if (recipe(level) == null) {
            ticks = 0;
            return;
        }
        if (++ticks < DRYING_TICKS) {
            return;
        }
        ticks = 0;
        for (DryingRecipe r = recipe(level); r != null; r = recipe(level)) {
            ItemStack held = items.get(0);
            if (held.isEmpty()) {
                items.set(0, r.result().create());
            } else {
                held.grow(r.result().create().getCount());
            }
            setAmount(amount - r.amount());
        }
        setChanged();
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
        return false;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return false;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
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
        return new DryingBedMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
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
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
