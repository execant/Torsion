/*
 * Item pump: blows a stream of items out of the inventory behind it into
 * the one in front, along a line of further pumps if need be, or out
 * into the open; its power sets how many a tick, a filter which
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import java.util.HashSet;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class ItemPumpBlockEntity extends DriveBlockEntity implements MenuProvider {
    static final long MIN_POWER = 1024;
    static final int MIN_SPEED = 256;
    /** Filter slots. */
    public static final int FILTERS = 18;
    /** Menu data: the three switches. */
    public static final int WHITELIST = 0;
    public static final int TAGS = 1;
    public static final int COMPONENTS = 2;
    public static final int DATA = 3;

    private static final Set<String> MATERIAL_FORMS = Set.of("ores", "raw_materials", "ingots", "nuggets",
            "dusts", "gems", "storage_blocks", "rods", "plates", "gears", "wires", "crops", "seeds", "dyes");

    private final SimpleContainer filters = new SimpleContainer(FILTERS) {
        @Override
        public void setChanged() {
            super.setChanged();
            ItemPumpBlockEntity.this.setChanged();
        }
    };
    /* Off: moves all but the filter's items */
    private boolean whitelist;
    /* Items of one material in one form, sharing a tag such as c:ores/iron, count as the same */
    private boolean tags = true;
    /* Items must carry the same data, such as damage or enchantments, to match */
    private boolean components;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case WHITELIST -> whitelist ? 1 : 0;
                case TAGS -> tags ? 1 : 0;
                default -> components ? 1 : 0;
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

    public ItemPumpBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ITEM_PUMP.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(ItemPumpBlock.FACING);
    }

    public void setFilter(int slot, ItemStack stack) {
        filters.setItem(slot, stack.copyWithCount(1));
    }

    /** Flips switch {@code i} of the menu data. */
    public void toggle(int i) {
        switch (i) {
            case WHITELIST -> whitelist = !whitelist;
            case TAGS -> tags = !tags;
            default -> components = !components;
        }
        setChanged();
    }

    /* Items blown a tick: one for each 1024 W */
    static int perTick(long power) {
        return (int) Math.min(Integer.MAX_VALUE, power / MIN_POWER);
    }

    boolean passes(ItemStack stack) {
        boolean listed = false;
        for (int i = 0; i < FILTERS && !listed; i++) {
            listed = matches(stack, filters.getItem(i));
        }
        return listed == whitelist;
    }

    private boolean matches(ItemStack stack, ItemStack filter) {
        if (filter.isEmpty()) {
            return false;
        }
        if (components && !ItemStack.isSameItemSameComponents(stack, filter)) {
            return false;
        }
        return stack.is(filter.getItem()) || tags && sharesCommonTag(stack, filter);
    }

    /* Not c:ingots, nor c:ores_in_ground/stone, which would make iron and gold the same */
    private static boolean sharesCommonTag(ItemStack a, ItemStack b) {
        Holder<Item> other = b.typeHolder();
        return a.typeHolder().tags().anyMatch(t -> MATERIAL_FORMS.contains(materialForm(t)) && other.is(t));
    }

    private static String materialForm(TagKey<Item> t) {
        String path = t.location().getPath();
        int slash = path.indexOf('/');
        return t.location().getNamespace().equals("c") && slash > 0 ? path.substring(0, slash) : "";
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction out = facing();
        Drive[] sides = new Drive[4];
        int n = 0;
        for (Direction d : Direction.values()) {
            if (d.getAxis() != out.getAxis()) {
                sides[n++] = DriveSource.read(level, worldPosition, d);
            }
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        if (in.power() < MIN_POWER || in.omega() < MIN_SPEED) {
            return;
        }
        ResourceHandler<ItemResource> from = level.getCapability(Capabilities.Item.BLOCK,
                worldPosition.relative(out.getOpposite()), out);
        if (from == null) {
            return;
        }
        Outlet to = outlet(level);
        if (to != null) {
            blow(level, from, to, perTick(in.power()));
        }
    }

    /* Where the stream ends: the block past the last pump in line, and the way the stream enters it */
    private record Outlet(BlockPos pos, Direction dir) {
    }

    private @Nullable Outlet outlet(ServerLevel level) {
        Set<BlockPos> seen = new HashSet<>();
        BlockPos p = worldPosition;
        Direction d = facing();
        while (seen.add(p)) {
            BlockPos next = p.relative(d);
            if (!(level.getBlockEntity(next) instanceof ItemPumpBlockEntity relay)) {
                /* Blowing back into its own source would only stir the inventory round */
                return next.equals(worldPosition.relative(facing().getOpposite())) ? null : new Outlet(next, d);
            }
            p = next;
            d = relay.facing();
        }
        return null;
    }

    private void blow(ServerLevel level, ResourceHandler<ItemResource> from, Outlet out, int max) {
        ResourceHandler<ItemResource> to = level.getCapability(Capabilities.Item.BLOCK, out.pos(),
                out.dir().getOpposite());
        if (to == null && !level.getBlockState(out.pos()).isAir()) {
            return;
        }
        for (int slot = 0; slot < from.size() && max > 0; slot++) {
            ItemResource r = from.getResource(slot);
            if (r.isEmpty() || !passes(r.toStack())) {
                continue;
            }
            max -= to != null ? move(from, slot, r, to, max) : spill(level, from, slot, r, out, max);
        }
    }

    /* As many as both sides allow, tried first and then done */
    private static int move(ResourceHandler<ItemResource> from, int slot, ItemResource r,
            ResourceHandler<ItemResource> to, int max) {
        int n;
        try (Transaction tx = Transaction.openRoot()) {
            n = to.insert(r, from.extract(slot, r, max, tx), tx);
        }
        if (n == 0) {
            return 0;
        }
        try (Transaction tx = Transaction.openRoot()) {
            if (from.extract(slot, r, n, tx) == n && to.insert(r, n, tx) == n) {
                tx.commit();
                return n;
            }
        }
        return 0;
    }

    /* With nothing in front the stream sprays out loose */
    private static int spill(ServerLevel level, ResourceHandler<ItemResource> from, int slot, ItemResource r,
            Outlet out, int max) {
        int n;
        try (Transaction tx = Transaction.openRoot()) {
            n = from.extract(slot, r, max, tx);
            tx.commit();
        }
        RandomSource rand = level.getRandom();
        Vec3 at = Vec3.atCenterOf(out.pos());
        Direction d = out.dir();
        for (int i = 0; i < n; i++) {
            double v = 0.2 + rand.nextDouble() * 0.4;
            ItemEntity e = new ItemEntity(level, at.x, at.y, at.z, r.toStack());
            e.setDeltaMovement(d.getStepX() * v + rand.nextGaussian() * 0.05,
                    d.getStepY() * v + rand.nextGaussian() * 0.05, d.getStepZ() * v + rand.nextGaussian() * 0.05);
            level.addFreshEntity(e);
        }
        return n;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face.getAxis() != facing().getAxis() ? 1 : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ItemPumpMenu(id, inv, filters, data, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, filters.getItems());
        out.putBoolean("whitelist", whitelist);
        out.putBoolean("tags", tags);
        out.putBoolean("match_components", components);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        filters.clearContent();
        ContainerHelper.loadAllItems(in, filters.getItems());
        whitelist = in.getBooleanOr("whitelist", false);
        tags = in.getBooleanOr("tags", true);
        components = in.getBooleanOr("match_components", false);
    }
}
