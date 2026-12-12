/*
 * Scalable chest: a store whose room grows with the power turning it,
 * and which shakes itself apart when that power keeps cutting in and out
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.logistics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.ContainerUser;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ScalableChestBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider {
    static final long MIN_POWER = 4096;
    /* One slot past the first nine for each FALLOFF watts past the least, up to SIZE */
    static final long FALLOFF = 128;
    public static final int BASE = 9;
    public static final int SIZE = 972;
    public static final int PAGE = 54;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();
    /* Power cutting in or out counts against it for this many ticks */
    static final int SURGE_AGE = 20;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final Deque<Long> surges = new ArrayDeque<>();
    private boolean powered;
    private int users;

    public ScalableChestBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SCALABLE_CHEST.get(), pos, state);
    }

    static int slots(long power) {
        return power < MIN_POWER ? BASE : (int) Math.min(BASE + (power - MIN_POWER) / FALLOFF, SIZE);
    }

    /** Slots in use at the power turning it now. */
    public int slots() {
        return slots(input().power());
    }

    /** Whether it can be opened: turning, and steadily for the last second. */
    public boolean canOpen() {
        return powered && surges.isEmpty();
    }

    private Direction shaft() {
        return getBlockState().getValue(ScalableChestBlock.FACING);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, shaft());
        setInput(in);
        long now = level.getGameTime();
        while (!surges.isEmpty() && now - surges.peekFirst() > SURGE_AGE) {
            surges.removeFirst();
        }
        boolean on = in.power() >= MIN_POWER;
        if (on != powered) {
            surges.addLast(now);
            powered = on;
        }
        shake(level, surges.size());
    }

    /* Smoke past three surges a second, bangs past eight, and past ten it bursts and throws itself out */
    private void shake(ServerLevel level, int n) {
        if (n > 10) {
            BlockPos p = worldPosition;
            Block.dropResources(getBlockState(), level, p, this);
            level.removeBlock(p, false);
            level.explode(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 4, Level.ExplosionInteraction.BLOCK);
            return;
        }
        if (n <= 3) {
            return;
        }
        level.sendParticles(ParticleTypes.SMOKE, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, n / 3, 0.3, 0.3, 0.3, 0);
        if (n > 8 && level.getRandom().nextInt(19 - n) == 0) {
            level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                    0, Level.ExplosionInteraction.NONE);
        } else if (n <= 8 && level.getRandom().nextInt(11 - n) == 0) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 1, 1);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == shaft() ? 1 : 0;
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
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < slots();
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return canOpen() && MachineContainer.super.stillValid(player);
    }

    @Override
    public void startOpen(ContainerUser user) {
        if (users++ == 0 && level != null) {
            level.playSound(null, worldPosition, SoundEvents.CHEST_OPEN, SoundSource.BLOCKS, 0.5F,
                    level.getRandom().nextFloat() * 0.1F + 0.9F);
        }
    }

    @Override
    public void stopOpen(ContainerUser user) {
        if (--users == 0 && level != null) {
            level.playSound(null, worldPosition, SoundEvents.CHEST_CLOSE, SoundSource.BLOCKS, 0.5F,
                    level.getRandom().nextFloat() * 0.1F + 0.9F);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ScalableChestMenu(id, inv, this);
    }

    private List<StoredStack> held() {
        List<StoredStack> held = new ArrayList<>();
        for (int i = 0; i < SIZE; i++) {
            if (!items.get(i).isEmpty()) {
                held.add(new StoredStack(i, ItemStackTemplate.fromNonEmptyStack(items.get(i))));
            }
        }
        return held;
    }

    private void hold(List<StoredStack> held) {
        for (StoredStack s : held) {
            if (s.slot() < SIZE) {
                items.set(s.slot(), s.stack().create());
            }
        }
    }

    /* Kept whole in the item when broken, as a shulker box keeps its contents */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        List<StoredStack> held = held();
        if (!held.isEmpty()) {
            components.set(TorsionComponents.STORED_ITEMS, held);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        hold(components.getOrDefault(TorsionComponents.STORED_ITEMS.get(), List.of()));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("Items");
    }

    /* Not ContainerHelper's list: it keeps the slot in a byte, and the chest has 972 */
    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.store("Items", StoredStack.LIST_CODEC, held());
        out.putBoolean("powered", powered);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        hold(in.read("Items", StoredStack.LIST_CODEC).orElse(List.of()));
        powered = in.getBooleanOr("powered", false);
    }
}
