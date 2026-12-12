/*
 * Lava furnace: a big oven heated by piped-in lava, smelting a whole load
 * at once while a blower turns below it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/* Not {@link dev.execant.torsion.machine.Heated}: fins and heaters do not reach it */
public final class BigFurnaceBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort {
    static final long MIN_POWER = 2048;
    public static final int INPUTS = 18;
    public static final int CAPACITY = 16000;
    public static final int SMELTING = 400;
    public static final int MAX_TEMPERATURE = 1200;
    /** Heat lava brings to its surroundings, and lava it burns a second. */
    private static final int LAVA_HEAT = 600;
    private static final int LAVA_PER_SECOND = 15;
    private static final int UPDATE_TICKS = 20;

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int LAVA = 2;
    public static final int TEMPERATURE = 3;
    static final int DATA = 4;

    private static final int[] SLOTS = new int[2 * INPUTS];

    static {
        for (int i = 0; i < SLOTS.length; i++) {
            SLOTS[i] = i;
        }
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(2 * INPUTS, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> recipes =
            RecipeManager.createCheck(RecipeType.SMELTING);
    private int lava;
    private int temperature;
    private int ticks;
    private int age;
    private float xp;
    private final IntTank tank = new IntTank(() -> Fluids.LAVA, () -> CAPACITY, () -> lava, n -> lava = n,
            this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> duration(temperature);
                case LAVA -> lava;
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

    public BigFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BIG_FURNACE.get(), pos, state);
    }

    /** Ticks a load takes at {@code temperature}: 200, 150 from 600 °C, half that from 1000 °C. */
    public static int duration(int temperature) {
        int base = temperature >= 600 ? 150 : 200;
        return temperature >= 1000 ? base / 2 : base;
    }

    public int lava() {
        return lava;
    }

    public int temperature() {
        return temperature;
    }

    public void addTemperature(int degrees) {
        temperature += degrees;
        setChanged();
    }

    /* Lava comes in at the sides */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? tank : null;
    }

    private ItemStack result(ServerLevel level, ItemStack in) {
        return recipes.getRecipeFor(new SingleRecipeInput(in), level)
                .map(r -> r.value().assemble(new SingleRecipeInput(in))).orElse(ItemStack.EMPTY);
    }

    private boolean canSmelt(ServerLevel level, Drive in) {
        if (temperature < SMELTING || in.power() < MIN_POWER) {
            return false;
        }
        for (int i = 0; i < INPUTS; i++) {
            if (!items.get(i).isEmpty() && !result(level, items.get(i)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (++age % UPDATE_TICKS == 0) {
            updateTemperature(level);
        }
        if (!canSmelt(level, in)) {
            ticks = 0;
            return;
        }
        if (++ticks >= duration(temperature)) {
            ticks = 0;
            smelt(level);
        }
    }

    /* Each input into the output below it, where there is room */
    private void smelt(ServerLevel level) {
        for (int i = 0; i < INPUTS; i++) {
            ItemStack from = items.get(i);
            ItemStack to = from.isEmpty() ? ItemStack.EMPTY : result(level, from);
            if (to.isEmpty()) {
                continue;
            }
            ItemStack held = items.get(i + INPUTS);
            if (held.isEmpty()) {
                items.set(i + INPUTS, to);
            } else if (ItemStack.isSameItemSameComponents(held, to)
                    && held.getCount() + to.getCount() <= held.getMaxStackSize()) {
                held.grow(to.getCount());
            } else {
                continue;
            }
            recipes.getRecipeFor(new SingleRecipeInput(from), level).ifPresent(r -> xp += r.value().experience());
            from.shrink(1);
        }
        setChanged();
    }

    /* A degree a second toward the air, or toward 600 above it while it burns lava; two when far off */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        if (lava > 0) {
            lava = Math.max(0, lava - LAVA_PER_SECOND);
            ambient += LAVA_HEAT;
        }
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
        temperature = Math.min(t, MAX_TEMPERATURE);
        if (temperature > 100) {
            for (Direction d : Direction.values()) {
                /* Warm enough to melt ice and snow, not to boil or burn */
                Scorch.heat(level, worldPosition.relative(d), 1);
            }
        }
        setChanged();
    }

    /** Gives {@code player} the experience its smelting has built up. */
    public void awardXp(Player player) {
        int n = (int) xp;
        if (player.getRandom().nextFloat() < xp - n) {
            n++;
        }
        xp = 0;
        if (n > 0 && level instanceof ServerLevel s) {
            ExperienceOrb.award(s, Vec3.atCenterOf(worldPosition), n);
        }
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
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return duration(temperature);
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
        return slot < INPUTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot < INPUTS && level instanceof ServerLevel s && !result(s, stack).isEmpty();
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= INPUTS;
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
        return new BigFurnaceMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("lava", lava);
        out.putInt("temperature", temperature);
        out.putInt("ticks", ticks);
        out.putFloat("xp", xp);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        lava = Math.clamp(in.getIntOr("lava", 0), 0, CAPACITY);
        temperature = in.getIntOr("temperature", 0);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        xp = Math.max(0, in.getFloatOr("xp", 0));
    }
}
