/*
 * Crystallizer: chills the fluid piped into it until it freezes into an
 * item, colder by snow, water, ice and dry ice around and in it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.PipeKind;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CrystallizerBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort, Heated {
    static final int MIN_SPEED = 1024;
    static final long MIN_POWER = 2048;
    static final Duration DURATION = new Duration(400, 24);
    public static final int CAPACITY = 8000;
    private static final int UPDATE_TICKS = 20;

    public static final int OUTPUT = 0;
    /** Dry ice here chills it further while it lasts. */
    public static final int COOLANT = 1;
    private static final int[] SLOTS = {OUTPUT, COOLANT};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int AMOUNT = 2;
    public static final int TEMPERATURE = 3;
    public static final int FREEZES = 4;
    static final int DATA = 5;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<FluidInput, CrystallizingRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.CRYSTALLIZING.get());
    private Fluid fluid = Fluids.EMPTY;
    private int amount;
    private int temperature;
    private int ticks;
    private int age;

    private final IntTank tank = IntTank.anyOf(this::freezes, () -> fluid, f -> fluid = f, () -> CAPACITY,
            () -> amount, this::setAmount, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
                case AMOUNT -> amount;
                case TEMPERATURE -> temperature;
                case FREEZES -> amount > 0 ? CrystallizingRecipe.freezingPoint(fluid) : 0;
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

    public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.CRYSTALLIZER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(CrystallizerBlock.FACING);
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

    public int amount() {
        return amount;
    }

    private void setAmount(int n) {
        amount = n;
        if (n == 0) {
            fluid = Fluids.EMPTY;
        }
    }

    private boolean freezes(Fluid f) {
        return level instanceof ServerLevel s && recipes.getRecipeFor(new FluidInput(f), s).isPresent();
    }

    /* Any pipe joins it, from any side */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return tank;
    }

    @Override
    public boolean joins(PipeKind kind, Direction side) {
        return true;
    }

    private @Nullable CrystallizingRecipe recipe(ServerLevel level) {
        if (amount <= 0) {
            return null;
        }
        CrystallizingRecipe r = recipes.getRecipeFor(new FluidInput(fluid), level)
                .map(RecipeHolder::value).orElse(null);
        if (r == null || amount < r.amount() || temperature > CrystallizingRecipe.freezingPoint(fluid)) {
            return null;
        }
        ItemStack out = r.result().create();
        ItemStack held = items.get(OUTPUT);
        boolean room = held.isEmpty() || ItemStack.isSameItemSameComponents(held, out)
                && held.getCount() + out.getCount() <= held.getMaxStackSize();
        return room ? r : null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        if (++age % UPDATE_TICKS == 0) {
            updateTemperature(level);
        }
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            CrystallizingRecipe r = recipe(level);
            if (r == null) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            ItemStack held = items.get(OUTPUT);
            if (held.isEmpty()) {
                items.set(OUTPUT, r.result().create());
            } else {
                held.grow(r.result().create().getCount());
            }
            setAmount(amount - r.amount());
            setChanged();
        }
    }

    /* A quarter of the way to its surroundings each second, the last few degrees one at a time */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        boolean snow = false;
        boolean water = false;
        boolean ice = false;
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(worldPosition.relative(d));
            snow |= s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK);
            water |= s.getFluidState().is(FluidTags.WATER);
            ice |= s.is(BlockTags.ICE);
        }
        ambient -= (snow ? 5 : 0) + (water ? 15 : 0) + (ice ? 30 : 0);
        ItemStack coolant = items.get(COOLANT);
        if (coolant.is(TorsionItems.DRY_ICE.get())) {
            ambient -= 40;
            if (temperature > ambient + 4 || level.getRandom().nextInt(20) == 0) {
                coolant.shrink(1);
            }
        }
        int gap = ambient - temperature;
        temperature += Math.abs(gap) < 4 ? Integer.signum(gap) : gap / 4;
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
        return slot == COOLANT && stack.is(TorsionItems.DRY_ICE.get());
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
        return new CrystallizerMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("temperature", temperature);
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
        temperature = in.getIntOr("temperature", 0);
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
