/*
 * Cooling fin: draws a degree at a time out of the machine it is fixed to,
 * as long as the fin itself is the cooler
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.machine;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class CoolingFinBlockEntity extends BlockEntity {
    /** How often it works: every 20, 40 or 80 ticks. */
    public enum Setting {
        FULL(20), HALF(40), QUARTER(80);

        public final int ticks;

        Setting(int ticks) {
            this.ticks = ticks;
        }

        Setting next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /* Lava beside a fin makes it this hot */
    private static final int LAVA = 2600;

    private Setting setting = Setting.FULL;
    private int temperature;
    private int age;

    public CoolingFinBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.COOLING_FIN.get(), pos, state);
    }

    public int temperature() {
        return temperature;
    }

    public Setting setting() {
        return setting;
    }

    Setting nextSetting() {
        setting = setting.next();
        setChanged();
        return setting;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CoolingFinBlockEntity be) {
        be.tick((ServerLevel) level, state.getValue(CoolingFinBlock.FACING));
    }

    private void tick(ServerLevel level, Direction target) {
        if (++age < setting.ticks) {
            return;
        }
        age = 0;
        updateTemperature(level);
        if (level.getBlockEntity(worldPosition.relative(target)) instanceof Heated machine && machine.finCooled()
                && machine.temperature() > temperature) {
            temperature++;
            machine.addTemperature(-1);
        }
        setChanged();
    }

    /** Air from a fan turning at {@code power} watts: once a second, down toward its surroundings. */
    public void fanned(ServerLevel level, long power) {
        level.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                worldPosition.getZ() + 0.5, 1, 0.4, 0.4, 0.4, 0);
        if (level.getGameTime() % 20 != 0 || temperature <= Ambient.celsius(level, worldPosition)) {
            return;
        }
        temperature -= (int) Math.min(10, 1 + power / 32768);
        setChanged();
    }

    /* Toward its surroundings: up a degree at a time, down two */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        boolean water = false;
        boolean lava = false;
        boolean ice = false;
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(worldPosition.relative(d));
            water |= s.getFluidState().is(FluidTags.WATER);
            lava |= s.getFluidState().is(FluidTags.LAVA);
            ice |= s.is(BlockTags.ICE);
        }
        if (water) {
            ambient -= 5;
        }
        if (lava) {
            ambient = LAVA;
        }
        if (ice) {
            ambient -= 15;
        }
        temperature = ambient > temperature ? temperature + 1 : Math.max(ambient, temperature - 2);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("temperature", temperature);
        out.putInt("setting", setting.ordinal());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        temperature = in.getIntOr("temperature", 0);
        setting = Setting.values()[Math.clamp(in.getIntOr("setting", 0), 0, Setting.values().length - 1)];
    }
}
