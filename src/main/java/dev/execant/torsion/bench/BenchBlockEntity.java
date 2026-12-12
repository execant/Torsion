/*
 * Engineering bench: crafts machines, recycles steel parts, takes machines
 * apart; a redstone upgrade does either every 6 ticks while unpowered
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.bench;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import dev.execant.torsion.gear.Jetpack;
import dev.execant.torsion.gear.NightVisionGogglesItem;
import dev.execant.torsion.gear.SpringBootsItem;
import dev.execant.torsion.item.ChargeableItem;
import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.RedstoneCycle;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionRecipes;
import dev.execant.torsion.tool.CraftingPattern;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.Tags;
import org.jspecify.annotations.Nullable;

public class BenchBlockEntity extends BlockEntity implements MachineContainer, MenuProvider, Upgradeable {
    public static final int GRID = 0;
    public static final int TRAY = 9;
    public static final int PATTERN = 18;
    public static final int SIZE = 19;
    private static final int CENTRE = 4;
    private static final int[] GRID_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final int[] TRAY_SLOTS = {9, 10, 11, 12, 13, 14, 15, 16, 17};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final RecipeManager.CachedCheck<CraftingInput, EngineeringRecipe> engineering =
            RecipeManager.createCheck(TorsionRecipes.ENGINEERING.get());
    private final RecipeManager.CachedCheck<CraftingInput, CraftingRecipe> crafting =
            RecipeManager.createCheck(RecipeType.CRAFTING);
    private final RecipeManager.CachedCheck<CraftingInput, RecyclingRecipe> recycling =
            RecipeManager.createCheck(TorsionRecipes.RECYCLING.get());
    private boolean powered;
    private boolean clock;

    public BenchBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ENGINEERING_BENCH.get(), pos, state);
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    private List<ItemStack> grid() {
        return items.subList(GRID, TRAY);
    }

    /* Bench work no recipe can express: what comes out, and what each grid slot holds after */
    private record Special(ItemStack out, List<ItemStack> left) {
    }

    private @Nullable Special special() {
        Special w = swap();
        if (w == null) {
            w = nightVision();
        }
        if (w == null) {
            w = springs();
        }
        if (w == null) {
            w = packPlate();
        }
        if (w == null) {
            w = packFitting();
        }
        return w != null ? w : visor();
    }

    private static List<ItemStack> emptyGrid() {
        return new ArrayList<>(Collections.nCopies(9, ItemStack.EMPTY));
    }

    /* With just two stacks in the grid, their slots, the one {@code first} accepts first */
    private int @Nullable [] pair(Predicate<ItemStack> first) {
        List<Integer> f = new ArrayList<>();
        for (int i = GRID; i < TRAY; i++) {
            if (!items.get(i).isEmpty()) {
                f.add(i);
            }
        }
        if (f.size() != 2) {
            return null;
        }
        return first.test(items.get(f.get(1))) ? new int[] {f.get(1), f.get(0)} : new int[] {f.get(0), f.get(1)};
    }

    /* A charged tool and a tension coil alone in the grid trade their charges; the coil stays */
    private @Nullable Special swap() {
        int[] p = pair(s -> s.getItem() instanceof TensionCoilItem);
        if (p == null) {
            return null;
        }
        ItemStack coil = items.get(p[0]);
        ItemStack tool = items.get(p[1]);
        if (!(coil.getItem() instanceof TensionCoilItem) || !(tool.getItem() instanceof ChargeableItem)) {
            return null;
        }
        List<ItemStack> left = emptyGrid();
        left.set(p[0], charged(coil, TensionCoilItem.charge(tool)));
        return new Special(charged(tool, TensionCoilItem.charge(coil)), left);
    }

    private static ItemStack charged(ItemStack stack, int charge) {
        ItemStack out = stack.copy();
        TensionCoilItem.setCharge(out, charge);
        return out;
    }

    /* A bedrock helmet and night vision goggles alone in the grid make one helmet that sees in the dark */
    private @Nullable Special nightVision() {
        int[] p = pair(s -> s.getItem() instanceof NightVisionGogglesItem);
        if (p == null || !(items.get(p[0]).getItem() instanceof NightVisionGogglesItem)
                || !bareHelmet(items.get(p[1]), TorsionComponents.NIGHT_VISION.get())) {
            return null;
        }
        return new Special(fitted(items.get(p[1]), TorsionComponents.NIGHT_VISION.get()), emptyGrid());
    }

    /* Bedrock boots and spring boots alone in the grid make bedrock spring boots, the springs' charge lost */
    private @Nullable Special springs() {
        int[] p = pair(s -> s.getItem() instanceof SpringBootsItem);
        if (p == null || !(items.get(p[0]).getItem() instanceof SpringBootsItem)
                || !items.get(p[1]).is(TorsionItems.BEDROCK_BOOTS.get()) || items.get(p[1]).getCount() != 1) {
            return null;
        }
        return new Special(items.get(p[1]).transmuteCopy(TorsionItems.BEDROCK_SPRING_BOOTS.get()), emptyGrid());
    }

    /* A visor over a bedrock helmet in the centre: stained glass, a diamond and stained glass across the top */
    private @Nullable Special visor() {
        ItemStack helmet = items.get(CENTRE);
        if (!bareHelmet(helmet, TorsionComponents.VISOR.get()) || !stained(items.get(0))
                || !items.get(1).is(Items.DIAMOND) || !stained(items.get(2))) {
            return null;
        }
        for (int i = 3; i < TRAY; i++) {
            if (i != CENTRE && !items.get(i).isEmpty()) {
                return null;
            }
        }
        List<ItemStack> left = emptyGrid();
        for (int i = 0; i < 3; i++) {
            left.set(i, items.get(i).copyWithCount(items.get(i).getCount() - 1));
        }
        return new Special(fitted(helmet, TorsionComponents.VISOR.get()), left);
    }

    /* A bare jetpack and a steel or bedrock chestplate alone in the grid make one; the pack keeps its fuel */
    private @Nullable Special packPlate() {
        int[] p = pair(s -> s.is(TorsionItems.JETPACK.get()));
        if (p == null || !items.get(p[0]).is(TorsionItems.JETPACK.get()) || items.get(p[1]).getCount() != 1) {
            return null;
        }
        ItemStack plate = items.get(p[1]);
        Item made = plate.is(TorsionItems.BEDROCK_CHESTPLATE.get()) ? TorsionItems.BEDROCK_JETPACK.get()
                : plate.is(TorsionItems.STEEL_CHESTPLATE.get()) ? TorsionItems.STEEL_JETPACK.get() : null;
        if (made == null) {
            return null;
        }
        ItemStack out = items.get(p[0]).transmuteCopy(made);
        out.set(DataComponents.ENCHANTMENTS, plate.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        out.setDamageValue(plate.getDamageValue());
        return new Special(out, emptyGrid());
    }

    /*
     * Fittings for a jetpack in the centre, each once: cooling fins either side of it,
     * a gas turbine below, wings of three ingots of its own metal across the top
     */
    private @Nullable Special packFitting() {
        ItemStack pack = items.get(CENTRE);
        if (!(pack.getItem() instanceof Jetpack j) || pack.getCount() != 1) {
            return null;
        }
        ItemStack out = pack.copy();
        int[] used;
        if (!pack.has(TorsionComponents.PACK_FINS) && only(TorsionItems.COOLING_FIN.get(), 3, 5)) {
            out.set(TorsionComponents.PACK_FINS, Unit.INSTANCE);
            used = new int[] {3, 5};
        } else if (!pack.has(TorsionComponents.PACK_TURBINE) && only(TorsionItems.GAS_TURBINE.get(), 7)) {
            out.set(TorsionComponents.PACK_TURBINE, Unit.INSTANCE);
            used = new int[] {7};
        } else if (!pack.has(TorsionComponents.PACK_WINGS) && only(j.ingot(), 0, 1, 2)) {
            out.set(TorsionComponents.PACK_WINGS, true);
            used = new int[] {0, 1, 2};
        } else {
            return null;
        }
        List<ItemStack> left = emptyGrid();
        for (int i : used) {
            left.set(i, items.get(i).copyWithCount(items.get(i).getCount() - 1));
        }
        return new Special(out, left);
    }

    /* Whether {@code item} is in each of {@code slots} and nothing but the centre is anywhere else */
    private boolean only(Item item, int... slots) {
        for (int i = GRID; i < TRAY; i++) {
            boolean wanted = false;
            for (int s : slots) {
                wanted |= s == i;
            }
            if (wanted ? !items.get(i).is(item) : i != CENTRE && !items.get(i).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private static boolean bareHelmet(ItemStack stack, DataComponentType<Unit> upgrade) {
        return stack.is(TorsionItems.BEDROCK_HELMET.get()) && stack.getCount() == 1 && !stack.has(upgrade);
    }

    private static boolean stained(ItemStack stack) {
        return stack.is(Tags.Items.GLASS_BLOCKS) && stack.is(Tags.Items.DYED);
    }

    private static ItemStack fitted(ItemStack helmet, DataComponentType<Unit> upgrade) {
        ItemStack out = helmet.copy();
        out.set(upgrade, Unit.INSTANCE);
        return out;
    }

    /** What one craft would give, engineering recipes first. */
    public ItemStack result(ServerLevel level) {
        Special w = special();
        if (w != null) {
            return w.out().copy();
        }
        CraftingInput in = CraftingInput.of(3, 3, grid());
        Optional<RecipeHolder<EngineeringRecipe>> e = engineering.getRecipeFor(in, level);
        if (e.isPresent()) {
            return e.get().value().assemble(in);
        }
        return crafting.getRecipeFor(in, level).map(r -> r.value().assemble(in)).orElse(ItemStack.EMPTY);
    }

    /** Uses one item of every grid slot and returns the product, or nothing. */
    public ItemStack craft(ServerLevel level) {
        Special w = special();
        if (w != null) {
            for (int i = GRID; i < TRAY; i++) {
                items.set(i, w.left().get(i - GRID));
            }
            setChanged();
            return w.out();
        }
        CraftingInput.Positioned at = CraftingInput.ofPositioned(3, 3, grid());
        CraftingInput in = at.input();
        ItemStack out;
        List<ItemStack> rest = List.of();
        Optional<RecipeHolder<EngineeringRecipe>> e = engineering.getRecipeFor(in, level);
        if (e.isPresent()) {
            out = e.get().value().assemble(in);
        } else {
            Optional<RecipeHolder<CraftingRecipe>> c = crafting.getRecipeFor(in, level);
            if (c.isEmpty()) {
                return ItemStack.EMPTY;
            }
            out = c.get().value().assemble(in);
            rest = c.get().value().getRemainingItems(in);
        }
        for (int i = GRID; i < TRAY; i++) {
            items.get(i).shrink(1);
        }
        for (int r = 0; r < in.height(); r++) {
            for (int c = 0; c < in.width(); c++) {
                ItemStack left = rest.isEmpty() ? ItemStack.EMPTY : rest.get(c + r * in.width());
                if (!left.isEmpty()) {
                    giveBack((r + at.top()) * 3 + c + at.left(), left);
                }
            }
        }
        setChanged();
        return out;
    }

    private void giveBack(int slot, ItemStack stack) {
        ItemStack s = items.get(slot);
        if (s.isEmpty()) {
            items.set(slot, stack);
        } else if (ItemStack.isSameItemSameComponents(s, stack) && s.getCount() + stack.getCount()
                <= s.getMaxStackSize()) {
            s.grow(stack.getCount());
        } else {
            drop(stack);
        }
    }

    private void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
                worldPosition.getZ() + 0.5, stack);
    }

    /** Recycles the grid into scrap or splits the machine in its centre; false if neither applies. */
    public boolean takeApart(ServerLevel level) {
        CraftingInput in = CraftingInput.of(3, 3, grid());
        Optional<RecipeHolder<RecyclingRecipe>> r = recycling.getRecipeFor(in, level);
        if (r.isPresent()) {
            return recycle(r.get().value());
        }
        return unplate(level) || disassemble(level);
    }

    /* A steel or bedrock jetpack alone in the centre parts into its chestplate and the bare pack */
    private boolean unplate(ServerLevel level) {
        ItemStack pack = items.get(CENTRE);
        if (!(pack.getItem() instanceof Jetpack j) || j.plate() == Items.AIR || !only(Items.AIR)) {
            return false;
        }
        ItemStack plate = new ItemStack(j.plate());
        plate.set(DataComponents.ENCHANTMENTS, pack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        plate.setDamageValue(pack.getDamageValue());
        ItemStack bare = pack.transmuteCopy(TorsionItems.JETPACK.get());
        bare.remove(DataComponents.ENCHANTMENTS);
        bare.remove(DataComponents.DAMAGE);
        if (!fits(TRAY, plate) || !fits(TRAY + 1, bare)) {
            return false;
        }
        add(TRAY, plate);
        add(TRAY + 1, bare);
        pack.shrink(1);
        setChanged();
        return true;
    }

    private boolean recycle(RecyclingRecipe r) {
        List<ItemStack> scrap = r.split();
        for (int i = 0; i < scrap.size(); i++) {
            if (i >= TRAY_SLOTS.length || !fits(TRAY + i, scrap.get(i))) {
                return false;
            }
        }
        for (int i = 0; i < scrap.size(); i++) {
            add(TRAY + i, scrap.get(i));
        }
        for (int i = GRID; i < TRAY; i++) {
            items.get(i).shrink(1);
        }
        setChanged();
        return true;
    }

    private boolean fits(int slot, ItemStack stack) {
        ItemStack s = items.get(slot);
        return s.isEmpty() || ItemStack.isSameItemSameComponents(s, stack)
                && s.getCount() + stack.getCount() <= s.getMaxStackSize();
    }

    private void add(int slot, ItemStack stack) {
        if (items.get(slot).isEmpty()) {
            items.set(slot, stack.copy());
        } else {
            items.get(slot).grow(stack.getCount());
        }
    }

    /*
     * Only an untouched machine alone in the centre comes apart: worn,
     * lubricated or otherwise changed items carry components the recipe
     * result does not have, so they match no recipe.
     */
    private boolean disassemble(ServerLevel level) {
        ItemStack centre = items.get(CENTRE);
        for (int i = GRID; i < TRAY; i++) {
            if (i != CENTRE && !items.get(i).isEmpty()) {
                return false;
            }
        }
        if (centre.isEmpty()) {
            return false;
        }
        for (RecipeHolder<EngineeringRecipe> h : level.recipeAccess().recipeMap()
                .byType(TorsionRecipes.ENGINEERING.get())) {
            EngineeringRecipe e = h.value();
            ItemStack made = e.result().create();
            if (ItemStack.isSameItemSameComponents(made, centre) && centre.getCount() >= made.getCount()
                    && unpack(e, made.getCount())) {
                return true;
            }
        }
        return false;
    }

    /* items() is deprecated for display use, but nothing else lists a custom ingredient */
    @SuppressWarnings("deprecation")
    private boolean unpack(EngineeringRecipe e, int count) {
        var pattern = e.pattern();
        List<Optional<Ingredient>> cells = pattern.ingredients();
        ItemStack[] parts = new ItemStack[9];
        for (int r = 0; r < pattern.height(); r++) {
            for (int c = 0; c < pattern.width(); c++) {
                Optional<Ingredient> cell = cells.get(c + r * pattern.width());
                int slot = r * 3 + c;
                parts[slot] = cell.flatMap(i -> i.items().findFirst()).map(ItemStack::new).orElse(ItemStack.EMPTY);
                if (!parts[slot].isEmpty() && !fits(TRAY + slot, parts[slot])) {
                    return false;
                }
            }
        }
        items.get(CENTRE).shrink(count);
        for (int i = 0; i < 9; i++) {
            if (parts[i] != null && !parts[i].isEmpty()) {
                add(TRAY + i, parts[i]);
            }
        }
        setChanged();
        return true;
    }

    /** A rising redstone edge crafts once into the tray, else takes the grid apart. */
    public void setPowered(ServerLevel level, boolean on) {
        if (on && !powered) {
            pulse(level);
        }
        powered = on;
        setChanged();
    }

    private void pulse(ServerLevel level) {
        ItemStack out = result(level);
        if (!out.isEmpty() && fits(TRAY + CENTRE, out)) {
            add(TRAY + CENTRE, craft(level));
        } else {
            takeApart(level);
        }
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, BenchBlockEntity be) {
        if (be.clock && level.getGameTime() % RedstoneCycle.CLICK_TICKS == 0 && !level.hasNeighborSignal(pos)
                && !be.grid().stream().allMatch(ItemStack::isEmpty)) {
            be.pulse((ServerLevel) level);
            level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, 0.675F);
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (clock) {
            Upgradeable.drop(level, pos, TorsionItems.REDSTONE_UPGRADE);
        }
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (clock || !upgrade.is(TorsionItems.REDSTONE_UPGRADE)) {
            return false;
        }
        clock = true;
        setChanged();
        return true;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return side == Direction.DOWN ? TRAY_SLOTS : GRID_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        ItemStack pattern = items.get(PATTERN);
        return slot < TRAY && (pattern.isEmpty()
                || CraftingPattern.of(pattern).admits(CraftingPattern.Mode.BENCH, slot - GRID, stack, items.get(slot)));
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= TRAY && slot < PATTERN;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putBoolean("powered", powered);
        out.putBoolean("clock", clock);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        powered = in.getBooleanOr("powered", false);
        clock = in.getBooleanOr("clock", false);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new BenchMenu(id, inv, this);
    }
}
