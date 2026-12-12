/*
 * Light bridge: lays a deck of hard light ahead of it, a block a tick,
 * as long as its power reaches and daylight or lamplight falls on it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class LightBridgeBlockEntity extends DriveBlockEntity implements Ranged {
    /* The full span takes this; less power lays a deck as much shorter */
    static final long FULL_POWER = 33554432;
    public static final int MAX_RANGE = 128;
    /* Light on its top face it needs to work, as bright as an overcast day */
    static final int MIN_LIGHT = 13;

    /* How far the deck is laid; it grows a block a tick toward the range */
    private int extent;

    public LightBridgeBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.LIGHT_BRIDGE.get(), pos, state);
    }

    public int extent() {
        return extent;
    }

    static int range(long power) {
        return (int) Math.min(MAX_RANGE, power * MAX_RANGE / FULL_POWER);
    }

    private Direction facing() {
        return getBlockState().getValue(LightBridgeBlock.FACING);
    }

    @Override
    protected void tick(ServerLevel level) {
        Direction facing = facing();
        Drive in = DriveSource.read(level, worldPosition, facing.getOpposite());
        setInput(in);
        int range = level.getMaxLocalRawBrightness(worldPosition.above()) >= MIN_LIGHT ? range(in.power()) : 0;
        if (range < extent) {
            takeUp(level, facing, range, extent);
            extent = range;
            setChanged();
        }
        if (range == 0) {
            return;
        }
        BlockState deck = TorsionBlocks.LIGHT_DECK.get().defaultBlockState()
                .setValue(LightDeckBlock.AXIS, facing.getAxis());
        int reach = Math.min(extent + 1, range);
        for (int i = 1; i <= reach; i++) {
            BlockPos p = worldPosition.relative(facing, i);
            BlockState s = level.getBlockState(p);
            if (!s.canBeReplaced() && !s.is(TorsionBlocks.LIGHT_DECK.get())) {
                reach = i - 1;
                break;
            }
            if (s != deck) {
                level.setBlock(p, deck, Block.UPDATE_ALL);
            }
        }
        if (reach != extent) {
            extent = reach;
            setChanged();
        }
    }

    /* Decks of its own run past the range; those of a crossing bridge lie the other way */
    private void takeUp(Level level, Direction facing, int from, int to) {
        for (int i = from + 1; i <= to; i++) {
            BlockPos p = worldPosition.relative(facing, i);
            BlockState s = level.getBlockState(p);
            if (s.is(TorsionBlocks.LIGHT_DECK.get()) && s.getValue(LightDeckBlock.AXIS) == facing.getAxis()) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        takeUp(level, state.getValue(LightBridgeBlock.FACING), 0, extent);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? 1 : 0;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("extent", extent);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        extent = Math.clamp(in.getIntOr("extent", 0), 0, MAX_RANGE);
    }

    @Override
    public int range() {
        return range(input().power());
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
