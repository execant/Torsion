/*
 * Fermenter: grows yeast from sugar and dirt, then ferments plants with
 * the yeast into sludge, best at its own warm temperatures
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
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionDataMaps;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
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
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class FermenterBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort, Heated {
    static final int MIN_SPEED = 32;
    static final long MIN_POWER = 1024;
    static final Duration DURATION = new Duration(480, 35);
    public static final int CAPACITY = 4000;
    static final int WATER_PER_BATCH = 50;

    /* Temperatures in °C */
    static final int LEAST_USEFUL = 20;
    static final int MOST_USEFUL = 40;
    static final int BEST_FOR_YEAST = 25;
    static final int BEST_FOR_SLUDGE = 35;
    /** Hot enough to kill yeast, and as hot as it gets. */
    public static final int MAX_TEMPERATURE = 60;
    private static final int TEMPERATURE_TICKS = 20;

    /** Sugar, or yeast for sludge. */
    public static final int CULTURE = 0;
    /** Dirt, or a plant for sludge. */
    public static final int FEED = 1;
    public static final int OUTPUT = 2;
    private static final int[] SLOTS = {CULTURE, FEED, OUTPUT};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int WATER = 2;
    public static final int TEMPERATURE = 3;
    static final int DATA = 4;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private int water;
    private int temperature;
    private int ticks;
    private int age;
    private int nextKill;

    private final IntTank waterTank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water,
            n -> water = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> operationTicks(input().omega());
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

    public FermenterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FERMENTER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(FermenterBlock.FACING);
    }

    public int water() {
        return water;
    }

    @Override
    public int temperature() {
        return temperature;
    }

    @Override
    public void addTemperature(int degrees) {
        setTemperature(temperature + degrees);
    }

    public void setTemperature(int t) {
        temperature = Math.min(t, MAX_TEMPERATURE);
        setChanged();
    }

    /** Sludge one of {@code stack} ferments into, or 0 if it is no plant. */
    public static int sludge(ItemStack stack) {
        Integer n = stack.typeHolder().getData(TorsionDataMaps.SLUDGE);
        return n == null ? 0 : n;
    }

    /** What the next batch makes, or nothing. */
    private ItemStack product() {
        ItemStack culture = items.get(CULTURE);
        ItemStack feed = items.get(FEED);
        if (water <= 0 || culture.isEmpty() || feed.isEmpty()) {
            return ItemStack.EMPTY;
        }
        if (culture.is(Items.SUGAR) && feed.is(Items.DIRT)) {
            return new ItemStack(TorsionItems.YEAST.get());
        }
        int n = culture.is(TorsionItems.YEAST.get()) ? sludge(feed) : 0;
        return n > 0 ? new ItemStack(TorsionItems.SLUDGE.get(), n) : ItemStack.EMPTY;
    }

    /* The product, if the output has room for it */
    private ItemStack makeable() {
        ItemStack out = product();
        ItemStack held = items.get(OUTPUT);
        if (out.isEmpty() || held.isEmpty()) {
            return out;
        }
        return held.is(out.getItem()) && held.getCount() + out.getCount() <= held.getMaxStackSize()
                ? out : ItemStack.EMPTY;
    }

    /**
     * How fast it works at {@code t} °C making yeast or sludge: 1 at the best
     * temperature, a fraction outside 20 to 40 °C.
     */
    static double rate(int t, boolean yeast) {
        if (t < LEAST_USEFUL) {
            return 1.0 / (LEAST_USEFUL - t);
        }
        if (t > MOST_USEFUL) {
            return 1.0 / (t - MOST_USEFUL);
        }
        int off = Math.abs(t - (yeast ? BEST_FOR_YEAST : BEST_FOR_SLUDGE));
        return Math.pow(1 - off / 16.0, 0.2);
    }

    private double rate() {
        return rate(temperature, product().is(TorsionItems.YEAST.get()));
    }

    private int operationTicks(int omega) {
        return Math.max(1, (int) (DURATION.ticks(omega) / rate()));
    }

    public int signal() {
        return makeable().isEmpty() ? 15 : 0;
    }

    /* Water from any side */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return waterTank;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        if (++age % TEMPERATURE_TICKS == 0) {
            updateTemperature(level);
        }
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER) {
            return;
        }
        if (--nextKill <= 0) {
            nextKill = 2 + level.getRandom().nextInt(18);
            killYeast(level);
        }
        int n = Math.max(1, (int) (rate() * DURATION.operations(in.omega())));
        for (int i = 0; i < n; i++) {
            ItemStack out = makeable();
            if (out.isEmpty()) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < operationTicks(in.omega())) {
                return;
            }
            ticks = 0;
            make(level, out);
        }
    }

    private void make(ServerLevel level, ItemStack out) {
        ItemStack held = items.get(OUTPUT);
        if (held.isEmpty()) {
            items.set(OUTPUT, out);
        } else {
            held.grow(out.getCount());
        }
        boolean yeast = out.is(TorsionItems.YEAST.get());
        items.get(yeast ? CULTURE : FEED).shrink(1);
        if (level.getRandom().nextInt(yeast ? 4 : 2) == 0) {
            items.get(yeast ? FEED : CULTURE).shrink(1);
        }
        water = Math.max(0, water - WATER_PER_BATCH);
        setChanged();
    }

    /* At its hottest, yeast dies a little at a time */
    private void killYeast(ServerLevel level) {
        if (temperature < MAX_TEMPERATURE) {
            return;
        }
        for (ItemStack stack : items) {
            if (stack.is(TorsionItems.YEAST.get())) {
                stack.shrink(1);
                level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.8F);
                setChanged();
                return;
            }
        }
    }

    /* Toward the surroundings by a degree or two a second */
    private void updateTemperature(ServerLevel level) {
        int ambient = surroundings(level);
        int t = temperature;
        if (t > ambient) {
            t--;
        }
        if (t > ambient * 2) {
            t--;
        }
        if (t < ambient) {
            t++;
        }
        if (t * 2 < ambient) {
            t++;
        }
        setTemperature(t);
    }

    /* The biome's temperature, cooled by water and ice beside it, warmed by fire and lava */
    private int surroundings(ServerLevel level) {
        int t = Ambient.celsius(level, worldPosition);
        boolean water = false;
        boolean ice = false;
        boolean fire = false;
        boolean lava = false;
        for (Direction d : Direction.values()) {
            BlockPos p = worldPosition.relative(d);
            BlockState s = level.getBlockState(p);
            FluidState f = s.getFluidState();
            water |= f.isSource() && f.is(FluidTags.WATER);
            lava |= f.isSource() && f.is(FluidTags.LAVA);
            ice |= s.is(BlockTags.ICE);
            fire |= s.is(BlockTags.FIRE);
        }
        return t - (water ? 5 : 0) - (ice ? 15 : 0) + (fire ? 50 : 0) + (lava ? 200 : 0);
    }

    /** Pours a water bucket in; false if it cannot. */
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        int added = Tank.pour(stack, Items.WATER_BUCKET, water, CAPACITY);
        if (added == 0) {
            return false;
        }
        water += added;
        Tank.swap(player, hand, stack, Items.BUCKET);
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

    /* Hoppers feed yeast and plants under a redstone signal, sugar and dirt without */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        boolean sludge = level != null && level.hasNeighborSignal(worldPosition);
        return switch (slot) {
            case CULTURE -> stack.is(sludge ? TorsionItems.YEAST.get() : Items.SUGAR);
            case FEED -> sludge ? sludge(stack) > 0 : stack.is(Items.DIRT);
            default -> false;
        };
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
        return new FermenterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("water", water);
        out.putInt("temperature", temperature);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        temperature = Math.min(in.getIntOr("temperature", 0), MAX_TEMPERATURE);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return operationTicks(input().omega());
    }
}
