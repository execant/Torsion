/*
 * Foundry: heats up from its surroundings, makes steel and alloys
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.foundry;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionRecipes;
import dev.execant.torsion.tool.CraftingPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class FoundryBlockEntity extends BlockEntity implements MachineContainer, MenuProvider, Heated, Cycled {
    public static final int GRID = 0;
    public static final int ADDITIVES = 9;
    public static final int OUTPUTS = 12;
    public static final int PATTERN = 15;
    public static final int SIZE = 16;
    public static final int MAX_TEMPERATURE = 2000;
    /** Where ordinary processes start, and the base of the processing time. */
    public static final int SMELTING = 600;

    /** Synced to the menu: temperature, progress, process length, keep last, locks. */
    public static final int DATA_COUNT = 5;

    private static final int[] ALL = IntStream.range(0, PATTERN).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<FoundryInput, ForgingRecipe> forging =
            RecipeManager.createCheck(TorsionRecipes.FORGING.get());
    private final RecipeManager.CachedCheck<FoundryInput, AlloyingRecipe> alloying =
            RecipeManager.createCheck(TorsionRecipes.ALLOYING.get());

    private int temperature;
    private int progress;
    private float experience;
    private boolean keepLast;
    /** Bit per grid and additive slot that automation may not fill. */
    private int locked;
    private boolean idle = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> temperature;
                case 1 -> progress;
                case 2 -> operationTicks();
                case 3 -> keepLast ? 1 : 0;
                default -> locked;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public FoundryBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FOUNDRY.get(), pos, state);
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int temperature() {
        return temperature;
    }

    @Override
    public int maxTemperature() {
        return MAX_TEMPERATURE;
    }

    @Override
    public float frictionShare() {
        return 1;
    }

    /** For heaters, fins and tests. */
    @Override
    public void addTemperature(int delta) {
        temperature = Math.min(temperature + delta, MAX_TEMPERATURE);
        setChanged();
    }

    @Override
    public int operationTicks() {
        return Math.max(1, 2 * ((1500 - (temperature - SMELTING)) / 12));
    }

    /** Comparator output: full when nothing can be made. */
    public int signal() {
        return idle ? 15 : 0;
    }

    public boolean isLocked(int slot) {
        return (locked & 1 << slot) != 0;
    }

    public void toggleLock(int slot) {
        if (slot < OUTPUTS) {
            locked ^= 1 << slot;
            setChanged();
        }
    }

    public void toggleKeepLast() {
        keepLast = !keepLast;
        setChanged();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FoundryBlockEntity be) {
        be.tick((ServerLevel) level, pos, state);
    }

    private void tick(ServerLevel level, BlockPos pos, BlockState state) {
        if (level.getGameTime() % 20 == 0) {
            updateTemperature(level, pos);
        }
        FoundryInput in = input();
        Optional<RecipeHolder<ForgingRecipe>> forge = forging.getRecipeFor(in, level)
                .filter(r -> canForge(r.value()));
        Optional<RecipeHolder<AlloyingRecipe>> alloy = forge.isPresent() ? Optional.empty()
                : alloying.getRecipeFor(in, level).filter(r -> canAlloy(r.value(), in));
        boolean running = forge.isPresent() || alloy.isPresent();
        if (running == idle) {
            idle = !running;
            level.setBlock(pos, state.setValue(FoundryBlock.LIT, running), 3);
            level.updateNeighbourForOutputSignal(pos, state.getBlock());
        }
        if (!running) {
            progress = 0;
            return;
        }
        int interval = forge.map(r -> r.value().interval()).orElse(1);
        if (interval <= 1 || level.getGameTime() % interval == 0) {
            progress++;
        }
        if (progress >= operationTicks()) {
            progress = 0;
            if (forge.isPresent()) {
                forge(forge.get().value());
            } else {
                alloy(level, alloy.get().value(), in);
            }
        }
        setChanged();
    }

    private void updateTemperature(ServerLevel level, BlockPos pos) {
        int target = Ambient.celsius(level, pos);
        if (Ambient.touchesWater(level, pos)) {
            target /= 2;
        }
        Direction ice = Ambient.faceTouching(level, pos, Blocks.ICE, Blocks.PACKED_ICE);
        if (ice != null) {
            if (target > 0) {
                target /= 4;
            }
            level.setBlockAndUpdate(pos.relative(ice), Blocks.WATER.defaultBlockState());
        }
        int heat = 0;
        if (Ambient.touchesFire(level, pos)) {
            heat += target >= 100 ? 100 : 200;
        }
        if (Ambient.touchesLava(level, pos)) {
            heat += target >= 100 ? 400 : 600;
        }
        target += heat;

        int t = temperature;
        if (t > target) {
            t--;
        }
        if (t > target * 2) {
            t--;
        }
        if (t < target) {
            t++;
        }
        if (t * 2 < target) {
            t++;
        }
        temperature = Math.min(t, MAX_TEMPERATURE);
        if (temperature > 100) {
            melt(level, pos);
        }
        setChanged();
    }

    private static void melt(ServerLevel level, BlockPos pos) {
        Direction snow = Ambient.faceTouching(level, pos, Blocks.SNOW_BLOCK, Blocks.SNOW);
        if (snow != null) {
            level.removeBlock(pos.relative(snow), false);
        }
        Direction ice = Ambient.faceTouching(level, pos, Blocks.ICE);
        if (ice != null) {
            level.setBlockAndUpdate(pos.relative(ice), Blocks.WATER.defaultBlockState());
        }
    }

    public FoundryInput input() {
        return new FoundryInput(items.subList(GRID, ADDITIVES), items.subList(ADDITIVES, OUTPUTS), temperature);
    }

    /** With "keep last" on, a process never takes the last item of a grid slot. */
    private boolean wouldEmptyGrid() {
        if (!keepLast) {
            return false;
        }
        for (int i = GRID; i < ADDITIVES; i++) {
            if (items.get(i).getCount() == 1) {
                return true;
            }
        }
        return false;
    }

    private boolean canForge(ForgingRecipe r) {
        return !wouldEmptyGrid() && room(r.result().create()) >= r.result().count();
    }

    private boolean canAlloy(AlloyingRecipe r, FoundryInput in) {
        if (wouldEmptyGrid()) {
            return false;
        }
        if (r.needsEmptyOutput()) {
            return items.subList(OUTPUTS, PATTERN).stream().allMatch(ItemStack::isEmpty);
        }
        ItemStackTemplate out = r.results().getFirst();
        return room(out.create()) >= out.count() * r.produced(in);
    }

    /** How many of {@code stack} the output slots can still take. */
    private int room(ItemStack stack) {
        int n = 0;
        for (int i = OUTPUTS; i < PATTERN; i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) {
                n += stack.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(s, stack)) {
                n += s.getMaxStackSize() - s.getCount();
            }
        }
        return n;
    }

    /** Fills slots that already hold the item, then empty ones; drops what does not fit. */
    private void store(ItemStack stack) {
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = OUTPUTS; i < PATTERN && !stack.isEmpty(); i++) {
                ItemStack s = items.get(i);
                if (pass == 0 && ItemStack.isSameItemSameComponents(s, stack)) {
                    int n = Math.min(stack.getCount(), s.getMaxStackSize() - s.getCount());
                    s.grow(n);
                    stack.shrink(n);
                } else if (pass == 1 && s.isEmpty()) {
                    items.set(i, stack.split(stack.getMaxStackSize()));
                }
            }
        }
        if (!stack.isEmpty() && level != null) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                    worldPosition.getY() + 1, worldPosition.getZ() + 0.5, stack);
        }
    }

    private void useGrid() {
        for (int i = GRID; i < ADDITIVES; i++) {
            items.get(i).shrink(1);
        }
    }

    private void forge(ForgingRecipe r) {
        ItemStack out = r.result().create();
        experience += out.getCount() * r.experience();
        store(out);
        useGrid();
    }

    private void alloy(ServerLevel level, AlloyingRecipe r, FoundryInput in) {
        int made = r.produced(in);
        int n = made;
        var random = level.getRandom();
        if (r.bonus() > 0 && random.nextDouble() < Math.pow(1.005, n * n) - 1) {
            n = (int) (n * (1 + random.nextFloat() * r.bonus()));
        }
        for (ItemStackTemplate t : r.results()) {
            store(t.create().copyWithCount(t.count() * n));
        }
        experience += r.experience() * n;

        List<Optional<Additive>> additives = r.additives();
        for (int i = 0; i < additives.size(); i++) {
            Additive a = additives.get(i).orElse(null);
            if (a == null) {
                continue;
            }
            for (int k = 0; k < a.count(); k++) {
                if (random.nextFloat() < a.chance(made)) {
                    items.get(ADDITIVES + i).shrink(1);
                }
            }
        }
        useGrid();
    }

    /** Gives the stored experience to whoever takes the products. */
    public void releaseExperience(ServerLevel level, Vec3 at) {
        int n = Mth.floor(experience);
        if (level.getRandom().nextFloat() < Mth.frac(experience)) {
            n++;
        }
        experience = 0;
        if (n > 0) {
            ExperienceOrb.award(level, at, n);
        }
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level instanceof ServerLevel server) {
            releaseExperience(server, Vec3.atCenterOf(pos));
        }
    }

    /*
     * Automation: products come out of any face. A grid stack only joins
     * slots that already hold it; otherwise it goes where some recipe takes
     * it, additive slots first.
     */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUTPUTS && slot < PATTERN;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot >= OUTPUTS || !(level instanceof ServerLevel server)) {
            return false;
        }
        ItemStack pattern = items.get(PATTERN);
        if (slot < ADDITIVES && !pattern.isEmpty()) {
            return CraftingPattern.of(pattern).admits(CraftingPattern.Mode.FOUNDRY, slot - GRID, stack,
                    items.get(slot));
        }
        if (isLocked(slot)) {
            return false;
        }
        if (slot < ADDITIVES) {
            boolean held = false;
            for (int i = GRID; i < ADDITIVES; i++) {
                held |= ItemStack.isSameItemSameComponents(items.get(i), stack);
            }
            if (held) {
                return ItemStack.isSameItemSameComponents(items.get(slot), stack);
            }
        }
        var recipes = server.recipeAccess().recipeMap().byType(TorsionRecipes.ALLOYING.get());
        for (RecipeHolder<AlloyingRecipe> h : recipes) {
            AlloyingRecipe r = h.value();
            if (slot < ADDITIVES ? r.main().test(stack)
                    : r.additives().get(slot - ADDITIVES).map(a -> a.item().test(stack)).orElse(false)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("temperature", temperature);
        out.putInt("progress", progress);
        out.putFloat("experience", experience);
        out.putBoolean("keep_last", keepLast);
        out.putInt("locked", locked);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        temperature = in.getIntOr("temperature", 0);
        progress = in.getIntOr("progress", 0);
        experience = in.getFloatOr("experience", 0);
        keepLast = in.getBooleanOr("keep_last", false);
        locked = in.getIntOr("locked", 0);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new FoundryMenu(id, inv, this, data);
    }
}
