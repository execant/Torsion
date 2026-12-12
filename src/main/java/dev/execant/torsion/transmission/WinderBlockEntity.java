/*
 * Coil winder: one turn onto the coil each time enough shaft turns have
 * gone by, as far as the torque can pull; unwinding gives a fixed drive
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.TensionCoilItem;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.Difficulty;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class WinderBlockEntity extends DriveBlockEntity implements Cycled, MenuProvider {
    /* Unwinding: torque and speed of a plain coil, and ticks per turn */
    private static final int UNWIND_TORQUE = 8;
    private static final int UNWIND_SPEED = 1024;
    private static final int UNWIND_TICKS = 20;

    /* Menu data */
    static final int WINDING = 0;
    static final int CHARGE = 1;
    static final int LIMIT = 2;
    static final int DATA = 3;

    private final SimpleContainer coil = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int slot, ItemStack stack) {
            return stack.getItem() instanceof TensionCoilItem;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            WinderBlockEntity.this.setChanged();
        }
    };

    private boolean winding = true;
    private int ticks;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case WINDING -> winding ? 1 : 0;
                case CHARGE -> TensionCoilItem.charge(coil.getItem(0));
                case LIMIT -> limit(input().torque());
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

    public WinderBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.WINDER.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(WinderBlock.FACING);
    }

    public SimpleContainer coil() {
        return coil;
    }

    public boolean winding() {
        return winding;
    }

    public void toggle() {
        winding = !winding;
        ticks = 0;
        setChanged();
    }

    /* Turns the coil in the slot will take at {@code torque}; none without one */
    private int limit(int torque) {
        return coil.getItem(0).getItem() instanceof TensionCoilItem c
                ? Math.min(torque / c.stiffness(), TensionCoilItem.MAX_CHARGE) : 0;
    }

    private static int log2(int x) {
        return 31 - Integer.numberOfLeadingZeros(x);
    }

    /** Ticks between turns at {@code charge} turns and {@code omega} rad/s. */
    static int windTicks(int charge, int omega) {
        return charge < 2 ? 0 : log2(charge) / log2(omega + 1);
    }

    /** Chance per turn for a plain coil at {@code charge} turns to snap. */
    static double snapChance(int charge, Difficulty difficulty) {
        double factor = switch (difficulty) {
            case PEACEFUL, EASY -> 0.01;
            case NORMAL -> 0.05;
            case HARD -> 0.15;
        };
        return charge / 65536.0 * factor;
    }

    @Override
    protected void tick(ServerLevel level) {
        ItemStack stack = coil.getItem(0);
        ticks++;
        if (winding) {
            setOutput(Drive.NONE);
            Drive in = DriveSource.read(level, worldPosition, facing());
            setInput(in);
            if (stack.getItem() instanceof TensionCoilItem c && in.omega() > 0) {
                wind(level, stack, c, in);
            }
            return;
        }
        setInput(Drive.NONE);
        int charge = TensionCoilItem.charge(stack);
        if (!(stack.getItem() instanceof TensionCoilItem c) || charge <= 0) {
            setOutput(Drive.NONE);
            return;
        }
        setOutput(new Drive(UNWIND_TORQUE * c.scale(), UNWIND_SPEED * c.scale()));
        if (ticks >= UNWIND_TICKS * c.stiffness()) {
            ticks = 0;
            TensionCoilItem.setCharge(stack, charge - 1);
            coil.setChanged();
        }
    }

    private void wind(ServerLevel level, ItemStack stack, TensionCoilItem c, Drive in) {
        int charge = TensionCoilItem.charge(stack);
        if (ticks < windTicks(charge, in.omega())) {
            return;
        }
        ticks = 0;
        if (charge >= limit(in.torque())) {
            return;
        }
        TensionCoilItem.setCharge(stack, charge + 1);
        if (c.breakable() && level.getRandom().nextDouble() < snapChance(charge + 1, level.getDifficulty())) {
            stack = ItemStack.EMPTY;
            coil.setItem(0, stack);
            level.playSound(null, worldPosition, SoundEvents.ITEM_BREAK.value(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        coil.setChanged();
    }

    /* Unwinding, it drives like an engine */
    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing() && !output().isZero()) {
            walk.engine(worldPosition);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, coil);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new WinderMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, coil.getItems());
        out.putBoolean("winding", winding);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        coil.setItem(0, items.get(0));
        winding = in.getBooleanOr("winding", true);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public int operationTicks() {
        return input().omega() > 0
                ? Math.max(1, windTicks(TensionCoilItem.charge(coil.getItem(0)), input().omega())) : 0;
    }
}
