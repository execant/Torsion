/*
 * Composter: yeast rots plant and animal matter into compost, while warm
 * but not hot
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.farming;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionDataMaps;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class ComposterBlockEntity extends BlockEntity implements MachineContainer, MenuProvider, Heated {
    /** Too cool below, and the yeast dies above. */
    public static final int LEAST = 40;
    public static final int MOST = 70;
    /** A batch is done when its count passes this. */
    public static final int BATCH = 100;
    private static final int UPDATE_TICKS = 20;

    public static final int MATTER = 0;
    public static final int YEAST = 1;
    public static final int OUTPUT = 2;
    private static final int[] SLOTS = {MATTER, YEAST, OUTPUT};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int TEMPERATURE = 1;
    static final int DATA = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private int temperature;
    private int progress;
    private int age;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == PROGRESS ? progress : temperature;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public ComposterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.COMPOSTER.get(), pos, state);
    }

    /** Compost one of {@code stack} makes, or 0 if it does not rot. */
    public static int value(ItemStack stack) {
        Integer n = stack.typeHolder().getData(TorsionDataMaps.COMPOST);
        return n == null ? 0 : n;
    }

    @Override
    public int temperature() {
        return temperature;
    }

    @Override
    public void addTemperature(int degrees) {
        temperature += degrees;
        setChanged();
    }

    /* Compost the next batch makes, or 0 if it cannot make one now */
    private int making() {
        if (temperature < LEAST || temperature > MOST || !items.get(YEAST).is(TorsionItems.YEAST.get())) {
            return 0;
        }
        int n = value(items.get(MATTER));
        ItemStack held = items.get(OUTPUT);
        if (n == 0 || held.isEmpty()) {
            return n;
        }
        return held.is(TorsionItems.COMPOST.get()) && held.getCount() + n <= held.getMaxStackSize() ? n : 0;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ComposterBlockEntity be) {
        be.tick((ServerLevel) level);
    }

    /* The warmer it is within its range, the faster it rots */
    private void tick(ServerLevel level) {
        if (++age % UPDATE_TICKS == 0) {
            updateTemperature(level);
        }
        int n = making();
        if (n == 0) {
            return;
        }
        progress += 1 + (temperature - LEAST) / 4;
        if (progress < BATCH) {
            return;
        }
        progress = 0;
        items.get(MATTER).shrink(1);
        ItemStack held = items.get(OUTPUT);
        if (held.isEmpty()) {
            items.set(OUTPUT, new ItemStack(TorsionItems.COMPOST.get(), n));
        } else {
            held.grow(n);
        }
        if (level.getRandom().nextInt(Math.max(1, 75 - temperature)) == 0) {
            items.get(YEAST).shrink(1);
        }
        setChanged();
    }

    /* Toward its surroundings: cooler beside water and ice, warmer beside fire and lava */
    private void updateTemperature(ServerLevel level) {
        int ambient = Ambient.celsius(level, worldPosition);
        boolean water = false;
        boolean ice = false;
        boolean fire = false;
        boolean lava = false;
        for (Direction d : Direction.values()) {
            BlockState s = level.getBlockState(worldPosition.relative(d));
            water |= s.getFluidState().is(FluidTags.WATER);
            lava |= s.getFluidState().is(FluidTags.LAVA);
            ice |= s.is(BlockTags.ICE);
            fire |= s.is(BlockTags.FIRE);
        }
        ambient += (fire ? 50 : 0) + (lava ? 200 : 0) - (water ? 5 : 0) - (ice ? 15 : 0);
        int t = temperature;
        if (t > ambient) {
            t--;
        }
        if (t > ambient * 2) {
            t--;
        }
        if (t < ambient) {
            t++;
        }
        if (t * 2 < ambient) {
            t++;
        }
        temperature = t;
        setChanged();
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return switch (slot) {
            case MATTER -> value(stack) > 0;
            case YEAST -> stack.is(TorsionItems.YEAST.get());
            default -> false;
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == OUTPUT;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new ComposterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("temperature", temperature);
        out.putInt("progress", progress);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        temperature = in.getIntOr("temperature", 0);
        progress = Math.max(0, in.getIntOr("progress", 0));
    }
}
