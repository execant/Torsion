/*
 * Item filter: takes into its buffer only items that match its template by
 * the rules set, and none on its blacklist, while powered
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.Codec;

import dev.execant.torsion.machine.MachineContainer;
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
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ItemFilterBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider {
    static final long MIN_POWER = 1024;

    public static final int TEMPLATE = 0;
    public static final int BUFFER = 1;
    public static final int BLACKLIST = 2;
    public static final int BLACKLIST_SLOTS = 16;
    static final int SIZE = BLACKLIST + BLACKLIST_SLOTS;
    private static final int[] BUFFER_ONLY = {BUFFER};
    private static final Codec<Map<String, Integer>> RULES = Codec.unboundedMap(Codec.STRING, Codec.INT);

    /* Menu data: the rules for the item, its components, its mod and its tags, then one per tag shown */
    public static final int ITEM = 0;
    public static final int COMPONENTS = 1;
    public static final int MOD = 2;
    public static final int TAGS = 3;
    public static final int TAG_RULES = 4;
    /** Tags of the template the screen can set; any more always have to match. */
    public static final int MAX_TAGS = 32;
    static final int DATA = TAG_RULES + MAX_TAGS;
    public static final int POWERED = DATA;

    public enum Rule {
        MATCH, MISMATCH, IGNORE;

        boolean check(boolean match) {
            return this == IGNORE || match == (this == MATCH);
        }

        Rule next() {
            return values()[(ordinal() + 1) % 3];
        }
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final Rule[] rules = {Rule.MATCH, Rule.MATCH, Rule.MATCH, Rule.MATCH};
    private final Map<Identifier, Rule> tagRules = new HashMap<>();
    private boolean powered;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < TAG_RULES) {
                return rules[i].ordinal();
            }
            if (i == POWERED) {
                return powered ? 1 : 0;
            }
            List<TagKey<Item>> tags = tags(items.get(TEMPLATE));
            return i - TAG_RULES < tags.size() ? tagRule(tags.get(i - TAG_RULES)).ordinal() : 0;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA + 1;
        }
    };

    public ItemFilterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ITEM_FILTER.get(), pos, state);
    }

    /** The template's tags in a fixed order, the first MAX_TAGS of them. */
    public static List<TagKey<Item>> tags(ItemStack template) {
        return template.typeHolder().tags().sorted((a, b) -> a.location().compareTo(b.location()))
                .limit(MAX_TAGS).toList();
    }

    private Rule tagRule(TagKey<Item> tag) {
        return tagRules.getOrDefault(tag.location(), Rule.MATCH);
    }

    /** Steps rule {@code i} of the menu data on to its next setting. */
    public void cycle(int i) {
        if (i < TAG_RULES) {
            rules[i] = rules[i].next();
        } else {
            List<TagKey<Item>> tags = tags(items.get(TEMPLATE));
            if (i - TAG_RULES >= tags.size()) {
                return;
            }
            Identifier id = tags.get(i - TAG_RULES).location();
            tagRules.put(id, tagRules.getOrDefault(id, Rule.MATCH).next());
        }
        setChanged();
    }

    /** Whether {@code stack} passes the rules against the template; a redstone signal turns the answer over. */
    public boolean matches(ItemStack stack) {
        ItemStack t = items.get(TEMPLATE);
        if (t.isEmpty() || stack.isEmpty()) {
            return false;
        }
        boolean pass = rules[ITEM].check(stack.is(t.getItem()))
                && rules[MOD].check(stack.typeHolder().unwrapKey().map(k -> k.identifier().getNamespace())
                        .equals(t.typeHolder().unwrapKey().map(k -> k.identifier().getNamespace())))
                && rules[COMPONENTS].check(Objects.equals(stack.getComponentsPatch(), t.getComponentsPatch()));
        if (pass && rules[TAGS] != Rule.IGNORE) {
            for (TagKey<Item> tag : t.typeHolder().tags().toList()) {
                pass &= tagRule(tag).check(stack.typeHolder().is(tag));
            }
        }
        boolean signal = level != null && level.hasNeighborSignal(worldPosition);
        return pass != signal;
    }

    private boolean blacklisted(ItemStack stack) {
        for (int i = BLACKLIST; i < SIZE; i++) {
            if (ItemStack.isSameItemSameComponents(items.get(i), stack)) {
                return true;
            }
        }
        return false;
    }

    /** Whether the buffer takes {@code stack} now. */
    public boolean accepts(ItemStack stack) {
        return powered && !blacklisted(stack) && matches(stack);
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
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return BUFFER_ONLY;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot != BUFFER || accepts(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return slot == BUFFER && accepts(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == BUFFER;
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
        return new ItemFilterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        for (int i = 0; i < rules.length; i++) {
            out.putInt("rule" + i, rules[i].ordinal());
        }
        Map<String, Integer> tags = new HashMap<>();
        tagRules.forEach((id, r) -> tags.put(id.toString(), r.ordinal()));
        out.store("tags", RULES, tags);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        for (int i = 0; i < rules.length; i++) {
            rules[i] = Rule.values()[Math.clamp(in.getIntOr("rule" + i, 0), 0, 2)];
        }
        tagRules.clear();
        in.read("tags", RULES).ifPresent(m -> m.forEach((id, r) -> {
                    Identifier key = Identifier.tryParse(id);
                    if (key != null) {
                        tagRules.put(key, Rule.values()[Math.clamp(r, 0, 2)]);
                    }
                }));
    }
}
