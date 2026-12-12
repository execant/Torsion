/*
 * Arrow gun: driven from behind with 1 kW, it shoots an arrow from its
 * store whenever something lives in the lane in front of it, on the
 * air gun's timing and down a lane as long, cut short by the first
 * block in the way. Arrows fly at a block a tick for each doubling of
 * torque, half a block more for each level of Power on it, and cannot
 * be picked up again; with Infinity on it, it keeps its arrows.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import java.util.Set;
import java.util.stream.IntStream;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class ArrowGunBlockEntity extends DriveBlockEntity
        implements Ranged, Cycled, MachineContainer, MenuProvider {
    public static final int SIZE = 27;
    static final long MIN_POWER = 1024;
    /* Where the arrow leaves the muzzle, up from the block's floor */
    static final double MUZZLE = 0.8;
    static final double INSET = 0.1;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private final MachineEnchantments enchantments =
            new MachineEnchantments(Set.of(Enchantments.INFINITY, Enchantments.POWER));
    private int count;

    public ArrowGunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ARROW_GUN.get(), pos, state);
    }

    private Direction facing() {
        return getBlockState().getValue(ArrowGunBlock.FACING);
    }

    /* Open blocks in front, up to the range */
    private int free(ServerLevel level, int range) {
        Direction f = facing();
        for (int i = 1; i <= range; i++) {
            BlockPos p = worldPosition.relative(f, i);
            if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) {
                return i - 1;
            }
        }
        return range;
    }

    public AABB lane(ServerLevel level, Drive in) {
        Direction f = facing();
        int n = free(level, AirGunBlockEntity.range(in));
        AABB box = new AABB(worldPosition.relative(f)).deflate(INSET);
        return box.expandTowards(f.getStepX() * n, 0, f.getStepZ() * n);
    }

    private int arrow() {
        for (int i = 0; i < SIZE; i++) {
            if (items.get(i).is(Items.ARROW)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (in.power() < MIN_POWER) {
            return;
        }
        if (++count < AirGunBlockEntity.period(in) || arrow() < 0) {
            return;
        }
        count = 0;
        if (!level.getEntitiesOfClass(LivingEntity.class, lane(level, in), LivingEntity::isAlive).isEmpty()) {
            fire(level, in);
        }
    }

    private void fire(ServerLevel level, Drive in) {
        Direction f = facing();
        BlockPos muzzle = worldPosition.relative(f);
        double v = Mth.log2(in.torque() + 1) + 0.5 * enchantments.level(Enchantments.POWER);
        Arrow arrow = new Arrow(EntityTypes.ARROW, level);
        arrow.snapTo(muzzle.getX() + 0.5, muzzle.getY() + MUZZLE, muzzle.getZ() + 0.5, 0, 0);
        arrow.setDeltaMovement(f.getStepX() * v, 0, f.getStepZ() * v);
        level.addFreshEntity(arrow);
        if (enchantments.level(Enchantments.INFINITY) == 0) {
            removeItem(arrow(), 1);
        }
        level.playSound(null, muzzle, SoundEvents.ARROW_SHOOT, SoundSource.BLOCKS, 1, 1);
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.is(Items.ARROW);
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
        return new ArrowGunMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return AirGunBlockEntity.period(input());
    }

    @Override
    public int range() {
        return AirGunBlockEntity.range(input());
    }

    @Override
    public int maxRange() {
        return AirGunBlockEntity.range(input());
    }
}
