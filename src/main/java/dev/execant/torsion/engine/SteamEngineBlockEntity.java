/*
 * Steam engine: boils water over a fire or lava, faster the hotter it
 * runs, and bursts if it climbs past 150 degrees
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Overheat;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.piping.Tank;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class SteamEngineBlockEntity extends EngineBlockEntity {
    public static final int CAPACITY = 60_000;
    public static final int MAX_TEMPERATURE = 150;
    static final int BOILING = 100;
    /* Dry and hot this long, fresh water flashes to steam and bursts the boiler */
    private static final int DRY_LIMIT = 900;

    private final SimpleContainer slot = new SimpleContainer(1) {
        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean canPlaceItem(int i, ItemStack stack) {
            return EngineMenu.fits(EngineType.STEAM, i, stack);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            SteamEngineBlockEntity.this.setChanged();
        }
    };
    private int water;
    private final IntTank waterTank = new IntTank(() -> Fluids.WATER, () -> CAPACITY, () -> water, n -> water = n,
            this::setChanged);
    private int dry;

    public SteamEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.STEAM_ENGINE.get(), pos, state);
    }

    @Override
    public Container items() {
        return slot;
    }

    /* Water comes in at the back */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == facing().getOpposite() ? waterTank : null;
    }

    @Override
    public int water() {
        return water;
    }

    @Override
    public int signal() {
        return (int) (15L * water / CAPACITY);
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        return temperature >= BOILING && water > 0;
    }

    /** Water boiled off per burn at temperature {@code t}, four times as much over lava. */
    static int boiled(int t, boolean lava) {
        int amount = t >= 130 ? 75 : t >= 125 ? 60 : t >= 120 ? 50 : t >= 110 ? 25 : 10;
        return lava ? 4 * amount : amount;
    }

    private boolean overLava(Level level) {
        return level.getFluidState(worldPosition.below()).is(FluidTags.LAVA);
    }

    private boolean overFire(Level level) {
        return level.getBlockState(worldPosition.below()).is(BlockTags.FIRE);
    }

    @Override
    protected void burn(ServerLevel level) {
        if (water > 0 && temperature >= BOILING) {
            water = Math.max(0, water - boiled(temperature, overLava(level)));
        }
    }

    /* Warms toward the fire, twice as fast in the nether, or the lava below, and loses heat to the air */
    @Override
    protected void heat(ServerLevel level, int ambient) {
        temperature = Math.max(temperature, ambient);
        boolean fire = overFire(level);
        boolean lava = overLava(level);
        if (fire) {
            temperature += Ambient.scorching(level, worldPosition) ? 2 : 1;
        }
        if (lava) {
            temperature += 2;
        }
        if (fire && ambient < 0) {
            ambient += 30;
        }
        if (temperature < ambient) {
            temperature += Math.max((ambient - temperature) / 40, 1);
        }
        if (!fire && !lava && temperature > ambient) {
            temperature--;
        }
        if (temperature > ambient) {
            temperature -= (temperature - ambient) / 96;
        }
        if (temperature > MAX_TEMPERATURE) {
            overheat(level);
        }
    }

    /* Dry, the boiler melts down; with water in it, it bursts */
    private void overheat(ServerLevel level) {
        if (water == 0) {
            level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 2.0F, 1.0F);
            return;
        }
        Overheat.blowUp(level, worldPosition, 2.0F, false, 17);
    }

    @Override
    protected void refuel(ServerLevel level) {
        if (slot.getItem(0).is(Items.WATER_BUCKET) && water + Tank.BUCKET <= CAPACITY) {
            water += Tank.BUCKET;
            slot.setItem(0, new ItemStack(Items.BUCKET));
        }
        if (water == 0 && temperature >= BOILING) {
            dry++;
            return;
        }
        boolean flash = dry > DRY_LIMIT && water > 0;
        dry = 0;
        if (flash) {
            Overheat.blowUp(level, worldPosition, 6.0F, false, 0);
        }
    }

    @Override
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        int added = Tank.pour(stack, Items.WATER_BUCKET, water, CAPACITY);
        if (added == 0) {
            return false;
        }
        water += added;
        Tank.swap(player, hand, stack, Items.BUCKET);
        setChanged();
        return true;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("water", water);
        out.putInt("dry", dry);
        ContainerHelper.saveAllItems(out, slot.getItems());
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        water = Math.clamp(in.getIntOr("water", 0), 0, CAPACITY);
        dry = Math.max(0, in.getIntOr("dry", 0));
        NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(in, items);
        slot.setItem(0, items.get(0));
    }
}
