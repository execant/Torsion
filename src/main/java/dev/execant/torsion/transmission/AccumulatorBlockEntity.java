/*
 * Spring accumulator: stores the power it is fed, if fed hard enough, and
 * gives it back at a set torque and speed while powered by redstone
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
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Energy is kept as the sum of the power fed in each tick, twenty to the
 * joule, as the charging rules are written in those units.
 */
public final class AccumulatorBlockEntity extends DriveBlockEntity implements MenuProvider, Gauged {
    private static final int HUM_TICKS = 26;

    /* Menu data: [energy (4 shorts), min torque, min power, torque cap, release torque, release speed,
     * emission cap], each int as two shorts */
    static final int ENERGY = 0;
    static final int MIN_TORQUE = 4;
    static final int MIN_POWER = 6;
    static final int TORQUE_CAP = 8;
    static final int RELEASE_TORQUE = 10;
    static final int RELEASE_SPEED = 12;
    static final int EMISSION_CAP = 14;
    static final int DATA = 16;

    private long energy;
    private int releaseTorque;
    private int releaseSpeed;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            if (i < MIN_TORQUE) {
                return (int) (energy >>> 16 * i) & 0xFFFF;
            }
            int v = switch (i & ~1) {
                case MIN_TORQUE -> chargingTorque(energy, bedrock());
                case MIN_POWER -> (int) Math.min(chargingPower(energy), Integer.MAX_VALUE);
                case TORQUE_CAP -> torqueCap(energy);
                case RELEASE_TORQUE -> releaseTorque;
                case RELEASE_SPEED -> releaseSpeed;
                case EMISSION_CAP -> emissionCap(bedrock());
                default -> 0;
            };
            return i % 2 == 0 ? v & 0xFFFF : v >>> 16;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return DATA;
        }
    };

    public AccumulatorBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.ACCUMULATOR.get(), pos, state);
    }

    public Direction facing() {
        return getBlockState().getValue(AccumulatorBlock.FACING);
    }

    public boolean bedrock() {
        return getBlockState().is(TorsionBlocks.BEDROCK_ACCUMULATOR.get());
    }

    public long energy() {
        return energy;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        out.accept(PowerGaugeItem.line("stored", energy, capacity(bedrock())));
    }

    /** Largest energy, in joules, before the spring gives way. */
    public static long capacity(boolean bedrock) {
        return bedrock ? 240_000_000_000_000L : 720_000_000L;
    }

    /** Most torque or speed it lets out. */
    public static int emissionCap(boolean bedrock) {
        return bedrock ? 4096 : 1024;
    }

    static long ceil2(long x) {
        return x <= 1 ? 1 : Long.highestOneBit(x - 1) << 1;
    }

    /* The next power of two, or one and a half times one, at or above x */
    static int ceilPseudo2(int x) {
        if (x <= 2) {
            return Math.max(1, x);
        }
        int p = Integer.highestOneBit(x);
        if (x == p) {
            return x;
        }
        return x <= p + p / 2 ? p + p / 2 : p * 2;
    }

    private static int log2(long x) {
        return 63 - Long.numberOfLeadingZeros(x);
    }

    /** Least power that still winds the spring. */
    static long chargingPower(long energy) {
        if (energy < 20) {
            return 1;
        }
        long l = log2(energy / 20);
        return ceil2(l * l * l * l);
    }

    /** Least torque that still winds the spring; bedrock springs need at least 16 N·m. */
    static int chargingTorque(long energy, boolean bedrock) {
        int base = 1;
        if (energy >= 20) {
            long l = log2(energy / 20);
            base = (int) (ceil2(l * l * l) / 2);
        }
        if (bedrock) {
            int b = 16;
            if (energy >= 80) {
                long l = log2(energy / 80);
                b = (int) (16 * ceil2(l * l * l) / 2);
            }
            base = Math.max(base, b);
        }
        return Math.max(base, bedrock ? 16 : 1);
    }

    /** Most torque a spring with {@code energy} can give: √(joules)/4, rounded up. */
    static int torqueCap(long energy) {
        return ceilPseudo2((int) Math.ceil(Math.sqrt(energy / 20.0) / 4));
    }

    public void setRelease(int torque, int speed) {
        releaseTorque = Math.clamp(torque, 0, emissionCap(bedrock()));
        releaseSpeed = Math.clamp(speed, 0, emissionCap(bedrock()));
        setChanged();
    }

    public int releaseTorque() {
        return releaseTorque;
    }

    public int releaseSpeed() {
        return releaseSpeed;
    }

    public int signal() {
        return (int) Math.min(15, 15 * (energy / 20) / capacity(bedrock()));
    }

    private void setEnergy(long e) {
        int before = signal();
        energy = e;
        setChanged();
        if (signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        setInput(in);
        if (energy / 20 >= capacity(bedrock())) {
            overcharge(level);
            return;
        }
        if (!level.hasNeighborSignal(worldPosition)) {
            setOutput(Drive.NONE);
            long p = (long) in.torque() * in.omega();
            if (p > 0 && in.torque() >= chargingTorque(energy, bedrock()) && p >= chargingPower(energy)) {
                setEnergy(energy + p);
            }
            return;
        }
        int torque = Math.min(releaseTorque, torqueCap(energy));
        if (energy <= 0 || torque <= 0 || releaseSpeed <= 0) {
            setOutput(Drive.NONE);
            return;
        }
        setOutput(new Drive(torque, releaseSpeed));
        setEnergy(Math.max(0, energy - (long) torque * releaseSpeed));
        if (level.getGameTime() % HUM_TICKS == 0) {
            level.playSound(null, worldPosition, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), SoundSource.BLOCKS,
                    0.5F, 0.6F);
        }
    }

    /* The spring lets go all at once */
    private void overcharge(ServerLevel level) {
        boolean bedrock = bedrock();
        int n = bedrock ? 24 : 3;
        int r = bedrock ? 9 : 1;
        level.setBlockAndUpdate(worldPosition, Blocks.AIR.defaultBlockState());
        RandomSource rand = level.getRandom();
        for (int i = 0; i < n; i++) {
            level.explode(null, worldPosition.getX() + rand.nextInt(2 * r + 1) - r,
                    worldPosition.getY() + rand.nextInt(2 * r + 1) - r,
                    worldPosition.getZ() + rand.nextInt(2 * r + 1) - r, 8.0F, Level.ExplosionInteraction.BLOCK);
        }
        level.explode(null, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), bedrock ? 12.0F : 8.0F,
                Level.ExplosionInteraction.BLOCK);
    }

    /* A spring is a source of its own; it reads nothing back through its output */
    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing() && !output().isZero()) {
            walk.engine(worldPosition);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new AccumulatorMenu(id, this, data);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        energy = Math.max(0, components.getOrDefault(TorsionComponents.STORED_ENERGY, 0L));
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (energy > 0) {
            components.set(TorsionComponents.STORED_ENERGY, energy);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("energy");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putLong("energy", energy);
        out.putInt("release_torque", releaseTorque);
        out.putInt("release_speed", releaseSpeed);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        energy = Math.max(0, in.getLongOr("energy", 0L));
        releaseTorque = Math.max(0, in.getIntOr("release_torque", 0));
        releaseSpeed = Math.max(0, in.getIntOr("release_speed", 0));
    }
}
