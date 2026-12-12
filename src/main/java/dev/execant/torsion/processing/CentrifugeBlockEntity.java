/*
 * Centrifuge: spins items apart into others and fluids, each by chance,
 * driven from below. Fortune on it raises the chances of items short of
 * certain, and each level of Luck of the Sea wrings a tenth more fluid.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CentrifugeBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort {
    static final int MIN_SPEED = 4096;
    static final long MIN_POWER = 16384;
    static final Duration DURATION = new Duration(1200, 60);
    public static final int CAPACITY = 10_000;

    public static final int INPUT = 0;
    /** Slots 1 to 9 take what comes out. */
    public static final int OUTPUTS = 1;
    public static final int SLOTS = 10;
    private static final int[] ALL = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int AMOUNT = 2;
    static final int DATA = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final MachineEnchantments enchantments =
            new MachineEnchantments(Set.of(Enchantments.FORTUNE, Enchantments.LUCK_OF_THE_SEA));
    private final RecipeManager.CachedCheck<SingleRecipeInput, CentrifugeRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.CENTRIFUGE.get());
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int ticks;

    /* Gives out whatever it holds; lubricant is the only fluid its recipes make so far */
    private final IntTank tank = IntTank.output(
            () -> fluid != Fluids.EMPTY ? fluid : TorsionFluids.LUBRICANT.source().get(), () -> CAPACITY,
            () -> amount, this::setAmount, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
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

    public CentrifugeBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CENTRIFUGE.get(), pos, state);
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

    /* Fluid leaves at the sides and top */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == Direction.DOWN ? null : tank;
    }

    private @Nullable CentrifugeRecipe recipe(ServerLevel level) {
        ItemStack in = items.get(INPUT);
        return in.isEmpty() ? null : recipes.getRecipeFor(new SingleRecipeInput(in), level).map(RecipeHolder::value)
                .orElse(null);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            CentrifugeRecipe r = recipe(level);
            if (r == null) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            spin(r, level.getRandom());
        }
    }

    /* Up to the recipe's batch, while every output it could make still fits */
    private void spin(CentrifugeRecipe r, RandomSource rand) {
        for (int k = 0; k < r.perOperation() && !items.get(INPUT).isEmpty(); k++) {
            if (!fits(r)) {
                return;
            }
            for (CentrifugeRecipe.Output o : r.outputs()) {
                if (rand.nextDouble() * 100 < chance(o.chance())) {
                    add(o.result().create());
                }
            }
            r.fluid().ifPresent(f -> {
                if (rand.nextFloat() * 100 < f.chance()) {
                    fluid = f.fluid();
                    amount += wrung(f);
                }
            });
            items.get(INPUT).shrink(1);
            setChanged();
        }
    }

    /* Fortune raises an item's chance short of certain to the power 1 / (1 + level / 3) */
    private double chance(float percent) {
        int fortune = enchantments.level(Enchantments.FORTUNE);
        if (fortune == 0 || percent >= 100) {
            return percent;
        }
        return 100 * Math.pow(percent / 100.0, 1 / (1 + fortune / 3.0));
    }

    /* Each level of Luck of the Sea wrings a tenth more fluid out */
    private int wrung(CentrifugeRecipe.FluidOutput f) {
        return (int) (f.amount() * (1 + 0.1 * enchantments.level(Enchantments.LUCK_OF_THE_SEA)));
    }

    private boolean fits(CentrifugeRecipe r) {
        if (r.fluid().isPresent()) {
            var f = r.fluid().get();
            if (amount + wrung(f) > CAPACITY || amount > 0 && !fluid.isSame(f.fluid())) {
                return false;
            }
        }
        NonNullList<ItemStack> trial = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        for (int i = OUTPUTS; i < SLOTS; i++) {
            trial.set(i, items.get(i).copy());
        }
        for (CentrifugeRecipe.Output o : r.outputs()) {
            if (!insert(trial, o.result().create())) {
                return false;
            }
        }
        return true;
    }

    private void add(ItemStack stack) {
        insert(items, stack);
    }

    private static boolean insert(NonNullList<ItemStack> into, ItemStack stack) {
        for (int i = OUTPUTS; i < SLOTS && !stack.isEmpty(); i++) {
            ItemStack held = into.get(i);
            if (ItemStack.isSameItemSameComponents(held, stack)) {
                int n = Math.min(stack.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(n);
                stack.shrink(n);
            }
        }
        for (int i = OUTPUTS; i < SLOTS && !stack.isEmpty(); i++) {
            if (into.get(i).isEmpty()) {
                into.set(i, stack.copy());
                stack.setCount(0);
            }
        }
        return stack.isEmpty();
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
        return ALL;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot == INPUT && level instanceof ServerLevel s
                && recipes.getRecipeFor(new SingleRecipeInput(stack), s).isPresent();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot != INPUT;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new CentrifugeMenu(id, inv, this, data);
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

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }
}
