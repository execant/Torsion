/*
 * Power gauge: reports the power through a block and what it holds
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.item;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import dev.execant.torsion.client.IoOverlay;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.piping.FluidPipeBlockEntity;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Gauged;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

public final class PowerGaugeItem extends Item {
    private static final String[] PREFIXES = {"", "k", "M", "G", "T"};
    private static final String KEY = "message.torsion.power_gauge.";

    public PowerGaugeItem(Properties props) {
        super(props);
    }

    public static String formatPower(long watts) {
        double v = watts;
        int i = 0;
        while (v >= 1000 && i < PREFIXES.length - 1) {
            v /= 1000;
            i++;
        }
        return i == 0 ? watts + " W" : String.format(Locale.ROOT, "%.3f %sW", v, PREFIXES[i]);
    }

    /** One gauge line, {@code message.torsion.power_gauge.<key>}. */
    public static Component line(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    /** The name of {@code side}, for gauge lines. */
    public static Component side(Direction side) {
        return Component.translatable("direction.torsion." + side.getName());
    }

    /** The line {@code key} for {@code d} through {@code face}. */
    public static Component side(String key, Direction face, Drive d) {
        return line(key, side(face), d.torque(), d.omega(), formatPower(d.power()));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        BlockEntity be = ctx.getLevel().getBlockEntity(ctx.getClickedPos());
        if (!(be instanceof DriveBlockEntity || be instanceof FluidPort || be instanceof FluidPipeBlockEntity
                || be instanceof Heated || be instanceof Ranged || be instanceof Cycled || be instanceof Gauged)) {
            return InteractionResult.PASS;
        }
        Player player = ctx.getPlayer();
        if (ctx.getLevel().isClientSide()) {
            IoOverlay.flash(ctx.getClickedPos());
        } else if (player != null) {
            read(be, ctx.getClickedFace(), player::sendSystemMessage);
        }
        return InteractionResult.SUCCESS;
    }

    /** Everything the gauge tells of {@code be}, used on its {@code face}. */
    public static void read(BlockEntity be, Direction face, Consumer<Component> out) {
        Component name = be.getBlockState().getBlock().getName();
        if (be instanceof DriveBlockEntity d) {
            power(name, d.input(), d.output(), out);
            floor(d.floor(), d.input(), out);
        }
        if (be instanceof Heated h) {
            out.accept(line("temperature", h.temperature()));
        }
        if (be instanceof Ranged r) {
            out.accept(line("range", r.range(), r.maxRange()));
        }
        if (be instanceof Cycled c && c.operationTicks() > 0) {
            out.accept(line("time", seconds(c.operationTicks())));
        }
        if (be instanceof FluidPipeBlockEntity pipe) {
            out.accept(pipe.amount() > 0 && pipe.fluid() != Fluids.EMPTY
                    ? line("pipe", pipe.amount(), pipe.fluid().getFluidType().getDescription())
                    : line("pipe.empty"));
        }
        if (be instanceof Gauged g) {
            g.gauge(out);
        }
        if (be instanceof FluidPort port) {
            for (IntTank t : tanks(port, face)) {
                tank(t, out);
            }
        }
    }

    /* Its tanks as a whole, else as seen from the face used, else from the first side that has any */
    private static List<IntTank> tanks(FluidPort port, Direction face) {
        List<IntTank> ts = port.tanks(null);
        if (ts.isEmpty()) {
            ts = port.tanks(face);
        }
        for (Direction d : Direction.values()) {
            if (!ts.isEmpty()) {
                break;
            }
            ts = port.tanks(d);
        }
        return ts;
    }

    /* What it takes in and gives out, once if they are the same */
    private static void power(Component name, Drive in, Drive out, Consumer<Component> lines) {
        if (in.isZero() && out.isZero()) {
            lines.accept(line("idle", name));
        } else if (in.equals(out)) {
            lines.accept(drive("through", name, in));
        } else {
            if (!in.isZero()) {
                lines.accept(drive("in", name, in));
            }
            if (!out.isZero()) {
                lines.accept(drive("out", name, out));
            }
        }
    }

    /* Each part of its least input it is not given */
    private static void floor(Floor f, Drive in, Consumer<Component> out) {
        if (in.torque() < f.torque()) {
            out.accept(line("floor.torque", f.torque()));
        }
        if (in.omega() < f.omega()) {
            out.accept(line("floor.speed", f.omega()));
        }
        if (in.power() < f.power()) {
            out.accept(line("floor.power", formatPower(f.power())));
        }
    }

    /** {@code ticks} as seconds, with no trailing zeros. */
    public static String seconds(int ticks) {
        return BigDecimal.valueOf(ticks * 5L, 2).stripTrailingZeros().toPlainString();
    }

    private static Component drive(String key, Component name, Drive d) {
        return line(key, name, d.torque(), d.omega(), formatPower(d.power()));
    }

    private static void tank(IntTank t, Consumer<Component> out) {
        long held = t.getAmountAsLong(0);
        FluidResource f = t.getResource(0);
        long room = t.getCapacityAsLong(0, f);
        out.accept(held > 0 ? line("tank", held, f.getHoverName(), room) : line("tank.empty", room));
    }
}
