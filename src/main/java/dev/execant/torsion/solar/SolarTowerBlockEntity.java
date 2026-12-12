/*
 * Solar tower: water in the tower boils under the light of its mirrors
 * and drives a shaft below the plant's tallest tower
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.solar;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class SolarTowerBlockEntity extends DriveBlockEntity implements FluidPort, Gauged {
    public static final int CAPACITY = 4000;
    public static final int SPEED = 512;
    public static final int MAX_TORQUE = 16384;
    /* How often it looks over its plant again */
    private static final int SCAN_TICKS = 100;
    private static final int HEAT_TICKS = 20;
    /* Heat at the top of the tower per mirror in full light, in °C */
    private static final int HEAT_PER_MIRROR = 5;
    private static final int HOTTEST = 1750;
    private static final int MELTS = 1500;
    private static final int BURNS = 400;
    private static final int REACH = 3;

    private SolarPlant plant = SolarPlant.NONE;
    private float brightness;
    private int water;
    private int age;

    private final IntTank tank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);

    public SolarTowerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SOLAR_TOWER.get(), pos, state);
    }

    public int water() {
        return water;
    }

    public SolarPlant plant() {
        return plant;
    }

    /** Torque the plant gives in water: brightness times tower multiplier times one more than its mirrors. */
    public static int torque(float brightness, int multiplier, int mirrors) {
        return Math.min(MAX_TORQUE, (int) (brightness * multiplier * (mirrors + 1)));
    }

    /** Water boiled off each tick at {@code power} watts: 10 + 16 log2 P, rounded up to a round number. */
    public static int consumption(long power) {
        int base = 10 + 16 * (63 - Long.numberOfLeadingZeros(Math.max(1, power)));
        int step = base >= 1000 ? 1000 : base >= 100 ? 100 : 10;
        return (base + step - 1) / step * step;
    }

    private boolean tower(BlockPos p) {
        return level != null && level.getBlockState(p).getBlock() instanceof SolarTowerBlock;
    }

    private BlockPos bottom() {
        BlockPos p = worldPosition;
        while (tower(p.below())) {
            p = p.below();
        }
        return p;
    }

    private boolean primary() {
        return worldPosition.equals(plant.primary());
    }

    /* Water goes into the bottom of the column, from any side of any of its blocks */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        if (level == null || worldPosition.equals(bottom())) {
            return tank;
        }
        return level.getBlockEntity(bottom()) instanceof SolarTowerBlockEntity b ? b.tank : null;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        if (plant.primary() == null || plant.mirrors().isEmpty()) {
            out.accept(PowerGaugeItem.line("solar.none"));
        } else {
            out.accept(PowerGaugeItem.line("solar", plant.mirrors().size(), plant.multiplier(),
                    Math.round(brightness * 100)));
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        if (age++ % SCAN_TICKS == 0) {
            plant = SolarPlant.scan(level, worldPosition);
            brightness = plant.brightness(level);
            if (primary()) {
                plant.aim(level);
            }
        }
        if (!tower(worldPosition.below())) {
            setInput(Drive.NONE);
            setOutput(primary() ? generate() : Drive.NONE);
        }
        if (!tower(worldPosition.above()) && age % HEAT_TICKS == 0) {
            heat(level);
        }
    }

    private Drive generate() {
        int torque = torque(brightness, plant.multiplier(), plant.mirrors().size());
        int use = consumption((long) SPEED * torque);
        if (torque == 0 || water < use) {
            return Drive.NONE;
        }
        water -= use;
        setChanged();
        return new Drive(torque, SPEED);
    }

    /* The focus above the top of the tower heats its surroundings, sets fire to the living and can melt it */
    private void heat(ServerLevel level) {
        int t = (int) (HEAT_PER_MIRROR * plant.mirrors().size() * brightness);
        if (t <= 0) {
            return;
        }
        BlockPos above = worldPosition.above();
        for (BlockPos p : BlockPos.betweenClosed(above.offset(-REACH, 0, -REACH), above.offset(REACH, 0, REACH))) {
            Scorch.heat(level, p, Math.min(t, HOTTEST));
        }
        if (t > BURNS) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(above).inflate(REACH, 0, REACH))) {
                e.igniteForSeconds(3);
            }
        }
        if (t >= MELTS) {
            level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
        }
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == Direction.DOWN && primary()) {
            walk.engine(worldPosition);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == Direction.DOWN ? output() : Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("water", water);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
    }
}
