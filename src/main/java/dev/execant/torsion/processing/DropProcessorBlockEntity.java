/*
 * Drop processor: breaks block items as if mined by hand and keeps what
 * they drop. Fortune on it works as on a tool, and each level of
 * Efficiency makes it 1.3 times as fast.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.MachineEnchantments;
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
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class DropProcessorBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider {
    static final int MIN_TORQUE = 32;
    static final long MIN_POWER = 1024;
    static final Duration DURATION = new Duration(300, 20);

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    private static final int[] SLOTS = {INPUT, OUTPUT};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int WAITING = 2;
    static final int DATA = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private final MachineEnchantments enchantments =
            new MachineEnchantments(Set.of(Enchantments.FORTUNE, Enchantments.EFFICIENCY));
    /* Drops that did not fit, fed to the output as it empties */
    private final List<ItemStack> overflow = new ArrayList<>();
    private int ticks;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
                case WAITING -> overflow.size();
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

    public DropProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.DROP_PROCESSOR.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(DropProcessorBlock.FACING);
    }

    /** Whether {@code stack} is a block it can break. */
    public static boolean breaks(ItemStack stack) {
        return stack.getItem() instanceof BlockItem b && b.getBlock().getLootTable().isPresent();
    }

    /* Nothing waiting, and room for more of what is in the output */
    private boolean canBreak() {
        return breaks(items.get(INPUT)) && overflow.isEmpty()
                && items.get(OUTPUT).getCount() < items.get(OUTPUT).getMaxStackSize();
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        feed();
        if (in.torque() < MIN_TORQUE || in.power() < MIN_POWER) {
            ticks = 0;
            return;
        }
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            if (!canBreak()) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < (int) (DURATION.ticks(in.omega()) / enchantments.efficiency())) {
                return;
            }
            ticks = 0;
            breakOne(level);
        }
    }

    private void breakOne(ServerLevel level) {
        Block block = ((BlockItem) items.get(INPUT).getItem()).getBlock();
        items.get(INPUT).shrink(1);
        ItemStack tool = enchantments.onto(new ItemStack(getBlockState().getBlock()));
        for (ItemStack drop : Block.getDrops(block.defaultBlockState(), level, worldPosition, null, null, tool)) {
            ItemStack held = items.get(OUTPUT);
            if (held.isEmpty()) {
                items.set(OUTPUT, drop);
                continue;
            }
            if (ItemStack.isSameItemSameComponents(held, drop)) {
                int moved = Math.min(drop.getCount(), held.getMaxStackSize() - held.getCount());
                held.grow(moved);
                drop.shrink(moved);
            }
            if (!drop.isEmpty()) {
                overflow.add(drop);
            }
        }
        setChanged();
    }

    private void feed() {
        if (!overflow.isEmpty() && items.get(OUTPUT).isEmpty()) {
            items.set(OUTPUT, overflow.removeFirst());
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
        return (int) (DURATION.ticks(input().omega()) / enchantments.efficiency());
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
        return slot == INPUT && breaks(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
        for (ItemStack s : overflow) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), s);
        }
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
        return new DropProcessorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
        out.store("overflow", ItemStack.CODEC.listOf(), overflow);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        overflow.clear();
        in.read("overflow", ItemStack.CODEC.listOf()).ifPresent(overflow::addAll);
    }
}
