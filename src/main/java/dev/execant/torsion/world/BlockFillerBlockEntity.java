/*
 * Block filler: lays its blocks into the space below it one at a time,
 * lowest and nearest first, over any liquid in the way
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class BlockFillerBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider {
    static final int SIZE = 1;
    static final long MIN_POWER = 1024;
    static final long STONE_POWER = 2048;
    static final long METAL_POWER = 4096;
    static final Duration DURATION = new Duration(22, 2);
    static final int RANGE = 16;
    /* Most spaces gathered by one survey; the next survey reaches on from where it filled */
    static final int SURVEY = 4096;
    private static final int[] SLOTS = {0};

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final List<BlockPos> queue = new ArrayList<>();
    private int ticks;

    public BlockFillerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BLOCK_FILLER.get(), pos, state);
    }

    /* Blocks that hold a block entity are left out: their contents would come from nowhere */
    static boolean placeable(ItemStack stack) {
        return stack.getItem() instanceof BlockItem b && !(b.getBlock() instanceof EntityBlock);
    }

    /* Heavier blocks take more power to lay: stone twice, metal four times */
    static long required(BlockState s, SoundType sound) {
        if (sound == SoundType.METAL || sound == SoundType.ANVIL) {
            return METAL_POWER;
        }
        return s.is(BlockTags.MINEABLE_WITH_PICKAXE) ? STONE_POWER : MIN_POWER;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        ItemStack stack = items.getFirst();
        if (!placeable(stack)) {
            return;
        }
        BlockState block = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        SoundType sound = block.getSoundType(level, worldPosition, null);
        if (in.power() < MIN_POWER || in.power() < required(block, sound)) {
            return;
        }
        if (queue.isEmpty()) {
            survey(level);
        }
        if (++ticks < DURATION.ticks(in.omega()) || queue.isEmpty()) {
            return;
        }
        ticks = 0;
        BlockPos p = queue.removeFirst();
        if (open(level, p) && block.canSurvive(level, p)) {
            level.setBlockAndUpdate(p, block);
            level.playSound(null, p, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2,
                    sound.getPitch() * 0.8F);
            stack.shrink(1);
            setChanged();
        }
    }

    /* Air, or a liquid it lays over */
    private static boolean open(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.getBlock() instanceof LiquidBlock;
    }

    /* The open spaces joined to the one below it, within RANGE across and above the floor of the world */
    private void survey(ServerLevel level) {
        BlockPos start = worldPosition.below();
        if (!open(level, start)) {
            return;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        seen.add(start);
        next.add(start);
        while (!next.isEmpty() && queue.size() < SURVEY) {
            BlockPos p = next.removeFirst();
            queue.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (Math.abs(n.getX() - worldPosition.getX()) <= RANGE && Math.abs(n.getZ() - worldPosition.getZ())
                        <= RANGE && n.getY() < worldPosition.getY() && n.getY() > level.getMinY()
                        && seen.add(n) && open(level, n)) {
                    next.add(n);
                }
            }
        }
        queue.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY)
                .thenComparingDouble(p -> p.distSqr(worldPosition)));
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
        return placeable(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return placeable(stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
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
        return new BlockFillerMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }
}
