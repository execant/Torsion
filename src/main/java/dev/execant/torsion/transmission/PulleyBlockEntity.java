/*
 * Pulley: one end of a belt or chain. The driving end reads its axle, the
 * driven end gives what the strap can carry, which suffers in the rain.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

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
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class PulleyBlockEntity extends DriveBlockEntity implements Gauged {
    /** Torque a take-off belt moves, dry and wet. */
    public static final int TAKEOFF = 64;
    public static final int TAKEOFF_WET = 16;

    private static final int RAIN_CHANCE = 900;
    private static final int WET_TICKS = 3600;
    private static final int MAX_WET = 18000;
    private static final int HUM_TICKS = 26;

    private @Nullable BlockPos link;
    private int wet;

    public PulleyBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.PULLEY.get(), pos, state);
    }

    public PulleyKind kind() {
        return ((PulleyBlock) getBlockState().getBlock()).kind();
    }

    public Direction facing() {
        return getBlockState().getValue(PulleyBlock.FACING);
    }

    public boolean driven() {
        return getBlockState().getValue(PulleyBlock.DRIVEN);
    }

    /* Whether power also leaves through the face opposite the axle */
    public boolean split() {
        return kind() == PulleyKind.TAKEOFF || getBlockState().getValue(PulleyBlock.SPLIT);
    }

    public @Nullable BlockPos link() {
        return link;
    }

    public boolean wet() {
        return wet > 0;
    }

    /** Soaks the strap for 3 minutes per unit of {@code amount}, 15 at most. */
    public void soak(float amount) {
        wet = Math.min(wet + (int) (WET_TICKS * amount), MAX_WET);
        setChanged();
    }

    private static Drive of(int torque, int omega) {
        return torque > 0 && omega > 0 ? new Drive(torque, omega) : Drive.NONE;
    }

    /** {@code omega} past {@code limit} slips, keeping only the square root of the excess. */
    static int slip(int omega, int limit) {
        return omega <= limit ? omega : (int) (limit + Math.sqrt(omega - limit));
    }

    /**
     * What a driven pulley gives for {@code share} on the strap. {@code grip}
     * scales the speed of a wet take-off belt, 0.75 to 1.
     */
    static Drive carry(PulleyKind kind, Drive share, boolean wet, boolean split, double grip) {
        int limit = wet ? kind.speed() / 4 : kind.speed();
        if (kind == PulleyKind.TAKEOFF) {
            int omega = wet ? (int) (share.omega() * grip) : share.omega();
            return of(Math.min(share.torque(), wet ? TAKEOFF_WET : TAKEOFF), slip(omega, limit));
        }
        int torque = Math.min(share.torque(), wet ? kind.torque() / 4 : kind.torque());
        return of(split ? torque / 2 : torque, slip(share.omega(), limit));
    }

    /** A dry chain driven past its speed limit flies apart. */
    static boolean snaps(PulleyKind kind, int omega, boolean wet) {
        return kind == PulleyKind.CHAIN && slip(omega, wet ? kind.speed() / 4 : kind.speed()) > kind.speed();
    }

    /* Power this pulley puts on the strap when driving it */
    private Drive share() {
        Drive in = input();
        return kind() != PulleyKind.TAKEOFF && split() ? of(in.torque() - in.torque() / 2, in.omega()) : in;
    }

    private int distance(BlockPos other) {
        return worldPosition.distManhattan(other);
    }

    /**
     * Whether a strap can run from here to {@code o}: one driving and one
     * driven end, axles parallel, in a straight line across them, and
     * nothing solid between.
     */
    public boolean canLink(PulleyBlockEntity o) {
        BlockPos d = o.worldPosition.subtract(worldPosition);
        int n = distance(o.worldPosition);
        Direction dir = Direction.getNearest(d, null);
        if (dir == null || Math.abs(d.get(dir.getAxis())) != n || dir.getAxis() == facing().getAxis()
                || o.facing().getAxis() != facing().getAxis() || o.driven() == driven() || o.kind() != kind()) {
            return false;
        }
        for (int i = 1; i < n; i++) {
            if (!level.getBlockState(worldPosition.relative(dir, i)).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    /* The other end, while the strap between them still holds */
    private @Nullable PulleyBlockEntity partner() {
        if (link == null || !level.isLoaded(link) || !(level.getBlockEntity(link) instanceof PulleyBlockEntity o)
                || !worldPosition.equals(o.link) || !canLink(o)) {
            return null;
        }
        return o;
    }

    /** Links both ends without asking for straps; false if they cannot be linked. */
    public boolean link(PulleyBlockEntity o) {
        if (link != null || o.link != null || !canLink(o)) {
            return false;
        }
        link = o.worldPosition.immutable();
        o.link = worldPosition.immutable();
        setChanged();
        o.setChanged();
        sync();
        o.sync();
        return true;
    }

    /** Links to the pulley at {@code other}, using one strap from {@code stack} per block between. */
    public Component connect(BlockPos other, ItemStack stack, Player player) {
        if (!(level.getBlockEntity(other) instanceof PulleyBlockEntity o)) {
            return Component.translatable("message.torsion.pulley.gone");
        }
        if (link != null || o.link != null) {
            return Component.translatable("message.torsion.pulley.taken");
        }
        int cost = distance(other) - 1;
        if (!player.hasInfiniteMaterials() && stack.getCount() < cost) {
            return Component.translatable("message.torsion.pulley.short", cost);
        }
        if (!link(o)) {
            return Component.translatable("message.torsion.pulley.invalid");
        }
        stack.consume(cost, player);
        return Component.translatable("message.torsion.pulley.linked");
    }

    /* Drops the strap and frees the other end */
    private void unlink() {
        PulleyBlockEntity o = partner();
        if (o != null) {
            int n = Math.min(distance(o.worldPosition) - 1, kind().strap().getDefaultMaxStackSize());
            if (n > 0) {
                Block.popResource(level, worldPosition, new ItemStack(kind().strap(), n));
            }
            o.link = null;
            o.setChanged();
            o.sync();
        }
        link = null;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null && !level.isClientSide()) {
            unlink();
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        if (level.isRainingAt(worldPosition.above()) && level.getRandom().nextInt(RAIN_CHANCE) == 0) {
            soak(1);
        }
        if (driven()) {
            follow(level);
        } else {
            Drive in = DriveSource.read(level, worldPosition, facing());
            setInput(in);
            if (kind() == PulleyKind.TAKEOFF) {
                int taken = partner() != null ? (wet() ? TAKEOFF_WET : TAKEOFF) : 0;
                setOutput(of(in.torque() - taken, in.omega()));
            } else {
                setOutput(split() ? of(in.torque() / 2, in.omega()) : Drive.NONE);
            }
        }
        if (driven() ? output().isZero() : input().isZero()) {
            return;
        }
        if (wet > 0) {
            wet--;
        }
        if (level.getGameTime() % HUM_TICKS == 0) {
            level.playSound(null, worldPosition, kind() == PulleyKind.CHAIN ? SoundEvents.CHAIN_STEP
                    : SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.6F, 1.0F);
        }
    }

    /* Driven end: take what the strap brings, or coast down without it */
    private void follow(ServerLevel level) {
        PulleyBlockEntity d = partner();
        Drive share = d == null ? Drive.NONE : d.share();
        if (d != null && snaps(kind(), share.omega(), wet())) {
            level.removeBlock(worldPosition, false);
            level.explode(null, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, 2.0F, Level.ExplosionInteraction.BLOCK);
            return;
        }
        Drive belt = d == null ? Drive.NONE
                : carry(kind(), share, wet(), split(), 0.75 + 0.25 * level.getRandom().nextDouble());
        if (kind() == PulleyKind.TAKEOFF) {
            Drive inline = DriveSource.read(level, worldPosition, facing());
            setInput(inline);
            if (!inline.isZero() || !belt.isZero()) {
                long torque = (long) inline.torque() + belt.torque();
                setOutput(of((int) Math.min(torque, Drive.LIMIT), (inline.omega() + belt.omega()) / 2));
                return;
            }
        } else {
            setInput(share);
            if (d != null) {
                setOutput(belt);
                return;
            }
        }
        setOutput(d != null ? Drive.NONE : coast());
    }

    /* Whether the strap is given more torque or speed than it holds, and wastes the rest */
    private boolean slipping() {
        PulleyBlockEntity end = driven() ? this : partner();
        PulleyBlockEntity start = end == null ? null : end.partner();
        if (start == null) {
            return false;
        }
        Drive s = start.share();
        int cut = end.wet() ? 4 : 1;
        int torque = kind() == PulleyKind.TAKEOFF ? (end.wet() ? TAKEOFF_WET : TAKEOFF) : kind().torque() / cut;
        return s.torque() > torque || s.omega() > kind().speed() / cut;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        if (kind() != PulleyKind.TAKEOFF && split()) {
            out.accept(PowerGaugeItem.line("pulley.split"));
        }
        if (slipping()) {
            out.accept(PowerGaugeItem.line("pulley.slip"));
        }
    }

    private Drive coast() {
        Drive prev = output();
        return of(prev.torque(), (int) (prev.omega() * 0.98));
    }

    @Override
    public Drive driveAt(Direction face) {
        Direction f = facing();
        if (driven() && kind() != PulleyKind.TAKEOFF) {
            return face == f || split() && face == f.getOpposite() ? output() : Drive.NONE;
        }
        return face == f.getOpposite() ? output() : Drive.NONE;
    }

    /* What the driven end at the far side of the strap turns */
    private double beyond(Load walk) {
        PulleyBlockEntity o = partner();
        if (o == null) {
            return 0;
        }
        Direction f = o.facing();
        if (o.kind() == PulleyKind.TAKEOFF) {
            return walk.next(level, o.worldPosition, f.getOpposite());
        }
        double load = walk.next(level, o.worldPosition, f);
        return o.split() ? load + walk.next(level, o.worldPosition, f.getOpposite()) : load;
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != facing() || driven() && kind() != PulleyKind.TAKEOFF) {
            return 0;
        }
        double back = split() ? walk.next(level, worldPosition, face.getOpposite()) : 0;
        return driven() ? back : back + beyond(walk);
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (driveAt(face).isZero()) {
            return;
        }
        if (!driven() || kind() == PulleyKind.TAKEOFF) {
            walk.next(level, worldPosition, facing());
        }
        PulleyBlockEntity d = driven() ? partner() : null;
        if (d != null) {
            walk.next(level, d.worldPosition, d.facing());
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.storeNullable("link", BlockPos.CODEC, link);
        out.putInt("wet", wet);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        link = in.read("link", BlockPos.CODEC).orElse(null);
        wet = Math.clamp(in.getIntOr("wet", 0), 0, MAX_WET);
    }
}
