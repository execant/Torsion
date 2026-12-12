/*
 * Auto crafter: eighteen crafting patterns, each with an output slot and
 * a slot for what its ingredients leave behind. A craft takes the
 * ingredients from the inventory above; what is missing it makes first
 * from its other patterns, or takes from what they have made.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.tool.CraftingPattern;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;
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
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jspecify.annotations.Nullable;

public final class AutoCrafterBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider {
    public static final int PATTERNS = 18;
    public static final int OUTPUTS = PATTERNS;
    public static final int LEFTOVERS = 2 * PATTERNS;
    public static final int SIZE = 3 * PATTERNS;
    static final long MIN_POWER = 1024;
    /** Menu data: the mode, whether it has power, and which slots just crafted, nine to a value. */
    public static final int DATA = 4;
    /* Ticks a slot shows that it crafted */
    private static final int FLASH = 5;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final int[] flash = new int[PATTERNS];
    /* Off: crafts a round on request from the screen */
    private boolean continuous;
    private boolean powered;
    /* The crafter's slots as a request found them, kept once it starts making ingredients */
    private @Nullable List<ItemStack> saved;
    /* Leftovers with no room in their slot, thrown out once the request's craft goes through */
    private final List<ItemStack> spill = new ArrayList<>();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> continuous ? 1 : 0;
                case 1 -> powered ? 1 : 0;
                default -> flashing(i - 2);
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

    public AutoCrafterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AUTO_CRAFTER.get(), pos, state);
    }

    private int flashing(int half) {
        int bits = 0;
        for (int i = 0; i < 9; i++) {
            bits |= flash[half * 9 + i] > 0 ? 1 << i : 0;
        }
        return bits;
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    public boolean continuous() {
        return continuous;
    }

    public void toggleMode() {
        continuous = !continuous;
        setChanged();
    }

    /** A pattern the crafter can follow: a crafting table recipe that makes something. */
    public static boolean usable(ItemStack stack) {
        CraftingPattern p = CraftingPattern.of(stack);
        return stack.is(TorsionItems.CRAFTING_PATTERN.get()) && p.mode() == CraftingPattern.Mode.CRAFTING
                && p.output().isPresent();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        powered = in.power() >= MIN_POWER;
        for (int i = 0; i < PATTERNS; i++) {
            flash[i] = Math.max(0, flash[i] - 1);
        }
        if (powered && continuous) {
            for (int i = 0; i < PATTERNS; i++) {
                request(level, i);
            }
        }
    }

    /** Crafts once from pattern {@code slot} if it has the power and the ingredients. */
    public boolean request(ServerLevel level, int slot) {
        if (!powered || !ready(slot)) {
            return false;
        }
        ResourceHandler<ItemResource> above = level.getCapability(Capabilities.Item.BLOCK, worldPosition.above(),
                Direction.DOWN);
        saved = null;
        spill.clear();
        try (Transaction tx = Transaction.openRoot()) {
            if (craft(above, tx, slot, new ArrayDeque<>())) {
                tx.commit();
                spill.forEach(s -> Containers.dropItemStack(level, worldPosition.getX() + 0.5,
                        worldPosition.getY() + 1, worldPosition.getZ() + 0.5, s));
                setChanged();
                return true;
            }
        }
        if (saved != null) {
            for (int i = 0; i < SIZE; i++) {
                items.set(i, saved.get(i));
            }
        }
        return false;
    }

    private boolean ready(int slot) {
        ItemStack pattern = items.get(slot);
        return usable(pattern) && fits(OUTPUTS + slot, CraftingPattern.of(pattern).result())
                && items.get(LEFTOVERS + slot).isEmpty();
    }

    /*
     * One craft of pattern {@code slot}, taking from {@code above} inside {@code tx}; request() puts
     * the crafter's own slots back if it fails. {@code making} holds the items being made further up,
     * which no pattern below may need again.
     */
    private boolean craft(@Nullable ResourceHandler<ItemResource> above, TransactionContext tx, int slot,
            Deque<ItemStack> making) {
        if (!ready(slot)) {
            return false;
        }
        CraftingPattern p = CraftingPattern.of(items.get(slot));
        ItemStack out = p.result();
        making.push(out);
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack need : needs(p)) {
            int got = above == null ? 0 : above.extract(ItemResource.of(need), need.getCount(), tx);
            if (got < need.getCount() && !made(above, tx, need, need.getCount() - got, making)) {
                making.pop();
                return false;
            }
            ItemStackTemplate rest = need.getCraftingRemainder();
            if (rest != null) {
                left.add(rest.create().copyWithCount(rest.count() * need.getCount()));
            }
        }
        making.pop();
        store(OUTPUTS + slot, out);
        for (ItemStack rest : left) {
            if (fits(LEFTOVERS + slot, rest)) {
                store(LEFTOVERS + slot, rest);
            } else {
                spill.add(rest);
            }
        }
        flash[slot] = FLASH;
        return true;
    }

    /* Takes {@code count} of {@code need} from what other patterns have made, crafting more if need be */
    private boolean made(@Nullable ResourceHandler<ItemResource> above, TransactionContext tx, ItemStack need,
            int count, Deque<ItemStack> making) {
        if (making.stream().anyMatch(m -> ItemStack.isSameItemSameComponents(m, need))) {
            return false;
        }
        if (saved == null) {
            saved = items.stream().map(ItemStack::copy).toList();
        }
        for (int i = 0; i < PATTERNS && count > 0; i++) {
            if (!usable(items.get(i)) || !ItemStack.isSameItemSameComponents(CraftingPattern.of(items.get(i))
                    .result(), need)) {
                continue;
            }
            count -= take(OUTPUTS + i, count);
            while (count > 0 && craft(above, tx, i, making)) {
                count -= take(OUTPUTS + i, count);
            }
        }
        return count <= 0;
    }

    /* The grid's items merged by kind, one of each slot's */
    private static List<ItemStack> needs(CraftingPattern p) {
        List<ItemStack> needs = new ArrayList<>();
        for (ItemStack s : p.items()) {
            if (s.isEmpty()) {
                continue;
            }
            ItemStack same = needs.stream().filter(n -> ItemStack.isSameItemSameComponents(n, s)).findFirst()
                    .orElse(null);
            if (same != null) {
                same.grow(1);
            } else {
                needs.add(s.copyWithCount(1));
            }
        }
        return needs;
    }

    private boolean fits(int slot, ItemStack stack) {
        ItemStack held = items.get(slot);
        return held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack)
                && held.getCount() + stack.getCount() <= held.getMaxStackSize();
    }

    private void store(int slot, ItemStack stack) {
        if (items.get(slot).isEmpty()) {
            items.set(slot, stack.copy());
        } else {
            items.get(slot).grow(stack.getCount());
        }
    }

    private int take(int slot, int count) {
        return items.get(slot).split(count).getCount();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 1;
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < OUTPUTS && items.get(slot).isEmpty() && usable(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot >= OUTPUTS;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putBoolean("continuous", continuous);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        continuous = in.getBooleanOr("continuous", false);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AutoCrafterMenu(id, inv, this, data);
    }
}
