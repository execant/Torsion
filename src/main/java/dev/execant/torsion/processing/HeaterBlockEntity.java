/*
 * Heater: burns fuel up to a set temperature and passes the heat to the
 * machine above it; its shaft only runs the bellows
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.machine.Overheat;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;

public final class HeaterBlockEntity extends DriveBlockEntity
        implements Cycled, MachineContainer, MenuProvider, Heated {
    static final int MIN_TORQUE = 16;
    static final long MIN_POWER = 8192;
    static final Duration DURATION = new Duration(200, 10);
    /** It bursts past this. */
    public static final int MAX_TEMPERATURE = 2000;
    /* Hot enough to set alight what stands on it */
    private static final int IGNITES = 240;
    /* A fuel's heat is its burn time over this */
    private static final int BURN_PER_DEGREE = 25;
    private static final int UPDATE_TICKS = 20;

    public static final int SLOTS = 18;
    private static final int[] ALL = new int[SLOTS];

    static {
        for (int i = 0; i < SLOTS; i++) {
            ALL[i] = i;
        }
    }

    /* Menu data */
    public static final int TEMPERATURE = 0;
    public static final int TARGET = 1;
    static final int DATA = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private int temperature;
    private int target;
    private int ticks;
    private int age;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == TEMPERATURE ? temperature : target;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public HeaterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.HEATER.get(), pos, state);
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

    public int target() {
        return target;
    }

    public void setTarget(int t) {
        target = Math.clamp(t, 0, MAX_TEMPERATURE);
        setChanged();
    }

    /** Degrees one of {@code stack} adds, or 0 if it does not burn. */
    private int heat(ItemStack stack) {
        return level == null ? 0 : stack.getBurnTime(null, level.fuelValues()) / BURN_PER_DEGREE;
    }

    /** How much of a gap {@code gap} degrees wide the machine above closes each tick. */
    static int passed(int gap) {
        if (gap > 100) {
            return gap / 16;
        }
        if (gap > 16) {
            return gap / 8;
        }
        return gap > 8 ? gap / 4 : gap;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        if (++age % UPDATE_TICKS == 0) {
            int ambient = Ambient.celsius(level, worldPosition);
            if (temperature > ambient) {
                temperature -= Math.max((temperature - ambient) / 200, 1);
            } else if (temperature < ambient) {
                temperature += Math.max((ambient - temperature) / 40, 1);
            }
            setChanged();
        }
        if (in.torque() < MIN_TORQUE || in.power() < MIN_POWER) {
            return;
        }
        if (++ticks >= DURATION.ticks(in.omega())) {
            ticks = 0;
            burn(level);
            if (isRemoved()) {
                return;
            }
        }
        if (level.getBlockEntity(worldPosition.above()) instanceof Heated machine && machine.frictionShare() > 0) {
            int gap = temperature - machine.temperature();
            if (gap > 0) {
                machine.addTemperature(passed(gap));
            }
        }
        if (temperature >= IGNITES) {
            for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class,
                    new AABB(worldPosition).expandTowards(0, 1, 0))) {
                e.igniteForSeconds(temperature / 50F);
            }
        }
    }

    /* The hottest fuel that does not overshoot the target, half again its heat */
    private void burn(ServerLevel level) {
        int gap = target - temperature;
        if (gap <= 0) {
            return;
        }
        int best = -1;
        int heat = -1;
        for (int i = 0; i < SLOTS; i++) {
            int h = heat(items.get(i));
            if (h > 0 && h <= gap && h > heat) {
                heat = h;
                best = i;
            }
        }
        if (best < 0) {
            return;
        }
        ItemStack fuel = items.get(best);
        ItemStackTemplate remainder = fuel.getCraftingRemainder();
        fuel.shrink(1);
        if (remainder != null) {
            if (fuel.isEmpty()) {
                items.set(best, remainder.create());
            } else {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(),
                        remainder.create());
            }
        }
        temperature += (int) (heat * 1.5);
        if (temperature > MAX_TEMPERATURE) {
            Overheat.blowUp(level, worldPosition, 1.2F, true, 17);
            if (!isRemoved()) {
                level.setBlockAndUpdate(worldPosition, Blocks.LAVA.defaultBlockState());
            }
            return;
        }
        setChanged();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public NonNullList<ItemStack> items() {
        return items;
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return heat(stack) > 0;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return false;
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
        return new HeaterMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("temperature", temperature);
        out.putInt("target", target);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        temperature = in.getIntOr("temperature", 0);
        target = Math.clamp(in.getIntOr("target", 0), 0, MAX_TEMPERATURE);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
    }
}
