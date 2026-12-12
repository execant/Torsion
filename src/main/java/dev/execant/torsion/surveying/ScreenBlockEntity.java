/*
 * Screen: driven from below, it calls up the camera within 64 blocks
 * whose dyes match its own three, for a player who uses it sneaking.
 * Its comparator output is 15 while no such camera is found.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.surveying;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ScreenBlockEntity extends DriveBlockEntity implements MachineContainer, MenuProvider {
    public static final int MIN_TORQUE = 4;
    public static final int MIN_SPEED = 1;
    public static final long MIN_POWER = 1024;
    public static final int SEARCH = 64;
    /* Ticks between looks for its camera, for the comparator */
    private static final int LOOK_TICKS = 20;
    private static final int[] SLOTS = {0, 1, 2};

    private final NonNullList<ItemStack> items = NonNullList.withSize(CameraBlockEntity.CODE, ItemStack.EMPTY);
    private boolean linked;
    private int ticks;

    public ScreenBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SCREEN.get(), pos, state);
    }

    public boolean powered() {
        Drive in = input();
        return in.torque() >= MIN_TORQUE && in.omega() >= MIN_SPEED && in.power() >= MIN_POWER;
    }

    /** The nearest camera within {@link #SEARCH} blocks whose dyes match this screen's, if any. */
    public Optional<CameraBlockEntity> camera() {
        List<DyeColor> code = CameraBlockEntity.code(items, 0);
        if (code == null) {
            return Optional.empty();
        }
        return cameras(level, worldPosition).stream().filter(c -> code.equals(c.code()))
                .min(Comparator.comparingDouble(c -> c.getBlockPos().distSqr(worldPosition)));
    }

    /* Cameras in the loaded chunks within reach */
    private static List<CameraBlockEntity> cameras(Level level, BlockPos pos) {
        int lo = SectionPos.blockToSectionCoord(pos.getX() - SEARCH);
        int hi = SectionPos.blockToSectionCoord(pos.getX() + SEARCH);
        int loZ = SectionPos.blockToSectionCoord(pos.getZ() - SEARCH);
        int hiZ = SectionPos.blockToSectionCoord(pos.getZ() + SEARCH);
        List<CameraBlockEntity> found = new ArrayList<>();
        for (int cx = lo; cx <= hi; cx++) {
            for (int cz = loZ; cz <= hiZ; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    BlockPos at = be.getBlockPos();
                    if (be instanceof CameraBlockEntity c && Math.abs(at.getX() - pos.getX()) <= SEARCH
                            && Math.abs(at.getY() - pos.getY()) <= SEARCH
                            && Math.abs(at.getZ() - pos.getZ()) <= SEARCH) {
                        found.add(c);
                    }
                }
            }
        }
        return found;
    }

    /** The camera a player using the screen would see through: none without power or while it is run down. */
    public Optional<CameraBlockEntity> live() {
        return powered() ? camera().filter(CameraBlockEntity::on) : Optional.empty();
    }

    public void activate(ServerPlayer player) {
        live().ifPresent(c -> c.activate(player, worldPosition));
    }

    public int signal() {
        return linked ? 0 : 15;
    }

    @Override
    protected void tick(ServerLevel level) {
        setInput(DriveSource.read(level, worldPosition, Direction.DOWN));
        if (ticks-- <= 0) {
            ticks = LOOK_TICKS;
            boolean now = camera().isPresent();
            if (now != linked) {
                linked = now;
                setChanged();
            }
        }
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
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return stack.has(DataComponents.DYE);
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
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ScreenMenu(id, inv, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putBoolean("linked", linked);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        linked = in.getBooleanOr("linked", false);
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, MIN_SPEED, MIN_POWER);
    }
}
