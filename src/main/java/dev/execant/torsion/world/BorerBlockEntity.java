/*
 * Borer: cuts a tunnel face up to 7 across and 5 high, one block deeper
 * each cut, with power and torque for the hardness of what is in it.
 * Fortune and Silk Touch on it work as on a tool, Efficiency speeds its
 * cuts and Sharpness eases the torque hard blocks need.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.world;

import java.util.Set;
import java.util.function.Consumer;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Cycled;
import dev.execant.torsion.machine.MachineEnchantments;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.processing.Duration;
import dev.execant.torsion.registry.TorsionBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class BorerBlockEntity extends DriveBlockEntity implements Cycled, MenuProvider, Gauged {
    public static final int COLUMNS = 7;
    public static final int ROWS = 5;
    /* Power to cut a block, per unit of hardness */
    static final int DIG_POWER = 640;
    static final Duration DURATION = new Duration(720, 40);
    /* Through a face of nothing but air it moves on this often */
    static final int AIR_TICKS = 5;

    /* Menu buttons past the cells, and the data it shows */
    public static final int DROPS = COLUMNS * ROWS;
    public static final int RESET = DROPS + 1;
    public static final int CUT = 0;
    public static final int KEEP = 3;
    public static final int JAMMED = 4;
    public static final int POWER = 5;
    public static final int TORQUE = 9;
    public static final int DATA = 11;

    /* Cells of the face it cuts, bit COLUMNS * row + column, row 0 at the top */
    private long cut;
    private boolean drops = true;
    private int step = 1;
    private boolean jammed;
    private long power;
    private int torque;
    private int ticks;
    private final MachineEnchantments enchantments = new MachineEnchantments(Set.of(Enchantments.FORTUNE,
            Enchantments.EFFICIENCY, Enchantments.SILK_TOUCH, Enchantments.SHARPNESS));

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < KEEP) {
                return (int) (cut >>> 16 * i) & 0xFFFF;
            }
            if (i >= POWER && i < TORQUE) {
                return (int) (power >>> 16 * (i - POWER)) & 0xFFFF;
            }
            return switch (i) {
                case KEEP -> drops ? 1 : 0;
                case JAMMED -> jammed ? 1 : 0;
                case TORQUE -> torque & 0xFFFF;
                case TORQUE + 1 -> torque >>> 16;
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

    public BorerBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.BORER.get(), pos, state);
    }

    public boolean jammed() {
        return jammed;
    }

    public int step() {
        return step;
    }

    public void setCut(int column, int row, boolean on) {
        long bit = 1L << COLUMNS * row + column;
        cut = on ? cut | bit : cut & ~bit;
        setChanged();
    }

    void press(int id) {
        if (id < DROPS) {
            cut ^= 1L << id;
        } else if (id == DROPS) {
            drops = !drops;
        } else {
            step = 1;
        }
        setChanged();
    }

    private Direction facing() {
        return getBlockState().getValue(BorerBlock.FACING);
    }

    /* The face cell at column i, row j, a step ahead: columns run left to right, rows down to its own level */
    private BlockPos cell(int i, int j) {
        Direction f = facing();
        return worldPosition.relative(f, step).relative(f.getClockWise(), i - COLUMNS / 2).above(ROWS - 1 - j);
    }

    /* The whole face is cut on the first step, to give the head room */
    private boolean cuts(int i, int j) {
        return step == 1 || (cut >>> COLUMNS * j + i & 1) != 0;
    }

    /**
     * Torque to cut a block: ten times its hardness, a half less for each level of Sharpness, rounded up to
     * a power of two; with Sharpness, no more than 1024 N·m, halved for each three levels.
     */
    static int torqueFor(float hardness, int sharpness) {
        int t = (int) Math.ceil((10 - 0.5 * sharpness) * hardness);
        t = t <= 1 ? Math.max(t, 0) : Integer.highestOneBit(t - 1) << 1;
        return sharpness > 0 ? Math.min(t, 1 << Math.max(0, 10 - sharpness / 3)) : t;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (in.power() <= 0) {
            setJammed(false);
            step = 1;
            ticks = 0;
            return;
        }
        if (cut == 0) {
            return;
        }
        ticks++;
        boolean air = air(level);
        if (ticks < (air ? AIR_TICKS : (int) (DURATION.ticks(in.omega()) / enchantments.efficiency()))) {
            return;
        }
        ticks = 0;
        if (!measure(level) || in.power() < power || in.torque() < torque) {
            setJammed(true);
            return;
        }
        setJammed(false);
        dig(level);
        if (!air) {
            level.playSound(null, worldPosition, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.8F, 0.5F);
        }
        step++;
        setChanged();
    }

    @Override
    public MachineEnchantments enchantments() {
        return enchantments;
    }

    private void setJammed(boolean jam) {
        if (jammed != jam) {
            jammed = jam;
            setChanged();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    private boolean air(ServerLevel level) {
        for (int i = 0; i < COLUMNS; i++) {
            for (int j = 0; j < ROWS; j++) {
                if (cuts(i, j) && !level.getBlockState(cell(i, j)).isAir()) {
                    return false;
                }
            }
        }
        return true;
    }

    /* Power and torque the face needs; false where a cell cannot be cut at all */
    private boolean measure(ServerLevel level) {
        power = 0;
        torque = 0;
        if (!level.getWorldBorder().isWithinBounds(worldPosition.relative(facing(), step))) {
            return false;
        }
        for (int i = 0; i < COLUMNS; i++) {
            for (int j = 0; j < ROWS; j++) {
                BlockPos p = cell(i, j);
                if (!cuts(i, j) || level.isOutsideBuildHeight(p)) {
                    continue;
                }
                if (!level.isLoaded(p)) {
                    return false;
                }
                BlockState s = level.getBlockState(p);
                if (s.isAir() || s.canBeReplaced() && !s.getFluidState().isEmpty()) {
                    continue;
                }
                float hard = s.getDestroySpeed(level, p);
                if (hard < 0 || level.getBlockEntity(p) instanceof DriveBlockEntity) {
                    return false;
                }
                power += (long) (DIG_POWER * hard);
                torque += torqueFor(hard, enchantments.level(Enchantments.SHARPNESS));
            }
        }
        return true;
    }

    private void dig(ServerLevel level) {
        for (int i = 0; i < COLUMNS; i++) {
            for (int j = 0; j < ROWS; j++) {
                if (cuts(i, j) && !level.isOutsideBuildHeight(cell(i, j))) {
                    if (top(i, j)) {
                        support(level, cell(i, j).above());
                    }
                    cut(level, cell(i, j));
                }
            }
        }
    }

    /* Whether no cell above it in its column is cut, so the roof over it is left bare */
    private boolean top(int i, int j) {
        for (int k = 0; k < j; k++) {
            if (cuts(i, k)) {
                return false;
            }
        }
        return true;
    }

    /* Sand and gravel in the roof are packed hard so they do not pour into the tunnel */
    private static void support(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.is(Blocks.SAND)) {
            level.setBlockAndUpdate(p, Blocks.SANDSTONE.defaultBlockState());
        } else if (s.is(Blocks.RED_SAND)) {
            level.setBlockAndUpdate(p, Blocks.RED_SANDSTONE.defaultBlockState());
        } else if (s.is(Blocks.GRAVEL)) {
            level.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
        }
    }

    private void cut(ServerLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        if (s.isAir()) {
            return;
        }
        BlockEntity be = level.getBlockEntity(p);
        if (drops) {
            if (be instanceof Container c) {
                for (int k = 0; k < c.getContainerSize(); k++) {
                    store(level, c.removeItemNoUpdate(k));
                }
            }
            ItemStack tool = enchantments.onto(new ItemStack(getBlockState().getBlock()));
            for (ItemStack stack : Block.getDrops(s, level, p, be, null, tool)) {
                store(level, stack);
            }
        } else if (be instanceof Container c) {
            c.clearContent();
        }
        if (s.getFluidState().isEmpty()) {
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, p, Block.getId(s));
        }
        level.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
    }

    /* Into an inventory beside it, or out on top */
    private void store(ServerLevel level, ItemStack stack) {
        for (Direction d : Direction.values()) {
            if (stack.isEmpty()) {
                return;
            }
            ResourceHandler<ItemResource> h = level.getCapability(Capabilities.Item.BLOCK,
                    worldPosition.relative(d), d.getOpposite());
            if (h == null) {
                continue;
            }
            try (Transaction tx = Transaction.openRoot()) {
                int n = h.insert(ItemResource.of(stack), stack.getCount(), tx);
                tx.commit();
                stack.shrink(n);
            }
        }
        if (!stack.isEmpty()) {
            ItemEntity e = new ItemEntity(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1.125,
                    worldPosition.getZ() + 0.5, stack);
            e.setDeltaMovement(level.getRandom().nextGaussian() * 0.05, 0.2, level.getRandom().nextGaussian() * 0.05);
            level.addFreshEntity(e);
        }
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
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new BorerMenu(id, inv, data, this);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("cut", cut);
        out.putBoolean("drops", drops);
        out.putInt("step", step);
        out.putBoolean("jammed", jammed);
        out.putInt("ticks", ticks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        cut = in.getLongOr("cut", 0) & (1L << COLUMNS * ROWS) - 1;
        drops = in.getBooleanOr("drops", true);
        step = Math.max(1, in.getIntOr("step", 1));
        jammed = in.getBooleanOr("jammed", false);
        ticks = Math.max(0, in.getIntOr("ticks", 0));
    }

    @Override
    public void gauge(Consumer<Component> out) {
        if (jammed) {
            out.accept(PowerGaugeItem.line("jammed"));
        }
    }

    @Override
    public int operationTicks() {
        return (int) (DURATION.ticks(input().omega()) / enchantments.efficiency());
    }
}
