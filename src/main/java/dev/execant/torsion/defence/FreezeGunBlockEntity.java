/*
 * Freeze gun: a turret needing 256 kW with 256 N·m or more, out to 64
 * blocks, marking only what is not frozen already. While it has its
 * mark in its sights, within 5 degrees, snow blocks in its store break
 * down into 4 snowballs and ice into 16, and once a second it fires a
 * snowball straight at the mark. With neither snowballs nor ice it
 * gives a comparator 15.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class FreezeGunBlockEntity extends TurretBlockEntity implements Cycled, MachineContainer, MenuProvider {
    public static final int SIZE = 27;
    static final long MIN_POWER = 262144;
    static final int MIN_TORQUE = 256;
    static final int RANGE = 64;
    static final int PERIOD = 20;
    static final int SNOW_BLOCK_BALLS = 4;
    static final int ICE_BALLS = 16;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int count;

    public FreezeGunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FREEZE_GUN.get(), pos, state);
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.is(Items.SNOWBALL) || stack.is(Items.SNOW_BLOCK) || stack.is(Items.ICE);
    }

    @Override
    long minPower() {
        return MIN_POWER;
    }

    @Override
    int minTorque() {
        return MIN_TORQUE;
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    public boolean targets(LivingEntity e) {
        return super.targets(e) && !e.hasEffect(TorsionEffects.FROZEN);
    }

    @Override
    void act(ServerLevel level, Drive in, @Nullable Vec3 target) {
        count++;
        if (target == null || !onTarget(target)) {
            return;
        }
        breakDown(Items.SNOW_BLOCK, SNOW_BLOCK_BALLS);
        breakDown(Items.ICE, ICE_BALLS);
        int ball = slotOf(Items.SNOWBALL);
        if (ball < 0 || count < PERIOD) {
            return;
        }
        count = 0;
        removeItem(ball, 1);
        Vec3 v = target.subtract(Vec3.atCenterOf(worldPosition)).normalize();
        level.addFreshEntity(new FreezeShot(level, worldPosition, muzzle().add(v), v.scale(FreezeShot.SPEED),
                placer(level)));
        level.playSound(null, worldPosition, SoundEvents.SNOWBALL_THROW, SoundSource.BLOCKS, 0.75F, 0.6F);
    }

    /* One block of it into snowballs, if they all fit */
    private void breakDown(Item block, int balls) {
        int slot = slotOf(block);
        if (slot < 0 || room(Items.SNOWBALL) < balls) {
            return;
        }
        removeItem(slot, 1);
        ItemStack left = new ItemStack(Items.SNOWBALL, balls);
        for (int i = 0; i < SIZE && !left.isEmpty(); i++) {
            ItemStack s = items.get(i);
            if (s.isEmpty()) {
                items.set(i, left);
                left = ItemStack.EMPTY;
            } else if (ItemStack.isSameItemSameComponents(s, left)) {
                int n = Math.min(left.getCount(), s.getMaxStackSize() - s.getCount());
                s.grow(n);
                left.shrink(n);
            }
        }
        setChanged();
    }

    private int room(Item item) {
        int room = 0;
        for (ItemStack s : items) {
            if (s.isEmpty()) {
                room += item.getDefaultMaxStackSize();
            } else if (s.is(item)) {
                room += s.getMaxStackSize() - s.getCount();
            }
        }
        return room;
    }

    private int slotOf(Item item) {
        for (int i = 0; i < SIZE; i++) {
            if (items.get(i).is(item)) {
                return i;
            }
        }
        return -1;
    }

    public int signal() {
        return slotOf(Items.SNOWBALL) < 0 && slotOf(Items.ICE) < 0 ? 15 : 0;
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return isAmmo(stack);
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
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
        return new FreezeGunMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("count", count);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        count = in.getIntOr("count", 0);
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return PERIOD;
    }
}
