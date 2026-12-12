/*
 * Flywheel: spins up under torque and keeps turning what it drives
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The rotor's speed changes by (net torque) / (moment of inertia) per tick.
 * Speed is an integer, so a change smaller than 1 rad/s is applied as a
 * single step every ceil(1 / change) ticks.
 */
public final class FlywheelBlockEntity extends DriveBlockEntity {
    private int omega;
    private int torque;
    /* Load of the train it drives, last time it was asked */
    private int opposing;
    private int ticks;
    private int sinceHum;

    public FlywheelBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FLYWHEEL.get(), pos, state);
    }

    public FlywheelMaterial material() {
        return ((FlywheelBlock) getBlockState().getBlock()).material();
    }

    public Direction facing() {
        return getBlockState().getValue(FlywheelBlock.FACING);
    }

    public boolean burst() {
        return getBlockState().getValue(FlywheelBlock.BURST);
    }

    public int signal() {
        return (int) (15L * omega / material().maxSpeed());
    }

    @Override
    protected void tick(ServerLevel level) {
        if (burst()) {
            setInput(Drive.NONE);
            setOutput(Drive.NONE);
            return;
        }
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        int before = signal();
        spin(in);
        setOutput(omega > 0 ? new Drive(torque, omega) : Drive.NONE);
        if (signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        if (material().bursts(omega)) {
            fail(level);
        } else {
            hum(level);
        }
    }

    private void spin(Drive in) {
        FlywheelMaterial m = material();
        double inertia = m.inertia();
        ticks++;
        if (in.torque() >= m.minTorque()) {
            opposing = Load.of(this, facing());
            if (opposing <= in.torque()) {
                if (omega <= in.omega()) {
                    speedUp((in.torque() - opposing) / inertia);
                    omega = Math.min(omega, in.omega());
                } else {
                    slowDown((in.torque() + opposing) / inertia);
                }
                torque = Math.min(in.torque(), m.maxTorque());
            } else {
                slowDown((opposing - in.torque()) / inertia);
            }
        } else if (omega == 0) {
            torque = 0;
            ticks = 0;
        } else {
            opposing = Load.of(this, facing());
            slowDown(opposing / inertia);
        }
        if (omega <= 0) {
            torque = 0;
        }
    }

    private static int interval(double change) {
        return (int) Math.ceil(1 / change - 1e-9);
    }

    private void speedUp(double change) {
        if (change > 0 && change < 1) {
            if (ticks % interval(change) == 0) {
                omega++;
                ticks = 0;
            }
        } else {
            omega = (int) (omega + change);
        }
    }

    private void slowDown(double change) {
        if (change > 0 && change < 1) {
            if (ticks % interval(change) == 0) {
                omega--;
                ticks = 0;
            }
        } else {
            omega = (int) Math.max(0, omega - change);
        }
    }

    /**
     * The rotor's energy, scaled down at low speed and for the softer rotors,
     * sets the size of the blast.
     */
    private void fail(ServerLevel level) {
        FlywheelMaterial m = material();
        double energy = m.inertia() * omega * omega / 2;
        double factor = 0.25 * Math.sqrt(omega);
        if (m == FlywheelMaterial.STONE) {
            factor /= 2.5;
        }
        if (m == FlywheelMaterial.STONE || m == FlywheelMaterial.GOLD) {
            factor *= 1.25;
        }
        factor *= Math.pow(omega / 65536.0, 1.5);
        float power = (float) Math.min(12, Math.cbrt(energy / factor / 2.5e6));
        omega = 0;
        torque = 0;
        setOutput(Drive.NONE);
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(FlywheelBlock.BURST, true));
        level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5,
                Math.max(1, power), Level.ExplosionInteraction.BLOCK);
    }

    /* Faster rotors hum higher and more often */
    private void hum(ServerLevel level) {
        if (omega == 0) {
            sinceHum = Integer.MAX_VALUE / 2;
            return;
        }
        float pitch = (float) Math.max(0.01, Math.sqrt(omega / 1024.0));
        if (++sinceHum < -3 / (pitch * pitch) + 69 / pitch) {
            return;
        }
        sinceHum = 0;
        level.playSound(null, worldPosition, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0F, pitch);
    }

    /*
     * A flywheel driven by a weaker one holds back its full rated torque;
     * otherwise it pulls what it is still taking to catch up, plus its own load.
     */
    @Override
    public double load(Direction face, Load walk) {
        if (face != facing().getOpposite() || burst()) {
            return 0;
        }
        if (walk.asker() instanceof FlywheelBlockEntity f && f.material().ordinal() < material().ordinal()) {
            return material().maxTorque();
        }
        int target = input().omega();
        return omega < target - target / 20 ? torque + opposing : opposing;
    }

    /* A rotor fed by nothing is a source of its own */
    @Override
    public void sources(Direction face, Sources walk) {
        if (face != facing() || burst()) {
            return;
        }
        int before = walk.engines();
        walk.next(level, worldPosition, facing().getOpposite());
        if (walk.engines() == before && omega > 0) {
            walk.engine(worldPosition);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("omega", omega);
        out.putInt("torque", torque);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        omega = Math.max(0, in.getIntOr("omega", 0));
        torque = Math.max(0, in.getIntOr("torque", 0));
    }
}
