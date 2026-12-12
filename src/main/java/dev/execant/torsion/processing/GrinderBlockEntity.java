/*
 * Grinder: crushes one item at a time into its grinding result while its
 * shaft turns with enough torque and power, pressing oil seeds into
 * lubricant, a tenth to a fifth more for each level of Fortune on it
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
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionDataMaps;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class GrinderBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort {
    static final int MIN_TORQUE = 128;
    static final long MIN_POWER = 4096;
    static final Duration DURATION = new Duration(840, 60);
    /** Damage to whatever stands on a running grinder, each tick. */
    static final int CONTACT_DAMAGE = 3;

    public static final int LUBRICANT_CAPACITY = 4000;
    /* Lubricant a canola seed presses into, and room it wants for that */
    private static final int LEAST_OIL = 64;
    private static final int MOST_OIL = 160;
    private static final int OIL_ROOM = (LEAST_OIL + MOST_OIL) / 2;
    /* Each level of Fortune presses out a tenth to a fifth more */
    private static final double FORTUNE_OIL = 0.1;

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    /** An empty bucket here is filled from the lubricant. */
    public static final int BUCKET = 2;
    private static final int[] SLOTS = {INPUT, OUTPUT, BUCKET};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int LUBRICANT = 2;
    static final int DATA = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.FORTUNE));
    private final RecipeManager.CachedCheck<SingleRecipeInput, GrindingRecipe> recipes =
            RecipeManager.createCheck(TorsionRecipes.GRINDING.get());
    private int ticks;
    private boolean running;
    private int lubricant;
    private final IntTank lubricantTank = IntTank.output(TorsionFluids.LUBRICANT.source(), () -> LUBRICANT_CAPACITY,
            () -> lubricant, n -> lubricant = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
                case LUBRICANT -> lubricant;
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

    public GrinderBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.GRINDER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(GrinderBlock.FACING);
    }

    /** Whether it has the torque and power to grind, and so to hurt. */
    public boolean running() {
        return running;
    }

    public int lubricant() {
        return lubricant;
    }

    /** Share of a canola seed's lubricant {@code stack} presses into, or 0. */
    public static float oil(ItemStack stack) {
        Float f = stack.typeHolder().getData(TorsionDataMaps.SEED_OIL);
        return f == null ? 0 : f;
    }

    /* The input's grinding result, which may be nothing for an oil seed */
    private ItemStack recipe(ServerLevel level) {
        ItemStack in = items.get(INPUT);
        return recipes.getRecipeFor(new SingleRecipeInput(in), level)
                .map(r -> r.value().assemble(new SingleRecipeInput(in))).orElse(ItemStack.EMPTY);
    }

    /* Whether it can grind the input now: it has a use for it and room for what comes out */
    private boolean canGrind(ServerLevel level) {
        ItemStack in = items.get(INPUT);
        if (in.isEmpty()) {
            return false;
        }
        boolean seed = oil(in) > 0;
        if (seed && lubricant + OIL_ROOM > LUBRICANT_CAPACITY) {
            return false;
        }
        ItemStack out = recipe(level);
        ItemStack held = items.get(OUTPUT);
        if (out.isEmpty() || held.isEmpty()) {
            return seed || !out.isEmpty();
        }
        return ItemStack.isSameItemSameComponents(held, out)
                && held.getCount() + out.getCount() <= held.getMaxStackSize();
    }

    public int signal() {
        return level instanceof ServerLevel s && canGrind(s) ? 0 : 15;
    }

    /* Lubricant leaves by hose at the sides */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? lubricantTank : null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        fillBucket();
        running = in.torque() >= MIN_TORQUE && in.power() >= MIN_POWER;
        if (!running) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            if (!canGrind(level)) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            grind(level);
        }
    }

    private void grind(ServerLevel level) {
        ItemStack in = items.get(INPUT);
        float oil = oil(in);
        if (oil > 0) {
            RandomSource rand = level.getRandom();
            double bonus = FORTUNE_OIL * (1 + rand.nextDouble()) * enchantments.level(Enchantments.FORTUNE);
            int n = (int) (oil * rand.nextIntBetweenInclusive(LEAST_OIL, MOST_OIL) * (1 + bonus));
            lubricant = Math.min(LUBRICANT_CAPACITY, lubricant + n);
        }
        ItemStack out = recipe(level);
        ItemStack held = items.get(OUTPUT);
        if (held.isEmpty()) {
            items.set(OUTPUT, out);
        } else if (!out.isEmpty()) {
            held.grow(out.getCount());
        }
        in.shrink(1);
        setChanged();
    }

    private void fillBucket() {
        ItemStack bucket = items.get(BUCKET);
        if (bucket.is(Items.BUCKET) && bucket.getCount() == 1 && lubricant >= Tank.BUCKET) {
            items.set(BUCKET, new ItemStack(TorsionFluids.LUBRICANT.bucket().get()));
            lubricant -= Tank.BUCKET;
            setChanged();
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing() ? MIN_TORQUE : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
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
        if (slot == BUCKET) {
            return stack.is(Items.BUCKET);
        }
        return slot == INPUT && (oil(stack) > 0 || level instanceof ServerLevel s
                && recipes.getRecipeFor(new SingleRecipeInput(stack), s).isPresent());
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT || slot == BUCKET && !stack.is(Items.BUCKET);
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
        return new GrinderMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
        out.putInt("lubricant", lubricant);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        lubricant = Math.clamp(in.getIntOr("lubricant", 0), 0, LUBRICANT_CAPACITY);
    }
}
