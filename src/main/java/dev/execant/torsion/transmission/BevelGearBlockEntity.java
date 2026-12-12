/*
 * Bevel gears: pass power unchanged around a corner
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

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
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;

public final class BevelGearBlockEntity extends DriveBlockEntity implements Gauged, MenuProvider {
    /** Menu data: the input and output sides, as direction ordinals. */
    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int DATA = 2;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return getBlockState().getValue(i == INPUT ? BevelGearBlock.INPUT : BevelGearBlock.FACING).ordinal();
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public BevelGearBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BEVEL_GEARS.get(), pos, state);
    }

    /** Sets the input side when {@code output} is false, else the output, as the screen picks them. */
    void choose(Direction side, boolean output) {
        BlockState state = getBlockState();
        BlockState next = output ? BevelGearBlock.withOutput(state, side) : BevelGearBlock.withInput(state, side);
        if (next != state) {
            level.setBlockAndUpdate(worldPosition, next);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new BevelGearMenu(id, this, data);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, getBlockState().getValue(BevelGearBlock.INPUT));
        setInput(in);
        setOutput(in);
    }

    @Override
    public double load(Direction face, Load walk) {
        BlockState state = getBlockState();
        return face == state.getValue(BevelGearBlock.INPUT)
                ? walk.next(level, worldPosition, state.getValue(BevelGearBlock.FACING)) : 0;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        BlockState state = getBlockState();
        if (face == state.getValue(BevelGearBlock.FACING)) {
            walk.next(level, worldPosition, state.getValue(BevelGearBlock.INPUT));
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == getBlockState().getValue(BevelGearBlock.FACING) ? output() : Drive.NONE;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        Direction side = getBlockState().getValue(BevelGearBlock.FACING);
        out.accept(PowerGaugeItem.line("output_side", PowerGaugeItem.side(side)));
    }
}
