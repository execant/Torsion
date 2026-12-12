/*
 * Pulse jet furnace: burns jet fuel in a pulsing jet driven from below,
 * reaching temperatures a fire cannot, cooled by water
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.List;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Overheat;
import dev.execant.torsion.machine.Scorch;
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
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PulseJetFurnaceBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, MenuProvider, FluidPort, Heated {
    static final int MIN_SPEED = 131_072;
    public static final int FUEL_CAPACITY = 8000;
    public static final int WATER_CAPACITY = 3000;
    /** Past this it blows apart. */
    public static final int MAX_TEMPERATURE = 1000;
    /* Jet fuel burnt every FUEL_TICKS while it has something to smelt */
    private static final int FUEL_PER_BURN = 100;
    private static final int FUEL_TICKS = 100;
    private static final int TEMPERATURE_TICKS = 20;
    /* Firing ticks before an item starts to smelt, at its usual heat; then it takes SMELT_TICKS more */
    private static final int FIRING = 100;
    private static final int SMELT_TICKS = 20;

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    private static final int[] SLOTS = {INPUT, OUTPUT};

    /* Menu data */
    public static final int FIRED = 0;
    public static final int FIRING_NEEDED = 1;
    public static final int FUEL = 2;
    public static final int WATER = 3;
    public static final int TEMPERATURE = 4;
    static final int DATA = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, PulseJetRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.PULSE_JET.get());
    private int fuel;
    private int water;
    private int temperature;
    private int fired;
    private int smelting;
    private int fuelTimer;
    private int age;

    private final IntTank fuelTank = new IntTank(TorsionFluids.JET_FUEL.source(), () -> FUEL_CAPACITY, () -> fuel,
            n -> fuel = n, this::setChanged);
    private final IntTank waterTank = new IntTank(() -> Fluids.WATER, () -> WATER_CAPACITY, () -> water,
            n -> water = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case FIRED -> fired;
                case FIRING_NEEDED -> firing(temperature);
                case FUEL -> fuel;
                case WATER -> water;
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

    public PulseJetFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PULSE_JET_FURNACE.get(), pos, state);
    }

    /** Firing ticks an item needs before it smelts: quicker when the furnace runs dangerously hot. */
    static int firing(int t) {
        if (t >= 980) {
            return FIRING / 8;
        }
        if (t >= 950) {
            return FIRING / 4;
        }
        return t >= 900 ? FIRING / 2 : FIRING;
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

    public int fuel() {
        return fuel;
    }

    public int water() {
        return water;
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return null;
    }

    /* Jet fuel and water both come in at the sides */
    @Override
    public List<IntTank> tanks(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? List.of(fuelTank, waterTank) : List.of();
    }

    private boolean powered() {
        return input().omega() >= MIN_SPEED && input().power() > 0;
    }

    private @Nullable PulseJetRecipe recipe(ServerLevel level) {
        ItemStack in = items.get(INPUT);
        if (!powered() || in.isEmpty() || fuel <= 0) {
            return null;
        }
        PulseJetRecipe r = recipes.getRecipeFor(new SingleRecipeInput(in), level).map(RecipeHolder::value)
                .orElse(null);
        if (r == null || r.temperature() > temperature) {
            return null;
        }
        ItemStack out = r.result().create();
        ItemStack held = items.get(OUTPUT);
        boolean room = held.isEmpty() || ItemStack.isSameItemSameComponents(held, out)
                && held.getCount() + out.getCount() <= held.getMaxStackSize();
        return room ? r : null;
    }

    public int signal() {
        return level instanceof ServerLevel s && recipe(s) != null ? 0 : 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        setInput(DriveSource.read(level, worldPosition, Direction.DOWN));
        if (++age % TEMPERATURE_TICKS == 0) {
            updateTemperature(level);
            if (isRemoved()) {
                return;
            }
        }
        PulseJetRecipe r = recipe(level);
        if (r == null) {
            fired = 0;
            smelting = 0;
            return;
        }
        if (++fuelTimer >= FUEL_TICKS) {
            fuelTimer = 0;
            fuel = Math.max(0, fuel - FUEL_PER_BURN);
        }
        if (++fired < firing(temperature)) {
            smelting = 0;
            return;
        }
        if (++smelting >= SMELT_TICKS) {
            smelting = 0;
            fired = 0;
            ItemStack out = r.result().create();
            ItemStack held = items.get(OUTPUT);
            if (held.isEmpty()) {
                items.set(OUTPUT, out);
            } else {
                held.grow(out.getCount());
            }
            items.get(INPUT).shrink(1);
        }
        setChanged();
    }

    /* Firing drives it toward 1000 degrees; the air and any water draw it back */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        boolean heating = powered() && fuel > 0;
        if (heating) {
            temperature += Math.max((MAX_TEMPERATURE - temperature) / 8, 4);
        }
        int dT = ambient < -40 ? 8 : ambient < -5 ? 6 : ambient < 5 ? 4 : 2;
        if (ambient >= 300 && heating) {
            dT = -1;
        } else if (ambient >= temperature) {
            dT = 0;
        } else if (ambient > 30) {
            dT = 1;
        }
        if (water > 0) {
            if (level.getRandom().nextInt(3) == 0) {
                int boiled = temperature * 2 / MAX_TEMPERATURE * 50 * (ambient >= 180 ? 4 : ambient >= 90 ? 2 : 1);
                water = Math.max(0, water - boiled);
            }
            temperature -= temperature / (ambient >= 300 ? 256 : 64);
        }
        if (dT > 0) {
            temperature = Math.max(ambient, temperature - dT);
        } else {
            temperature -= dT;
        }
        Scorch.heat(level, worldPosition.above(), temperature);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Scorch.heat(level, worldPosition.relative(d), temperature);
        }
        if (temperature > MAX_TEMPERATURE) {
            Overheat.blowUp(level, worldPosition, 12.0F, true, 17);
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
        return SLOTS;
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
        return new PulseJetFurnaceMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("fuel", fuel);
        out.putInt("water", water);
        out.putInt("temperature", temperature);
        out.putInt("fired", fired);
        out.putInt("smelting", smelting);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        fuel = Math.clamp(in.getIntOr("fuel", 0), 0, FUEL_CAPACITY);
        water = Math.clamp(in.getIntOr("water", 0), 0, WATER_CAPACITY);
        temperature = in.getIntOr("temperature", 0);
        fired = Math.max(0, in.getIntOr("fired", 0));
        smelting = Math.max(0, in.getIntOr("smelting", 0));
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, 0);
    }

    @Override
    public int operationTicks() {
        return firing(temperature) + SMELT_TICKS;
    }
}
