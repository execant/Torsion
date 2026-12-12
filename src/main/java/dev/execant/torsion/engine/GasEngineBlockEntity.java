/*
 * Gasoline engine: burns ethanol, poured in by the bucket or melted down
 * from crystals in its slot
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public class GasEngineBlockEntity extends EngineBlockEntity {
    public static final int FUEL_CAPACITY = 240_000;
    /* mB burnt each time the fuel timer runs out */
    static final int BURN = 10;

    protected final SimpleContainer slots;
    protected int fuel;
    private @Nullable IntTank fuelTank;

    public GasEngineBlockEntity(BlockPos pos, BlockState state) {
        this(TorsionBlockEntities.GAS_ENGINE.get(), pos, state);
    }

    protected GasEngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        EngineType kind = ((EngineBlock) state.getBlock()).type();
        slots = new SimpleContainer(kind.slots()) {
            @Override
            public boolean canPlaceItem(int i, ItemStack stack) {
                return EngineMenu.fits(kind, i, stack);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                GasEngineBlockEntity.this.setChanged();
            }
        };
    }

    @Override
    public Container items() {
        return slots;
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
            fuelTank = new IntTank(TorsionFluids.ETHANOL.source(), () -> FUEL_CAPACITY, () -> fuel, n -> fuel = n,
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
    protected void refuel(ServerLevel level) {
        ItemStack stack = slots.getItem(0);
        if (stack.is(TorsionItems.ETHANOL_CRYSTALS.get()) && fuel + Tank.BUCKET <= FUEL_CAPACITY) {
            stack.shrink(1);
            fuel += Tank.BUCKET;
            slots.setChanged();
        }
    }

    /* A performance upgrade makes it a performance engine, which keeps its fuel, slots and heat */
    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (type() != EngineType.GASOLINE || !upgrade.is(TorsionItems.PERFORMANCE_UPGRADE)) {
            return super.upgrade(level, upgrade);
        }
        CompoundTag tag = saveWithoutMetadata(level.registryAccess());
        slots.clearContent();
        BlockState performance = TorsionBlocks.PERFORMANCE_ENGINE.get().withPropertiesOf(getBlockState());
        level.setBlockAndUpdate(worldPosition, performance);
        if (level.getBlockEntity(worldPosition) instanceof PerformanceEngineBlockEntity be) {
            be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
            be.setChanged();
        }
        return true;
    }

    @Override
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        int added = Tank.pour(stack, TorsionFluids.ETHANOL.bucket().get(), fuel, FUEL_CAPACITY);
        if (added > 0) {
            fuel += added;
            Tank.swap(player, hand, stack, Items.BUCKET);
        } else if (Tank.draw(stack, fuel)) {
            fuel -= Tank.BUCKET;
            Tank.swap(player, hand, stack, TorsionFluids.ETHANOL.bucket().get());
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
        ContainerHelper.saveAllItems(out, slots.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        fuel = Math.clamp(in.getIntOr("fuel", 0), 0, FUEL_CAPACITY);
        NonNullList<ItemStack> items = NonNullList.withSize(slots.getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        for (int i = 0; i < items.size(); i++) {
            slots.setItem(i, items.get(i));
        }
    }
}
