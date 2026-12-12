/*
 * Aggregator: a fast fan that condenses water out of the air, more where
 * the air is wetter
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class AggregatorBlockEntity extends DriveBlockEntity implements MenuProvider, FluidPort {
    static final int MIN_SPEED = 4096;
    static final long MIN_POWER = 8192;
    public static final int CAPACITY = 128000;
    /** Too hot to condense anything at or above this. */
    public static final int MAX_TEMPERATURE = 100;
    private static final int UPDATE_TICKS = 20;

    /* Menu data */
    public static final int WATER = 0;
    public static final int TEMPERATURE = 1;
    public static final int RATE = 2;
    static final int DATA = 3;

    private int water;
    private int temperature;
    private int rate;
    private int age;
    private final IntTank tank = IntTank.output(() -> Fluids.WATER, () -> CAPACITY, () -> water,
            n -> water = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case WATER -> water;
                case TEMPERATURE -> temperature;
                case RATE -> rate;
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

    public AggregatorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.AGGREGATOR.get(), pos, state);
    }

    public int water() {
        return water;
    }

    public int temperature() {
        return temperature;
    }

    /**
     * Millibuckets a tick at {@code omega} and {@code torque} in air of
     * {@code humidity} (the biome's downfall, 0 to 1): the square of the
     * torque times the humidity, at least 2, spread over 80 less 5 log2 ω
     * ticks.
     */
    public static int rate(double omega, double torque, double humidity) {
        int ticks = Math.max(1, (int) (80 - 5 * Math.log(omega + 1) / Math.log(2)));
        return Math.max(2, (int) (torque * torque * humidity)) / ticks;
    }

    /* Water leaves by pipe at the sides */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != null && side.getAxis().isHorizontal() ? tank : null;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        int ambient = Ambient.celsius(level, worldPosition);
        if (++age % UPDATE_TICKS == 0) {
            temperature += (ambient - temperature) / 4;
            setChanged();
        }
        rate = 0;
        if (in.omega() < MIN_SPEED || in.power() < MIN_POWER || temperature >= MAX_TEMPERATURE
                || temperature >= ambient) {
            return;
        }
        float downfall = level.getBiome(worldPosition).value().getModifiedClimateSettings().downfall();
        rate = rate(in.omega(), in.torque(), Math.clamp(downfall, 0, 1));
        if (rate > 0 && water < CAPACITY) {
            water = Math.min(CAPACITY, water + rate);
            setChanged();
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return 0;
    }

    @Override
    public Floor floor() {
        return new Floor(0, MIN_SPEED, MIN_POWER);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AggregatorMenu(id, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("water", water);
        out.putInt("temperature", temperature);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        temperature = in.getIntOr("temperature", 0);
    }
}
