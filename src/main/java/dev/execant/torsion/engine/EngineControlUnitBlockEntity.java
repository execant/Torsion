/*
 * Engine control unit: throttles the piston engine or turbine above it and
 * feeds it fuel from its own tank
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class EngineControlUnitBlockEntity extends BlockEntity implements MenuProvider, FluidPort {
    /** How fast the engine may turn and how long its fuel lasts. */
    public enum Setting {
        SHUTDOWN(0, 0, 0), STANDBY(16, 64, 0.4F), LOW(4, 8, 0.6F), MEDIUM(2, 2, 0.8F), FULL(1, 1, 1);

        /** The engine's top speed is divided by this; 0 stops it. */
        public final int slowdown;
        /** Its fuel lasts this many times as long. */
        public final int economy;
        /** Its running sound plays at this many times its pitch, and as much slower. */
        public final float pitch;

        Setting(int slowdown, int economy, float pitch) {
            this.slowdown = slowdown;
            this.economy = economy;
            this.pitch = pitch;
        }
    }

    public static final int CAPACITY = 3000;
    /* A changed redstone signal holds for this long before it is read again */
    private static final int DEBOUNCE = 60;

    /* Menu data */
    public static final int SETTING = 0;
    public static final int REDSTONE = 1;
    public static final int FUEL = 2;
    static final int DATA = 3;

    private Setting setting = Setting.FULL;
    private boolean redstone;
    private Fluid fuel = Fluids.EMPTY;
    private int amount;
    private int signal;
    private int hold;

    private final IntTank tank = new IntTank(this::fuel, () -> CAPACITY, () -> amount, this::setAmount,
            this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case SETTING -> setting.ordinal();
                case REDSTONE -> redstone ? 1 : 0;
                case FUEL -> amount;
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

    public EngineControlUnitBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ENGINE_CONTROL_UNIT.get(), pos, state);
    }

    public Setting setting() {
        return setting;
    }

    public int amount() {
        return amount;
    }

    public void select(Setting s) {
        setting = s;
        redstone = false;
        setChanged();
    }

    public void toggleRedstone() {
        redstone = !redstone;
        setChanged();
    }

    /** How many times as long the fuel lasts in an engine of {@code type}; turbines gain an eighth as much. */
    public int economy(EngineType type) {
        return Math.max(1, type.turbine() ? setting.economy / 8 : setting.economy);
    }

    private @Nullable EngineBlockEntity engine() {
        return level != null && level.getBlockEntity(worldPosition.above()) instanceof EngineBlockEntity e
                && e.type().throttled() ? e : null;
    }

    /* What it holds, or when empty what the engine above burns */
    private Fluid fuel() {
        if (fuel != Fluids.EMPTY) {
            return fuel;
        }
        EngineBlockEntity e = engine();
        IntTank t = e == null ? null : e.tank(Direction.DOWN);
        return t == null ? Fluids.EMPTY : t.fluid();
    }

    private void setAmount(int n) {
        if (n > 0 && fuel == Fluids.EMPTY) {
            fuel = fuel();
        }
        amount = n;
        if (n == 0) {
            fuel = Fluids.EMPTY;
        }
    }

    /* Fuel lines join it on every side */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return tank;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, EngineControlUnitBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    private void tick(ServerLevel level) {
        readRedstone(level);
        EngineBlockEntity e = engine();
        IntTank into = e == null ? null : e.tank(Direction.DOWN);
        if (into == null || amount == 0) {
            return;
        }
        try (Transaction tx = Transaction.openRoot()) {
            int put = into.insert(FluidResource.of(fuel), Math.min(amount, amount / 4 + 1), tx);
            tx.commit();
            if (put > 0) {
                setAmount(amount - put);
                setChanged();
            }
        }
    }

    /* Full signal shuts the engine down; weaker ones step it from full speed toward standby */
    private void readRedstone(ServerLevel level) {
        if (hold > 0) {
            hold--;
        }
        int power = hold == 0 ? level.getBestNeighborSignal(worldPosition) : signal;
        if (power != signal) {
            hold = DEBOUNCE;
        }
        signal = power;
        if (redstone) {
            Setting next = power == 15 ? Setting.SHUTDOWN : Setting.values()[4 - power / 3];
            if (next != setting) {
                setting = next;
                setChanged();
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new EngineControlUnitMenu(id, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("setting", setting.ordinal());
        out.putBoolean("redstone", redstone);
        if (amount > 0) {
            out.store("fuel", BuiltInRegistries.FLUID.byNameCodec(), fuel);
            out.putInt("amount", amount);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        setting = Setting.values()[Math.clamp(in.getIntOr("setting", Setting.FULL.ordinal()), 0, 4)];
        redstone = in.getBooleanOr("redstone", false);
        fuel = in.read("fuel", BuiltInRegistries.FLUID.byNameCodec()).orElse(Fluids.EMPTY);
        amount = fuel == Fluids.EMPTY ? 0 : Math.clamp(in.getIntOr("amount", 0), 0, CAPACITY);
        if (!fuel.isSame(TorsionFluids.ETHANOL.source().get()) && !fuel.isSame(TorsionFluids.JET_FUEL.source().get())) {
            fuel = Fluids.EMPTY;
            amount = 0;
        }
    }
}
