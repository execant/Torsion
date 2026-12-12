/*
 * Block entity that carries power and keeps clients in step with it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.power;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.MachineEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Holds what a block receives and what it offers. Only angular speed is
 * visible to clients, so a packet goes out only when an omega changes.
 */
public abstract class DriveBlockEntity extends BlockEntity implements DriveSource {
    public final Spin inputSpin = new Spin();
    public final Spin outputSpin = new Spin();
    private Drive input = Drive.NONE;
    private Drive output = Drive.NONE;
    /* Faces read for power this second, and those read the last, which clients are told, as direction bits */
    private int reading;
    private int reads;

    protected DriveBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Recompute input and output from the neighbours, once per server tick. */
    protected abstract void tick(ServerLevel level);

    protected void animate() {
        inputSpin.advance(input.omega());
        outputSpin.advance(output.omega());
    }

    public Drive input() {
        return input;
    }

    public Drive output() {
        return output;
    }

    /**
     * Torque this block needs on its {@code face} to keep turning what it
     * drives. Machines answer with their minimum; transmission blocks pass
     * the walk on through their gearing; blocks that do not read power from
     * {@code face} answer 0.
     */
    public double load(Direction face, Load walk) {
        return 0;
    }

    /** The least input it works on, for the power gauge. */
    public Floor floor() {
        return Floor.NONE;
    }

    /**
     * Adds to {@code walk} whatever feeds this block's output on {@code face}:
     * engines add themselves, transmission blocks follow their inputs.
     * Blocks that offer nothing on {@code face} add nothing.
     */
    public void sources(Direction face, Sources walk) {
    }

    void read(Direction side) {
        reading |= 1 << side.ordinal();
    }

    /** Whether it read power from its {@code face} over the last second. */
    public boolean reads(Direction face) {
        return (reads >> face.ordinal() & 1) != 0;
    }

    protected void setInput(Drive next) {
        Drive prev = input;
        input = next;
        changed(prev, next);
    }

    protected void setOutput(Drive next) {
        Drive prev = output;
        output = next;
        changed(prev, next);
    }

    protected void changed(Drive prev, Drive next) {
        if (prev.equals(next)) {
            return;
        }
        setChanged();
        if (prev.omega() != next.omega()) {
            sync();
        }
    }

    protected void sync() {
        BlockState state = getBlockState();
        level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_CLIENTS);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DriveBlockEntity be) {
        be.tick((ServerLevel) level);
        if (level.getGameTime() % 20 == 0) {
            if (be.reading != be.reads) {
                be.reads = be.reading;
                be.sync();
            }
            be.reading = 0;
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, DriveBlockEntity be) {
        be.animate();
    }

    protected static void saveDrive(ValueOutput out, String name, Drive d) {
        out.putIntArray(name, new int[] {d.torque(), d.omega()});
    }

    protected static Drive loadDrive(ValueInput in, String name) {
        return in.getIntArray(name)
                .filter(a -> a.length == 2)
                .map(a -> new Drive(a[0], a[1]))
                .orElse(Drive.NONE);
    }

    /** What it takes from enchanted books, if it takes any; kept with it and on its item. */
    public @Nullable MachineEnchantments enchantments() {
        return null;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        saveDrive(out, "input", input);
        saveDrive(out, "output", output);
        if (enchantments() != null) {
            enchantments().save(out);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        input = loadDrive(in, "input");
        output = loadDrive(in, "output");
        reads = in.getByteOr("reads", (byte) 0);
        if (enchantments() != null) {
            enchantments().load(in);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        if (enchantments() != null) {
            enchantments().apply(components);
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (enchantments() != null) {
            enchantments().collect(components);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard(MachineEnchantments.KEY);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.putByte("reads", (byte) reads);
        return tag;
    }
}
