/*
 * Railgun: a turret needing 4 MW, out to 164 blocks. Of the rounds in
 * its store it fires the heaviest class its torque allows, or else an
 * explosive shell, once a second while its mark is within 5 degrees of its aim, at 4 blocks a
 * tick straight at the mark.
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
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class RailgunBlockEntity extends TurretBlockEntity implements Cycled, MachineContainer, MenuProvider {
    public static final int SIZE = 54;
    static final long MIN_POWER = 4194304;
    static final int RANGE = 164;
    static final int PERIOD = 20;
    private static final int[] SLOTS = IntStream.range(0, SIZE).toArray();

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private int count;

    public RailgunBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.RAILGUN.get(), pos, state);
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.getItem() instanceof RailgunRound || stack.is(TorsionItems.EXPLOSIVE_SHELL);
    }

    @Override
    long minPower() {
        return MIN_POWER;
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    void act(ServerLevel level, Drive in, @Nullable Vec3 target) {
        count++;
        int slot = round(in.torque());
        if (slot < 0) {
            slot = shell();
        }
        if (target == null || slot < 0 || count < PERIOD || !onTarget(target)) {
            return;
        }
        count = 0;
        int weight = items.get(slot).getItem() instanceof RailgunRound r ? r.weight() : RailgunShot.SHELL;
        removeItem(slot, 1);
        Vec3 v = target.subtract(Vec3.atCenterOf(worldPosition)).normalize();
        level.addFreshEntity(new RailgunShot(level, worldPosition, muzzle().add(v), v.scale(RailgunShot.SPEED),
                placer(level), weight));
    }

    /* The slot holding the heaviest round {@code torque} can fire */
    private int round(int torque) {
        int best = -1;
        int heaviest = -1;
        for (int i = 0; i < SIZE; i++) {
            if (items.get(i).getItem() instanceof RailgunRound r && r.weight() > heaviest
                    && RailgunRound.torque(r.weight()) <= torque) {
                best = i;
                heaviest = r.weight();
            }
        }
        return best;
    }

    private int shell() {
        for (int i = 0; i < SIZE; i++) {
            if (items.get(i).is(TorsionItems.EXPLOSIVE_SHELL)) {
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
        return new RailgunMenu(id, inv, this);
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
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return PERIOD;
    }
}
