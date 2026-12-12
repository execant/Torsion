/*
 * Compactor: crushes four of an item into denser ones under great pressure
 * and heat; pressure comes from its shaft's torque, heat from outside
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Overheat;
import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CompactorBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, MenuProvider, Heated {
    static final int MIN_TORQUE = 4096;
    static final long MIN_POWER = 262_144;
    /** Past these it bursts. */
    public static final int MAX_PRESSURE = 600_000;
    public static final int MAX_TEMPERATURE = 1000;
    private static final int AMBIENT_PRESSURE = 101;
    private static final int UPDATE_TICKS = 20;

    public static final int INPUTS = 4;
    public static final int OUTPUT = INPUTS;
    private static final int[] SLOTS = {0, 1, 2, 3, OUTPUT};

    /* Menu data; the pressure in tens of kPa, to fit */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int PRESSURE = 2;
    public static final int TEMPERATURE = 3;
    static final int DATA = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, CompactingRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.COMPACTING.get());
    private int pressure;
    private int temperature;
    private int ticks;
    private int age;
    private int stage = 1;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> duration(stage).ticks(input().omega());
                case PRESSURE -> pressure / 10;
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

    public CompactorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.COMPACTOR.get(), pos, state);
    }

    /** Stage s takes s times as long: a = 300 s, b = 15 s. */
    static Duration duration(int stage) {
        return new Duration(300 * stage, 15 * stage);
    }

    /**
     * The pressure a second later: it leaks toward the ambient 101 kPa, a
     * two-hundredth of the excess, or a six-hundredth where water boils away,
     * and a turning shaft adds 128 log2 of its torque.
     */
    static int nextPressure(int p, int torque, boolean turning, boolean scorching) {
        if (p > AMBIENT_PRESSURE) {
            p -= Math.max((p - AMBIENT_PRESSURE) / (scorching ? 600 : 200), 1);
        } else if (p < AMBIENT_PRESSURE) {
            p += Math.max((AMBIENT_PRESSURE - p) / 40, 1);
        }
        if (turning && torque > 0) {
            p += (int) (128 * Math.log(torque) / Math.log(2));
        }
        return p;
    }

    public Direction facing() {
        return getBlockState().getValue(CompactorBlock.FACING);
    }

    public int pressure() {
        return pressure;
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

    @Override
    public int maxTemperature() {
        return MAX_TEMPERATURE;
    }

    @Override
    public float frictionShare() {
        return 0.75F;
    }

    private @Nullable CompactingRecipe recipe(ServerLevel level) {
        ItemStack first = items.get(0);
        for (int i = 0; i < INPUTS; i++) {
            if (items.get(i).isEmpty() || !ItemStack.isSameItemSameComponents(items.get(i), first)) {
                return null;
            }
        }
        CompactingRecipe r = recipes.getRecipeFor(new SingleRecipeInput(first), level).map(RecipeHolder::value)
                .orElse(null);
        if (r == null) {
            return null;
        }
        stage = r.stage();
        if (pressure < r.pressure() || temperature < r.temperature()) {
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
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        if (++age % UPDATE_TICKS == 0) {
            pressure = nextPressure(pressure, in.torque(), in.omega() > 0, Ambient.scorching(level, worldPosition));
            updateTemperature(level);
            if (pressure > MAX_PRESSURE || temperature > MAX_TEMPERATURE) {
                Overheat.blowUp(level, worldPosition, 2.0F, false, 17);
                return;
            }
            setChanged();
        }
        if (in.torque() < MIN_TORQUE || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        int n = duration(stage).operations(in.omega());
        for (int i = 0; i < n; i++) {
            CompactingRecipe r = recipe(level);
            if (r == null) {
                ticks = 0;
                return;
            }
            if (++ticks < duration(stage).ticks(in.omega())) {
                return;
            }
            ticks = 0;
            press(r);
        }
    }

    private void press(CompactingRecipe r) {
        ItemStack out = r.result().create();
        ItemStack held = items.get(OUTPUT);
        if (held.isEmpty()) {
            items.set(OUTPUT, out);
        } else {
            held.grow(out.getCount());
        }
        for (int i = 0; i < INPUTS; i++) {
            items.get(i).shrink(1);
        }
        setChanged();
    }

    /* Toward its surroundings, warmed by lava and fire beside it and cooled by water, ice and snow */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        int t = temperature;
        if (t > ambient) {
            t -= Math.max((t - ambient) / 200, 1);
        } else if (t < ambient) {
            t += Math.max((ambient - t) / 40, 1);
        }
        boolean lava = false;
        boolean fire = false;
        boolean water = false;
        boolean ice = false;
        boolean snow = false;
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(worldPosition.relative(d));
            lava |= s.getFluidState().is(FluidTags.LAVA);
            water |= s.getFluidState().is(FluidTags.WATER);
            fire |= s.is(BlockTags.FIRE);
            ice |= s.is(BlockTags.ICE);
            snow |= s.is(BlockTags.SNOW);
        }
        t += (lava ? 4 : 0) + (fire ? 2 : 0) + (Ambient.scorching(level, worldPosition) ? 1 : 0);
        if (water && t > 600) {
            t--;
        }
        if (ice && t > 0) {
            t -= 2;
        }
        if (snow && t > -5) {
            t -= 2;
        }
        temperature = t;
        Scorch.heat(level, worldPosition.above(), temperature);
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
        return slot < INPUTS && level instanceof ServerLevel s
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
        return new CompactorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("pressure", pressure);
        out.putInt("temperature", temperature);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        pressure = Math.max(0, in.getIntOr("pressure", 0));
        temperature = in.getIntOr("temperature", 0);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return duration(stage).ticks(input().omega());
    }
}
