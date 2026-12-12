/*
 * Worm gearbox: 64 times the torque, a 64th of the speed less friction
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.Locale;
import java.util.function.Consumer;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.state.BlockState;

public final class WormGearboxBlockEntity extends DriveBlockEntity implements Gauged {
    public static final int RATIO = 64;

    public WormGearboxBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.WORM_GEARBOX.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(WormGearboxBlock.FACING);
    }

    /**
     * The share of speed that survives the worm: (128 − 4·log₂ω)/100, a
     * little over 1 below 128 rad/s and falling as the worm spins faster.
     */
    static double efficiency(int omega) {
        return (128 - 4 * Math.log(omega) / Math.log(2)) / 100;
    }

    /** The output for an input of {@code in}. */
    static Drive drive(Drive in) {
        if (in.isZero()) {
            return Drive.NONE;
        }
        int omega = (int) (in.omega() / RATIO * efficiency(in.omega()));
        int torque = in.torque() <= Drive.LIMIT / RATIO ? in.torque() * RATIO : Drive.LIMIT;
        return omega > 0 ? new Drive(torque, omega) : Drive.NONE;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        setOutput(drive(in));
        if (in.saturates(RATIO, true)) {
            Failure.grind(level, worldPosition, SoundEvents.BLAZE_HURT);
        }
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? walk.next(level, worldPosition, facing()) / RATIO : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing()) {
            walk.next(level, worldPosition, facing().getOpposite());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        int omega = input().omega();
        if (omega > 0) {
            out.accept(PowerGaugeItem.line("loss", String.format(Locale.ROOT, "%.2f", 100 * (1 - efficiency(omega)))));
        }
    }
}
