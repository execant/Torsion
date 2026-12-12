/*
 * Item cannon: fires what it holds into another item cannon anywhere,
 * a shot every eight ticks, on power from below
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class ItemCannonBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider {
    static final int MIN_TORQUE = 128;
    static final long MIN_POWER = 32768;
    /** At this power a shot carries a whole stack, not one item. */
    static final long STACK_POWER = 524288;
    static final int RELOAD = 8;
    public static final int SIZE = 9;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    /* Menu data: the target split into halves, since menus send shorts, its world, and whether a cannon is there */
    public static final int X = 0;
    public static final int Y = 2;
    public static final int Z = 4;
    public static final int WORLD = 6;
    public static final int LINKED = 7;
    static final int DATA = 8;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private @Nullable BlockPos target;
    private ResourceKey<Level> world = Level.OVERWORLD;
    private int ticks;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i == WORLD) {
                return worlds().indexOf(world);
            }
            if (i == LINKED) {
                return targetCannon() != null ? 1 : 0;
            }
            BlockPos p = target != null ? target : BlockPos.ZERO;
            int v = i < Y ? p.getX() : i < Z ? p.getY() : p.getZ();
            return i % 2 == 0 ? v & 0xFFFF : v >>> 16;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public ItemCannonBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ITEM_CANNON.get(), pos, state);
    }

    /** The worlds a cannon can aim into, in the order its screen steps through them. */
    public static List<ResourceKey<Level>> sorted(Iterable<ResourceKey<Level>> keys) {
        List<ResourceKey<Level>> out = new ArrayList<>();
        keys.forEach(out::add);
        out.sort(Comparator.comparing(ResourceKey::identifier));
        return out;
    }

    private List<ResourceKey<Level>> worlds() {
        return level instanceof ServerLevel s ? sorted(s.getServer().levelKeys()) : List.of(world);
    }

    public @Nullable BlockPos target() {
        return target;
    }

    /** Aims at {@code pos} in {@code key}. */
    public void aim(ResourceKey<Level> key, BlockPos pos) {
        world = key;
        target = pos.immutable();
        setChanged();
    }

    /** Moves one coordinate of the aim, 0 to 2 for x to z, or picks world {@code value} when {@code axis} is 3. */
    void setAim(int axis, int value) {
        BlockPos p = target != null ? target : worldPosition;
        switch (axis) {
            case 0 -> aim(world, new BlockPos(value, p.getY(), p.getZ()));
            case 1 -> aim(world, new BlockPos(p.getX(), value, p.getZ()));
            case 2 -> aim(world, new BlockPos(p.getX(), p.getY(), value));
            default -> {
                List<ResourceKey<Level>> w = worlds();
                if (value >= 0 && value < w.size()) {
                    aim(w.get(value), p);
                }
            }
        }
    }

    private @Nullable ItemCannonBlockEntity targetCannon() {
        if (target == null || !(level instanceof ServerLevel s)) {
            return null;
        }
        ServerLevel there = s.getServer().getLevel(world);
        if (there == null || !there.isLoaded(target) || target.equals(worldPosition) && there == level) {
            return null;
        }
        return there.getBlockEntity(target) instanceof ItemCannonBlockEntity c ? c : null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (in.torque() < MIN_TORQUE || in.power() < MIN_POWER || ++ticks < RELOAD) {
            return;
        }
        int slot = first();
        ItemCannonBlockEntity to = targetCannon();
        if (slot < 0 || to == null) {
            return;
        }
        ItemStack s = items.get(slot);
        int n = in.power() >= STACK_POWER ? s.getCount() : 1;
        int put;
        try (Transaction tx = Transaction.openRoot()) {
            put = VanillaContainerWrapper.of(to).insert(ItemResource.of(s), n, tx);
            tx.commit();
        }
        if (put == 0) {
            return;
        }
        ticks = 0;
        show(level, s);
        s.shrink(put);
        setChanged();
    }

    private int first() {
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty()) {
                return i;
            }
        }
        return -1;
    }

    /* A glimpse of the shot leaving toward the target, gone before anyone could catch it */
    private void show(ServerLevel level, ItemStack s) {
        Vec3 from = Vec3.atBottomCenterOf(worldPosition).add(0, 1.125, 0);
        Vec3 d = Vec3.atLowerCornerOf(target.subtract(worldPosition)).normalize().scale(4);
        ItemEntity e = new ItemEntity(level, from.x, from.y, from.z, s.copyWithCount(1), d.x, d.y, d.z);
        e.setPickUpDelay(10);
        e.lifespan = 5;
        level.addFreshEntity(e);
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == Direction.DOWN ? MIN_TORQUE : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return RELOAD;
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
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return true;
    }

    /* Only from underneath, where its shaft is */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN;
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
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ItemCannonMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
        if (target != null) {
            out.store("target", BlockPos.CODEC, target);
            out.store("world", ResourceKey.codec(Registries.DIMENSION), world);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        target = in.read("target", BlockPos.CODEC).orElse(null);
        world = in.read("world", ResourceKey.codec(Registries.DIMENSION)).orElse(Level.OVERWORLD);
    }
}
