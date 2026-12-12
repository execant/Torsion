/*
 * Woodcutter: fells the tree standing in front of its saw, leaves first,
 * and plants one of the tree's saplings back in its place. Fortune on it
 * works as on a tool, each level of Efficiency makes it 1.3 times as
 * fast, and with Infinity it plants saplings it does not have and keeps
 * none.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class WoodcutterBlockEntity extends DriveBlockEntity implements Cycled {
    static final double MIN_TORQUE = 64;
    static final long MIN_POWER = 16384;
    static final Duration DURATION = new Duration(40, 4);
    public static final float CONTACT_DAMAGE = 4;
    /* Past this many blocks it is no tree but a building */
    static final int MAX_TREE = 2048;
    /* One log in this many leaves sawdust */
    static final int SAWDUST_CHANCE = 3;

    private final NonNullList<ItemStack> saplings = NonNullList.withSize(1, ItemStack.EMPTY);
    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.INFINITY,
            Enchantments.FORTUNE, Enchantments.EFFICIENCY));
    private final Deque<BlockPos> tree = new ArrayDeque<>();
    private @Nullable Block log;
    private int ticks;
    private boolean running;

    public WoodcutterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.WOODCUTTER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(WoodcutterBlock.FACING);
    }

    private Direction blade() {
        return facing().getOpposite();
    }

    public boolean running() {
        return running;
    }

    public ItemStack saplings() {
        return saplings.getFirst();
    }

    /** Hands it saplings to plant, as if kept from a tree it cut. */
    public void setSaplings(ItemStack stack) {
        saplings.set(0, stack);
        setChanged();
    }

    public int signal() {
        return level != null && wood(front(0)) ? 0 : 15;
    }

    private BlockPos front(int far) {
        return worldPosition.relative(blade(), 1 + far);
    }

    static boolean trunk(BlockState s) {
        return s.is(BlockTags.LOGS) && !BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().startsWith("stripped_");
    }

    private static boolean leaf(BlockState s) {
        return s.getBlock() instanceof LeavesBlock && !s.getValue(LeavesBlock.PERSISTENT);
    }

    /* Any trunk in the three by three on its own level just in front of the saw */
    private boolean wood(BlockPos middle) {
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            if (trunk(level.getBlockState(p))) {
                return true;
            }
        }
        return false;
    }

    static @Nullable Item sapling(Block log) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(log);
        if (log == Blocks.MANGROVE_LOG) {
            return Items.MANGROVE_PROPAGULE;
        }
        String path = id.getPath();
        if (!path.endsWith("_log")) {
            return null;
        }
        return BuiltInRegistries.ITEM.getOptional(id.withPath(path.replace("_log", "_sapling"))).orElse(null);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        running = in.power() >= MIN_POWER && in.torque() >= MIN_TORQUE;
        if (!running) {
            return;
        }
        clearTop(level);
        if (tree.isEmpty()) {
            survey(level);
            if (tree.isEmpty()) {
                return;
            }
        }
        if (++ticks < (int) (DURATION.ticks(in.omega()) / enchantments.efficiency())) {
            return;
        }
        ticks = 0;
        boolean sounded = false;
        for (int i = DURATION.operations(in.omega()); i > 0 && !tree.isEmpty(); i--) {
            sounded |= cut(level, tree.poll(), sounded);
        }
    }

    /* Leaves and logs grown over its top would jam the saw */
    private void clearTop(ServerLevel level) {
        BlockPos above = worldPosition.above();
        BlockState s = level.getBlockState(above);
        if (s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES)) {
            level.destroyBlock(above, true);
        }
    }

    /*
     * The tree whose trunk stands in front of the saw, or one block further: its logs, joined on edges and
     * corners, and the leaves grown from them. A leaf belongs to it when the way to it from the trunk through
     * other leaves is as long as the leaf's own distance to a log, so that a neighbour's crown is left alone.
     * Leaves go first, then logs, the nearest first.
     */
    private void survey(ServerLevel level) {
        BlockPos middle = front(0);
        BlockState at = level.getBlockState(middle);
        if (!trunk(at)) {
            at = level.getBlockState(front(1));
            if (!trunk(at)) {
                if (!wood(middle)) {
                    return;
                }
                for (BlockPos p : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
                    if (trunk(level.getBlockState(p))) {
                        at = level.getBlockState(p);
                        break;
                    }
                }
            }
        }
        Block type = at.getBlock();
        if (type != log) {
            log = type;
            shed(level, sapling(type));
        }
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> logs = new ArrayDeque<>();
        Deque<BlockPos> leaves = new ArrayDeque<>();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            if (level.getBlockState(p).is(type) && seen.add(p.immutable())) {
                logs.add(p.immutable());
            }
        }
        while (!logs.isEmpty() && found.size() < MAX_TREE) {
            BlockPos p = logs.poll();
            found.add(p);
            for (BlockPos q : BlockPos.betweenClosed(p.offset(-1, -1, -1), p.offset(1, 1, 1))) {
                if (q.getY() >= worldPosition.getY() && level.getBlockState(q).is(type) && seen.add(q.immutable())) {
                    logs.add(q.immutable());
                }
            }
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                if (leaf(level.getBlockState(q)) && seen.add(q)) {
                    leaves.add(q);
                }
            }
        }
        while (!leaves.isEmpty() && found.size() < MAX_TREE) {
            BlockPos p = leaves.poll();
            found.add(p);
            int depth = level.getBlockState(p).getValue(LeavesBlock.DISTANCE);
            for (Direction d : Direction.values()) {
                BlockPos q = p.relative(d);
                BlockState s = level.getBlockState(q);
                if (leaf(s) && s.getValue(LeavesBlock.DISTANCE) == depth + 1 && seen.add(q)) {
                    leaves.add(q);
                }
            }
        }
        found.sort(Comparator.comparing((BlockPos p) -> !leaf(level.getBlockState(p)))
                .thenComparingDouble(p -> p.distSqr(worldPosition)));
        tree.addAll(found);
    }

    /* Saplings of a tree it no longer cuts go to the inventory below, or out on the ground */
    private void shed(ServerLevel level, @Nullable Item keep) {
        ItemStack held = saplings();
        if (!held.isEmpty() && !held.is(keep)) {
            saplings.set(0, ItemStack.EMPTY);
            put(level, held, worldPosition);
            setChanged();
        }
    }

    /* Returns whether it made a sound */
    private boolean cut(ServerLevel level, BlockPos p, boolean sounded) {
        BlockState s = level.getBlockState(p);
        boolean wood = s.is(log);
        if (!wood && !leaf(s)) {
            return false;
        }
        ItemStack tool = enchantments.onto(new ItemStack(getBlockState().getBlock()));
        List<ItemStack> drops = Block.getDrops(s, level, p, level.getBlockEntity(p), null, tool);
        if (wood && level.getRandom().nextInt(SAWDUST_CHANCE) == 0) {
            drops = new ArrayList<>(drops);
            drops.add(new ItemStack(TorsionItems.SAWDUST.get(), 1 + level.getRandom().nextInt(4)));
        }
        level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        Item seed = sapling(log);
        for (ItemStack drop : drops) {
            if (!infinite() && drop.is(seed) && saplings().getCount() < drop.getMaxStackSize()) {
                keep(drop);
            }
            if (!drop.isEmpty()) {
                put(level, drop, p);
            }
        }
        if (wood && p.getY() == worldPosition.getY() && seed != null) {
            replant(level, p, seed);
        }
        if (!sounded) {
            level.playSound(null, worldPosition, wood ? SoundEvents.WOOD_BREAK : SoundEvents.GRASS_BREAK,
                    SoundSource.BLOCKS, 0.5F + 0.5F * level.getRandom().nextFloat(), 1);
        }
        return true;
    }

    private boolean infinite() {
        return enchantments.level(Enchantments.INFINITY) > 0;
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    private void keep(ItemStack drop) {
        ItemStack held = saplings();
        if (held.isEmpty()) {
            saplings.set(0, drop.split(drop.getMaxStackSize()));
        } else {
            int n = Math.min(drop.getCount(), held.getMaxStackSize() - held.getCount());
            held.grow(n);
            drop.shrink(n);
        }
        setChanged();
    }

    private void replant(ServerLevel level, BlockPos p, Item seed) {
        BlockState plant = Block.byItem(seed).defaultBlockState();
        if ((infinite() || saplings().is(seed)) && plant.canSurvive(level, p)) {
            level.setBlockAndUpdate(p, plant);
            if (!infinite()) {
                saplings().shrink(1);
                setChanged();
            }
        }
    }

    /* Into the inventory under the woodcutter, else dropped at the foot of the column it came from */
    private void put(ServerLevel level, ItemStack stack, BlockPos from) {
        ResourceHandler<ItemResource> below = level.getCapability(Capabilities.Item.BLOCK, worldPosition.below(),
                Direction.UP);
        if (below != null) {
            try (Transaction tx = Transaction.openRoot()) {
                stack.shrink(below.insert(ItemResource.of(stack), stack.getCount(), tx));
                tx.commit();
            }
        }
        if (!stack.isEmpty()) {
            ItemEntity e = new ItemEntity(level, from.getX() + 0.5, worldPosition.getY() + 0.25, from.getZ() + 0.5,
                    stack);
            e.setDefaultPickUpDelay();
            level.addFreshEntity(e);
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
        return new Floor((int) MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return (int) (DURATION.ticks(input().omega()) / enchantments.efficiency());
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, saplings);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, saplings);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        saplings.clear();
        ContainerHelper.loadAllItems(in, saplings);
    }
}
