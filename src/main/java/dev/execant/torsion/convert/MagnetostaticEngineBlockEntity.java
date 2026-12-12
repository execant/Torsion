/*
 * Magnetostatic engine: turns Forge Energy taken in at its back into shaft
 * power at a speed picked on its screen, heating as it runs unless liquid
 * nitrogen cools it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.convert;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.engine.EngineSound;
import dev.execant.torsion.engine.IntegratedGearboxItem;
import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Overheat;
import dev.execant.torsion.machine.Strikeable;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.processing.MagnetizerBlockEntity;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import dev.execant.torsion.registry.TorsionSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Unit;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

public final class MagnetostaticEngineBlockEntity extends DriveBlockEntity implements MenuProvider, FluidPort,
        Upgradeable, Strikeable, Gauged {
    public static final int TIERS = 6;
    /** Watts one Forge Energy a tick stands for, into and out of shaft power. */
    public static final int WATTS_PER_FE = 100;
    public static final int MAX_TEMPERATURE = 500;
    public static final int COOLANT_CAPACITY = 24000;
    /* Smallest transfer it takes, by tier */
    private static final int[] MIN_CURRENT = {1, 3, 24, 187, 1491, 11925};
    /* The second tier's upgrade needs this charge from the magnetizer, in µT */
    private static final int TIER_2_MAGNETIZATION = 720;
    /* Coolant held at or above this cools it well */
    private static final int COOLED = 50;
    /* Cooled, it reckons its surroundings at this */
    private static final int COOLANT_AMBIENT = 25;
    private static final int HEAT_TICKS = 20;
    private static final int SOUND_TICKS = 85;
    private static final int SPARKS = 16;
    /* Not yet taken from the surroundings */
    private static final int UNSET = Integer.MIN_VALUE;

    /* Menu data; energy goes in two halves to fit the 16 bits a data slot carries, coolant in tens of mB */
    static final int ENERGY_LOW = 0;
    static final int ENERGY_HIGH = 1;
    static final int TIER = 2;
    static final int SPEED = 3;
    static final int COOLANT = 4;
    static final int TEMPERATURE = 5;
    static final int MODE = 6;
    static final int EFFICIENT = 7;
    static final int GEAR = 8;
    static final int DATA = 9;

    /** When redstone lets it run. */
    public enum Mode {
        ALWAYS, UNPOWERED, POWERED;

        Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private int tier;
    private boolean efficient;
    private int energy;
    /* Top speed is 2^speed rad/s; -1 for stopped */
    private int speed = -1;
    private Mode mode = Mode.ALWAYS;
    private int coolant;
    private int temperature = UNSET;
    /* Integrated gearbox: above 0 it multiplies torque and divides speed, below 0 the other way */
    private int gear;
    private boolean struck;
    private int heatTimer;
    private int sinceSound = SOUND_TICKS;

    private final Intake intake = new Intake();
    private final IntTank tank = new IntTank(TorsionFluids.LIQUID_NITROGEN.source(), () -> COOLANT_CAPACITY,
            () -> coolant, n -> coolant = n, this::setChanged);

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case ENERGY_LOW -> energy & 0xFFFF;
                case ENERGY_HIGH -> energy >>> 16;
                case TIER -> tier;
                case SPEED -> speed;
                case COOLANT -> coolant / 10;
                case TEMPERATURE -> temperature();
                case MODE -> mode.ordinal();
                case EFFICIENT -> efficient ? 1 : 0;
                case GEAR -> gear;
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

    public MagnetostaticEngineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.MAGNETOSTATIC_ENGINE.get(), pos, state);
    }

    /** Rated torque at {@code tier}, before any integrated gearbox. */
    public static int torque(int tier) {
        return 8 << 2 * tier;
    }

    /** Highest speed setting at {@code tier}: top speed 2^n rad/s. */
    public static int maxSpeed(int tier) {
        return 8 + tier;
    }

    /** Share of the energy taken in that comes out as shaft power. */
    public static double efficiency(int tier, boolean efficient) {
        return efficient ? 1 - Math.pow(tier, 1.4) * 0.04 : 0.9 - tier * 0.08;
    }

    public static int capacity(int tier) {
        return 1 + MIN_CURRENT[tier] * 200;
    }

    /** Top speed with speed setting {@code speed} through integrated gearbox {@code gear}. */
    public static int topSpeed(int speed, int gear) {
        return speed < 0 ? 0 : IntegratedGearboxItem.speed(gear, 1 << speed);
    }

    /** Energy a tick it draws giving {@code watts}. */
    public static int draw(long watts, int tier, boolean efficient) {
        return (int) Math.ceil((int) (watts / WATTS_PER_FE) / efficiency(tier, efficient));
    }

    public Direction facing() {
        return getBlockState().getValue(MagnetostaticEngineBlock.FACING);
    }

    public int tier() {
        return tier;
    }

    public int energy() {
        return energy;
    }

    public int coolant() {
        return coolant;
    }

    public int temperature() {
        return temperature == UNSET ? 0 : temperature;
    }

    public boolean struck() {
        return struck;
    }

    /** Where Forge Energy goes in: the back only. */
    public @Nullable EnergyHandler energy(@Nullable Direction side) {
        return side == null || side == facing().getOpposite() ? intake : null;
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return tank;
    }

    @Override
    public void strike() {
        struck = true;
        setChanged();
    }

    public void faster() {
        int top = maxSpeed(tier);
        if (speed >= top) {
            return;
        }
        speed++;
        while (speed < top && topSpeed(speed, gear) == 0) {
            speed++;
        }
        setChanged();
    }

    public void slower() {
        if (speed >= 0) {
            speed--;
            setChanged();
        }
    }

    public void nextMode() {
        mode = mode.next();
        setChanged();
    }

    private boolean emitting(ServerLevel level) {
        return switch (mode) {
            case ALWAYS -> true;
            case UNPOWERED -> !level.hasNeighborSignal(worldPosition);
            case POWERED -> level.hasNeighborSignal(worldPosition);
        };
    }

    /* What it draws this tick, giving its top speed while it turns at all */
    private int draw(boolean emitting, int omega) {
        if (!emitting || omega == 0) {
            return 0;
        }
        long watts = (long) topSpeed(speed, gear) * IntegratedGearboxItem.torque(gear, torque(tier));
        return draw(watts, tier, efficient);
    }

    @Override
    protected void tick(ServerLevel level) {
        if (temperature == UNSET) {
            temperature = Ambient.celsius(level, worldPosition);
        }
        if (++heatTimer >= HEAT_TICKS) {
            heatTimer = 0;
            heat(level);
            if (isRemoved()) {
                return;
            }
        }
        if (struck) {
            setOutput(Drive.NONE);
            if (level.getRandom().nextInt(SPARKS) == 0) {
                Vec3 c = Vec3.atCenterOf(worldPosition);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 4, 0.4, 0.4, 0.4, 0.1);
            }
            return;
        }
        boolean emitting = emitting(level);
        int max = emitting ? topSpeed(speed, gear) : 0;
        int omega = output().omega();
        float spinning = 1;
        if (omega <= max && energy > draw(emitting, omega)) {
            if (omega < max) {
                spinning = 1.5F;
            }
            omega = Math.min(max, omega + EngineType.spinUpStep(max));
        } else {
            omega = EngineType.spinDown(omega);
        }
        int torque = IntegratedGearboxItem.torque(gear, torque(tier));
        setOutput(omega > 0 && torque > 0 ? new Drive(torque, omega) : Drive.NONE);
        if (output().isZero()) {
            sinceSound = SOUND_TICKS;
        } else {
            energy = Math.max(0, (int) (energy - draw(emitting, omega) * spinning));
            sound(level);
        }
        setChanged();
    }

    private void sound(ServerLevel level) {
        if (++sinceSound < SOUND_TICKS) {
            return;
        }
        sinceSound = 0;
        float volume = EngineSound.muffled(level, worldPosition, facing()) ? 0.1F : 0.5F;
        level.playSound(null, worldPosition, TorsionSounds.MAGNETOSTATIC_ENGINE.get(), SoundSource.BLOCKS, volume,
                1);
    }

    /* Once a second: runs hotter with the square root of its power, and coolant carries the heat off */
    private void heat(ServerLevel level) {
        int ambient = coolant == 0 ? Ambient.celsius(level, worldPosition) : COOLANT_AMBIENT;
        long power = output().power();
        if (power > 0) {
            double k = coolant >= COOLED ? 0.00275 : 0.14;
            temperature += (int) (k * Math.sqrt(power) + Math.log(tier + 1) / Math.log(2));
            if (temperature > ambient && coolant > 0) {
                coolant = Math.max(0, coolant - Math.max(2, 50 * temperature / MAX_TEMPERATURE));
            }
        }
        temperature -= (temperature - ambient) / 16;
        if (temperature > ambient && temperature - ambient <= 16) {
            temperature--;
        }
        if (temperature > MAX_TEMPERATURE) {
            Overheat.blowUp(level, worldPosition, 3, true, 0);
            return;
        }
        temperature = Math.max(temperature, ambient);
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing()) {
            walk.engine(worldPosition);
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        long watts = output().power();
        out.accept(PowerGaugeItem.line("consuming", watts == 0 ? 0 : draw(watts, tier, efficient)));
        IntegratedGearboxItem.gauge(gear, out);
    }

    /** The tier {@code stack} upgrades it to, 1 to 5, or 0 if it is no tier upgrade. */
    public static int upgradeTier(ItemStack stack) {
        for (int t = 1; t < TIERS; t++) {
            if (stack.is(TorsionItems.magnetostaticUpgrade(t))) {
                return t;
            }
        }
        return 0;
    }

    /*
     * Tiers go up one at a time, the second only on an upgrade magnetized
     * to 720 µT; the efficiency upgrade goes on once. An integrated gearbox
     * goes in full, while it is stopped and has none.
     */
    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (upgrade.is(TorsionItems.EFFICIENCY_UPGRADE)) {
            if (efficient) {
                return false;
            }
            efficient = true;
            setChanged();
            return true;
        }
        int t = upgradeTier(upgrade);
        if (t > 0) {
            if (t != tier + 1 || t == 2 && MagnetizerBlockEntity.magnetization(upgrade) < TIER_2_MAGNETIZATION) {
                return false;
            }
            tier = t;
            setChanged();
            return true;
        }
        int g = IntegratedGearboxItem.gear(upgrade);
        if (gear != 0 || g == 0 || !output().isZero()) {
            return false;
        }
        gear = g;
        setChanged();
        return true;
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (gear != 0) {
            Upgradeable.drop(level, pos, TorsionItems.integratedGearbox(Math.abs(gear)));
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new MagnetostaticEngineMenu(id, this, data);
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        tier = components.getOrDefault(TorsionComponents.CONVERTER_TIER, 0);
        efficient = components.get(TorsionComponents.EFFICIENCY_BOOST) != null;
        energy = Math.min(capacity(tier), components.getOrDefault(TorsionComponents.STORED_FE, 0));
        SimpleFluidContent held = components.getOrDefault(TorsionComponents.STORED_FLUID, SimpleFluidContent.EMPTY);
        coolant = !held.isEmpty() && held.getFluid().isSame(TorsionFluids.LIQUID_NITROGEN.source().get())
                ? Math.min(COOLANT_CAPACITY, held.getAmount()) : 0;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (tier > 0) {
            components.set(TorsionComponents.CONVERTER_TIER, tier);
        }
        if (efficient) {
            components.set(TorsionComponents.EFFICIENCY_BOOST, Unit.INSTANCE);
        }
        if (energy > 0) {
            components.set(TorsionComponents.STORED_FE, energy);
        }
        if (coolant > 0) {
            components.set(TorsionComponents.STORED_FLUID, SimpleFluidContent.copyOf(
                    new FluidStack(TorsionFluids.LIQUID_NITROGEN.source().get(), coolant)));
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("tier");
        out.discard("efficient");
        out.discard("energy");
        out.discard("coolant");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("tier", tier);
        out.putBoolean("efficient", efficient);
        out.putInt("energy", energy);
        out.putInt("speed", speed);
        out.putInt("mode", mode.ordinal());
        out.putInt("coolant", coolant);
        if (temperature != UNSET) {
            out.putInt("temperature", temperature);
        }
        out.putInt("gear", gear);
        if (struck) {
            out.putBoolean("struck", true);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        tier = Math.clamp(in.getIntOr("tier", 0), 0, TIERS - 1);
        efficient = in.getBooleanOr("efficient", false);
        energy = Math.clamp(in.getIntOr("energy", 0), 0, capacity(tier));
        speed = Math.clamp(in.getIntOr("speed", -1), -1, maxSpeed(tier));
        mode = Mode.values()[Math.clamp(in.getIntOr("mode", 0), 0, Mode.values().length - 1)];
        coolant = Math.clamp(in.getIntOr("coolant", 0), 0, COOLANT_CAPACITY);
        temperature = in.getIntOr("temperature", UNSET);
        gear = in.getIntOr("gear", 0);
        struck = in.getBooleanOr("struck", false);
    }

    /* Takes energy in only in transfers of at least its tier's least current, and gives none back */
    private final class Intake extends SnapshotJournal<Integer> implements EnergyHandler {
        @Override
        public long getAmountAsLong() {
            return energy;
        }

        @Override
        public long getCapacityAsLong() {
            return capacity(tier);
        }

        @Override
        public int insert(int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonNegative(amount);
            if (amount < MIN_CURRENT[tier]) {
                return 0;
            }
            int added = Math.min(amount, capacity(tier) - energy);
            if (added <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            energy += added;
            return added;
        }

        @Override
        public int extract(int amount, TransactionContext transaction) {
            return 0;
        }

        @Override
        protected Integer createSnapshot() {
            return energy;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            energy = snapshot;
        }

        @Override
        protected void onRootCommit(Integer original) {
            setChanged();
        }
    }
}
