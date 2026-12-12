/*
 * Rock melter: heats itself by friction from its shaft and melts stone into
 * lava, and other things into their fluids
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class RockMelterBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider,
        FluidPort, Heated {
    public static final int CAPACITY = 64_000;
    /** It melts down past this. */
    public static final int MAX_TEMPERATURE = 1800;
    private static final int UPDATE_TICKS = 20;
    /* Energy fades this fast while it is too cold for what it holds */
    private static final double FADE = 0.85;

    public static final int SLOTS = 9;
    private static final int[] ALL = {0, 1, 2, 3, 4, 5, 6, 7, 8};

    /* Menu data */
    public static final int AMOUNT = 0;
    public static final int TEMPERATURE = 1;
    static final int DATA = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, MeltingRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.MELTING.get());
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int temperature;
    private long energy;
    private int age;

    private final IntTank tank = IntTank.output(() -> fluid != Fluids.EMPTY ? fluid : Fluids.LAVA, () -> CAPACITY,
            () -> amount, this::setAmount, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case AMOUNT -> amount;
                case TEMPERATURE -> temperature;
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

    public RockMelterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ROCK_MELTER.get(), pos, state);
    }

    /** The temperature a second later: log2 of the power in, less a 64th of the lead over the surroundings. */
    static int nextTemperature(int t, long power, int ambient) {
        if (power > 0) {
            t += 63 - Long.numberOfLeadingZeros(power);
        }
        t += (ambient - t) / 64;
        if (t > ambient && t - ambient <= 64) {
            t--;
        }
        return t;
    }

    public Fluid fluid() {
        return amount > 0 ? fluid : Fluids.EMPTY;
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

    @Override
    public int temperature() {
        return temperature;
    }

    @Override
    public void addTemperature(int degrees) {
        temperature += degrees;
        setChanged();
    }

    /* Its melt leaves at the sides and top */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == Direction.DOWN ? null : tank;
    }

    private @Nullable MeltingRecipe recipe(ServerLevel level, ItemStack stack) {
        return stack.isEmpty() ? null
                : recipes.getRecipeFor(new SingleRecipeInput(stack), level).map(RecipeHolder::value).orElse(null);
    }

    private boolean fits(MeltingRecipe r) {
        return (amount == 0 || fluid.isSame(r.fluid())) && amount + r.amount() <= CAPACITY;
    }

    public int signal() {
        if (!(level instanceof ServerLevel s) || amount >= CAPACITY) {
            return 15;
        }
        for (ItemStack stack : items) {
            MeltingRecipe r = recipe(s, stack);
            if (r != null && fits(r)) {
                return 0;
            }
        }
        return 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (++age % UPDATE_TICKS == 0) {
            updateTemperature(level, in.power());
            if (isRemoved()) {
                return;
            }
        }
        MeltingRecipe first = null;
        for (ItemStack stack : items) {
            first = recipe(level, stack);
            if (first != null) {
                break;
            }
        }
        if (first != null && temperature >= first.temperature()) {
            energy += in.power();
        } else {
            energy = (long) (energy * FADE);
        }
        for (ItemStack stack : items) {
            MeltingRecipe r = recipe(level, stack);
            if (r != null && fits(r) && energy >= r.energy() * 20) {
                fluid = r.fluid();
                amount += r.amount();
                energy -= r.energy() * 20;
                stack.shrink(1);
                setChanged();
                return;
            }
        }
    }

    /* At its hottest it melts down; above 50 °C it thaws snow and ice beside it */
    private void updateTemperature(ServerLevel level, long power) {
        temperature = nextTemperature(temperature, power, Ambient.celsius(level, worldPosition));
        if (temperature > MAX_TEMPERATURE) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 2, 1);
            level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
            return;
        }
        if (temperature > 50) {
            for (Direction d : Direction.values()) {
                BlockPos p = worldPosition.relative(d);
                BlockState s = level.getBlockState(p);
                if (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK)) {
                    level.removeBlock(p, false);
                } else if (s.is(BlockTags.ICE)) {
                    level.setBlockAndUpdate(p, Blocks.WATER.defaultBlockState());
                }
            }
        }
        setChanged();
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
        return level instanceof ServerLevel s && recipe(s, stack) != null;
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
        return new RockMelterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("temperature", temperature);
        out.putLong("energy", energy);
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
        temperature = in.getIntOr("temperature", 0);
        energy = Math.max(0, in.getLongOr("energy", 0));
        fluid = in.read("fluid", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fluid == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
    }
}
