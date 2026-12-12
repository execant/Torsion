/*
 * Microturbine: a small turbine on jet fuel, very fast and very weak
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class TurbineBlockEntity extends EngineBlockEntity {
    public static final int FUEL_CAPACITY = 240_000;
    /* mB burnt each time the fuel timer runs out */
    static final int BURN = 10;

    protected int fuel;
    private @Nullable IntTank fuelTank;

    public TurbineBlockEntity(BlockPos pos, BlockState state) {
        this(TorsionBlockEntities.MICROTURBINE.get(), pos, state);
    }

    protected TurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public int fuel() {
        return fuel;
    }

    /* Fuel comes in from below */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        if (side != Direction.DOWN) {
            return null;
        }
        if (fuelTank == null) {
            fuelTank = new IntTank(TorsionFluids.JET_FUEL.source(), () -> FUEL_CAPACITY, () -> fuel, n -> fuel = n,
                    this::setChanged);
        }
        return fuelTank;
    }

    @Override
    public int signal() {
        return (int) (15L * fuel / FUEL_CAPACITY);
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        return fuel > 0;
    }

    @Override
    protected int burnAmount() {
        return BURN;
    }

    @Override
    protected void burn(ServerLevel level) {
        fuel = Math.max(0, fuel - BURN);
    }

    @Override
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        int added = Tank.pour(stack, TorsionFluids.JET_FUEL.bucket().get(), fuel, FUEL_CAPACITY);
        if (added > 0) {
            fuel += added;
            Tank.swap(player, hand, stack, Items.BUCKET);
        } else if (Tank.draw(stack, fuel)) {
            fuel -= Tank.BUCKET;
            Tank.swap(player, hand, stack, TorsionFluids.JET_FUEL.bucket().get());
        } else {
            return false;
        }
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("fuel", fuel);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fuel = Math.clamp(in.getIntOr("fuel", 0), 0, FUEL_CAPACITY);
    }
}
