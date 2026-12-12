/*
 * Refrigerator: a compressor driven hard enough chills ice down into
 * liquid nitrogen, leaving dry ice now and then
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineContainer;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class RefrigeratorBlockEntity extends DriveBlockEntity implements Cycled, MachineContainer, MenuProvider,
        FluidPort {
    static final int MIN_TORQUE = 2048;
    static final long MIN_POWER = 32768;
    static final Duration DURATION = new Duration(1000, 80);
    public static final int CAPACITY = 12000;
    private static final int MOST_PER_ICE = 2000;

    public static final int ICE = 0;
    public static final int DRY_ICE = 1;
    private static final int[] SLOTS = {ICE, DRY_ICE};

    /* Menu data */
    public static final int PROGRESS = 0;
    public static final int NEEDED = 1;
    public static final int NITROGEN = 2;
    static final int DATA = 3;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS.length, ItemStack.EMPTY);
    private int ticks;
    private int nitrogen;
    private final IntTank tank = IntTank.output(TorsionFluids.LIQUID_NITROGEN.source(), () -> CAPACITY,
            () -> nitrogen, n -> nitrogen = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case PROGRESS -> ticks;
                case NEEDED -> DURATION.ticks(input().omega());
                case NITROGEN -> nitrogen;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public RefrigeratorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.REFRIGERATOR.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(RefrigeratorBlock.FACING);
    }

    public int nitrogen() {
        return nitrogen;
    }

    /** Liquid nitrogen a block of ice makes at {@code torque}: the square of its multiple of the least. */
    public static int perIce(double torque) {
        int over = (int) (torque / MIN_TORQUE);
        return Math.min(MOST_PER_ICE, 100 * over * over);
    }

    /* Dry ice from a cycle: one time in four, a piece, two or, rarely, four */
    static int dryIce(RandomSource rand) {
        if (rand.nextInt(4) != 0) {
            return 0;
        }
        if (rand.nextInt(20) == 0) {
            return 4;
        }
        return rand.nextInt(4) == 0 ? 2 : 1;
    }

    private boolean canCool(Drive in) {
        ItemStack dry = items.get(DRY_ICE);
        return in.torque() >= MIN_TORQUE && in.power() >= MIN_POWER && items.get(ICE).is(Items.ICE)
                && nitrogen + perIce(in.torque()) <= CAPACITY && dry.getCount() < dry.getMaxStackSize();
    }

    /* Liquid nitrogen leaves by pipe at any side but the shaft's */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side == facing() ? null : tank;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing());
        setInput(in);
        int n = DURATION.operations(in.omega());
        for (int i = 0; i < n; i++) {
            if (!canCool(in)) {
                ticks = 0;
                return;
            }
            if (n == 1 && ++ticks < DURATION.ticks(in.omega())) {
                return;
            }
            ticks = 0;
            cool(level, in);
        }
    }

    private void cool(ServerLevel level, Drive in) {
        items.get(ICE).shrink(1);
        nitrogen += perIce(in.torque());
        ItemStack dry = items.get(DRY_ICE);
        int room = TorsionItems.DRY_ICE.get().getDefaultMaxStackSize() - dry.getCount();
        int pieces = Math.min(dryIce(level.getRandom()), room);
        if (pieces > 0 && dry.isEmpty()) {
            items.set(DRY_ICE, new ItemStack(TorsionItems.DRY_ICE.get(), pieces));
        } else if (pieces > 0) {
            dry.grow(pieces);
        }
        setChanged();
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing() ? MIN_TORQUE : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public int operationTicks() {
        return DURATION.ticks(input().omega());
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
        return slot == ICE && stack.is(Items.ICE);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return slot == DRY_ICE;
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
        return new RefrigeratorMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        ContainerHelper.saveAllItems(out, items);
        out.putInt("ticks", ticks);
        out.putInt("nitrogen", nitrogen);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        items.clear();
        ContainerHelper.loadAllItems(in, items);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
        nitrogen = Math.clamp(in.getIntOr("nitrogen", 0), 0, CAPACITY);
    }
}
