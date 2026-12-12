/*
 * Anti-aircraft gun: a turret needing 64 kW with 1024 N·m or more, out
 * to 128 blocks, that swings twice as fast as the others and marks only
 * flying monsters in the air: ghasts, phantoms, vexes, blazes, withers
 * and the ender dragon, more than 2 blocks off. With its mark in its
 * sights, within 5 degrees, it fires flak at it every 6 ticks, using a
 * piece of scrap half the time.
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
import dev.execant.torsion.registry.TorsionItems;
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
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class AntiAircraftGunBlockEntity extends TurretBlockEntity
        implements Cycled, MachineContainer, MenuProvider {
    public static final int SIZE = 27;
    static final long MIN_POWER = 65536;
    static final int MIN_TORQUE = 1024;
    static final int RANGE = 128;
    static final int PERIOD = 6;
    static final float SPENT = 0.5F;
    /* Marks this close to the gun are let be */
    private static final double CLEAR = 2;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int count;

    public AntiAircraftGunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ANTI_AIRCRAFT_GUN.get(), pos, state);
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.is(TorsionItems.SCRAP);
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
    float swing() {
        return 2;
    }

    @Override
    public boolean targets(LivingEntity e) {
        if (!e.isAlive() || e.getHealth() <= 0 || e.onGround() || e.isInWater() || e.isInLava()) {
            return false;
        }
        boolean flier = e instanceof Ghast || e instanceof Phantom || e instanceof Vex || e instanceof Blaze
                || e instanceof WitherBoss || e instanceof EnderDragon;
        return flier && e.position().distanceTo(Vec3.atCenterOf(worldPosition)) > CLEAR;
    }

    @Override
    void act(ServerLevel level, Drive in, @Nullable Vec3 target) {
        count++;
        int ammo = ammo();
        if (target == null || ammo < 0 || count < PERIOD || !onTarget(target)) {
            return;
        }
        count = 0;
        if (level.getRandom().nextFloat() < SPENT) {
            removeItem(ammo, 1);
        }
        Vec3 v = target.subtract(Vec3.atCenterOf(worldPosition)).normalize();
        level.addFreshEntity(new FlakShot(level, worldPosition, muzzle().add(v), v.scale(FlakShot.SPEED),
                placer(level)));
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 1.3F);
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1, 0.5F);
    }

    private int ammo() {
        for (int i = 0; i < SIZE; i++) {
            if (isAmmo(items.get(i))) {
                return i;
            }
        }
        return -1;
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
        return new AntiAircraftGunMenu(id, inv, this);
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
