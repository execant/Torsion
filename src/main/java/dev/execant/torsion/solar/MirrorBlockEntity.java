/*
 * Mirror of a solar plant: works while whole and open to the sky, and
 * turns to throw the sun's light onto the top of its tower
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.solar;

import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class MirrorBlockEntity extends BlockEntity {
    /* Fastest the pane turns, in radians a tick */
    private static final float SLEW = (float) Math.toRadians(0.5);

    private boolean broken;
    /* Top of the tower it throws light onto, from the plant's last look */
    private @Nullable BlockPos target;
    /* Client side: where the pane faces this tick and the last */
    private final Vector3f normal = new Vector3f(0, 1, 0);
    private final Vector3f previous = new Vector3f(0, 1, 0);

    public MirrorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.MIRROR.get(), pos, state);
    }

    public boolean broken() {
        return broken;
    }

    void setBroken(boolean b) {
        broken = b;
        changed();
    }

    public @Nullable BlockPos target() {
        return target;
    }

    void aim(BlockPos top) {
        if (!top.equals(target)) {
            target = top;
            changed();
        }
    }

    /* Clients draw the pane whole or cracked, and turn it toward the target */
    private void changed() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Whole and under open sky. */
    public boolean working() {
        return !broken && level != null && level.canSeeSky(worldPosition.above());
    }

    /** Where the pane faces, {@code partialTick} of the way from the last tick to this one. */
    public Vector3f normal(float partialTick) {
        return previous.lerp(normal, partialTick, new Vector3f()).normalize();
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, MirrorBlockEntity be) {
        be.previous.set(be.normal);
        Vector3f light = light(level, pos);
        if (be.broken || be.target == null || light == null) {
            return;
        }
        turn(be.normal, facing(light, pos, be.target), SLEW);
    }

    /** Unit vector to the sun, or to the moon while the sun is down; null while both are. */
    public static @Nullable Vector3f light(Level level, BlockPos pos) {
        Vector3f sun = sky(level.environmentAttributes().getValue(EnvironmentAttributes.SUN_ANGLE, pos));
        if (sun.y > 0) {
            return sun;
        }
        Vector3f moon = sky(level.environmentAttributes().getValue(EnvironmentAttributes.MOON_ANGLE, pos));
        return moon.y > 0 ? moon : null;
    }

    /* The sky turns the sun and moon about the x axis, up from the east */
    private static Vector3f sky(float degrees) {
        float a = degrees * Mth.DEG_TO_RAD;
        return new Vector3f(-Mth.sin(a), Mth.cos(a), 0);
    }

    /** The pane's normal that throws {@code light} onto {@code target}: halfway between the two. */
    public static Vector3f facing(Vector3f light, BlockPos pos, BlockPos target) {
        Vector3f n = new Vector3f(target.getX() - pos.getX(), target.getY() - pos.getY(),
                target.getZ() - pos.getZ()).normalize().add(light);
        return n.lengthSquared() < 1e-6F ? new Vector3f(0, 1, 0) : n.normalize();
    }

    /* Turns v toward goal, both unit vectors, by at most max radians */
    private static void turn(Vector3f v, Vector3f goal, float max) {
        float angle = v.angle(goal);
        if (angle <= max) {
            v.set(goal);
            return;
        }
        Vector3f axis = v.cross(goal, new Vector3f());
        if (axis.lengthSquared() < 1e-8F) {
            axis = v.cross(1, 0, 0, new Vector3f());
        }
        axis.normalize();
        v.rotateAxis(max, axis.x, axis.y, axis.z).normalize();
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putBoolean("broken", broken);
        out.storeNullable("target", BlockPos.CODEC, target);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        broken = in.getBooleanOr("broken", false);
        target = in.read("target", BlockPos.CODEC).orElse(null);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }
}
