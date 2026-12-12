/*
 * AC electric engine: runs on an alternating redstone signal through a
 * magnetized shaft core, which loses its charge as it runs
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import dev.execant.torsion.item.GearPart;
import dev.execant.torsion.machine.RedstoneCycle;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class AcEngineBlockEntity extends EngineBlockEntity {
    private final SimpleContainer slot = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int i, ItemStack stack) {
            return EngineMenu.fits(EngineType.AC, i, stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            AcEngineBlockEntity.this.setChanged();
        }
    };
    private final RedstoneCycle redstone = new RedstoneCycle();
    /* Share of its rating a core of 2 µT stirs in it from one block away */
    private static final double INDUCTION = 0.0625;

    public AcEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AC_ENGINE.get(), pos, state);
    }

    @Override
    public Container items() {
        return slot;
    }

    @Override
    protected int extra() {
        return Math.min(Short.MAX_VALUE, MagnetizerBlockEntity.magnetization(slot.getItem(0)));
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        if (MagnetizerBlockEntity.magnetization(slot.getItem(0)) <= 0) {
            return false;
        }
        redstone.update(level, worldPosition);
        return redstone.alternating();
    }

    /**
     * Turns it a little, while it is not running, as a core of {@code field}
     * microteslas passes {@code distance} blocks away: weaker the farther.
     */
    public void induce(int field, double distance) {
        if (running() || distance <= 0) {
            return;
        }
        double share = INDUCTION * Math.log(field) / Math.log(2) / distance;
        int torque = (int) (share * type().torque());
        int omega = (int) (share * type().omega() / 4);
        if (torque > 0 && omega > 0) {
            setOutput(new Drive(torque, omega));
        }
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (!upgrade.is(TorsionItems.REDSTONE_UPGRADE)) {
            return super.upgrade(level, upgrade);
        }
        if (redstone.clock()) {
            return false;
        }
        redstone.clock(true);
        setChanged();
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (redstone.clock()) {
            Upgradeable.drop(level, pos, TorsionItems.REDSTONE_UPGRADE);
        }
    }

    /* A tungsten core holds its charge twice as long; spinning down, or stirred, it may have none */
    @Override
    protected void burn(ServerLevel level) {
        ItemStack core = slot.getItem(0);
        if (MagnetizerBlockEntity.magnetization(core) <= 0) {
            return;
        }
        boolean tungsten = core.is(TorsionItems.PARTS.get(GearPart.SHAFT_CORE).get(ShaftMaterial.TUNGSTEN).get());
        if (!tungsten || level.getRandom().nextBoolean()) {
            MagnetizerBlockEntity.magnetize(core, MagnetizerBlockEntity.magnetization(core) - 1);
            slot.setChanged();
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, slot.getItems());
        out.putBoolean("clock", redstone.clock());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        slot.setItem(0, items.get(0));
        redstone.clock(in.getBooleanOr("clock", false));
    }
}
