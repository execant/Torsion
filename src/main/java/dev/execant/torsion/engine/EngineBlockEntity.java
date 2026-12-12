/*
 * Engine: spins up toward its rated speed while it can run, coasts down
 * otherwise, and burns fuel at a fixed interval while it gives power
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.machine.Strikeable;
import dev.execant.torsion.machine.Upgradeable;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public abstract class EngineBlockEntity extends DriveBlockEntity implements MenuProvider, FluidPort, Heated,
        Upgradeable, Strikeable, Gauged {
    private static final int HEAT_TICKS = 20;
    /* One tick in this many, a struck engine sparks */
    private static final int SPARKS = 16;
    /* Not yet taken from the surroundings */
    private static final int UNSET = Integer.MIN_VALUE;
    /* Ticks since a sound for an engine that was still: the next tick it runs plays one */
    private static final int SILENT = Integer.MAX_VALUE / 2;

    /* Menu data; tanks go in tens of mB to fit the 16 bits a data slot carries */
    public static final int FUEL = 0;
    public static final int WATER = 1;
    public static final int TEMPERATURE = 2;
    public static final int ADDITIVES = 3;
    public static final int EXTRA = 4;
    public static final int BURNER = 5;
    public static final int DATA = 6;

    protected int temperature = UNSET;
    private int fuelTimer;
    private int heatTimer;
    private int sinceSound = SILENT;
    private boolean running;
    private boolean struck;
    /* Integrated gearbox: above 0 it multiplies torque and divides speed, below 0 the other way */
    private int gear;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case FUEL -> fuel() / 10;
                case WATER -> water() / 10;
                case TEMPERATURE -> temperature();
                case ADDITIVES -> additives();
                case EXTRA -> extra();
                case BURNER -> burner();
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

    protected EngineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public EngineType type() {
        return ((EngineBlock) getBlockState().getBlock()).type();
    }

    public Direction facing() {
        return getBlockState().getValue(EngineBlock.FACING);
    }

    @Override
    public int temperature() {
        return temperature == UNSET ? 0 : temperature;
    }

    /* Only engines that keep a temperature */
    @Override
    public boolean finCooled() {
        return temperature != UNSET;
    }

    /** Heat from outside, such as exhaust or a heater. */
    @Override
    public void addTemperature(int degrees) {
        if (temperature == UNSET) {
            temperature = Ambient.celsius(level, worldPosition);
        }
        temperature += degrees;
        setChanged();
    }

    public boolean running() {
        return running;
    }

    public boolean struck() {
        return struck;
    }

    /* Hydrokinetic and wind engines stand it */
    @Override
    public void strike() {
        if (type() != EngineType.HYDROKINETIC && type() != EngineType.WIND) {
            struck = true;
            setChanged();
        }
    }

    protected abstract boolean canRun(ServerLevel level);

    protected int maxSpeed(ServerLevel level) {
        return type().omega();
    }

    protected int torque(ServerLevel level) {
        return type().torque();
    }

    /** Burns one unit of fuel; called every {@link EngineType#fuelTicks()} ticks of power. */
    protected void burn(ServerLevel level) {
    }

    /** Called once a second: the engine holds at least the ambient temperature and cools while off. */
    protected void heat(ServerLevel level, int ambient) {
        temperature = Math.max(temperature, ambient);
        if (temperature > ambient && !running) {
            temperature -= Math.max(1, (temperature - ambient) / 256);
        }
    }

    /** Called every tick, to take fuel in from the slots. */
    protected void refuel(ServerLevel level) {
    }

    /** Called every tick the engine gives power. */
    protected void affect(ServerLevel level) {
    }

    public int gear() {
        return gear;
    }

    /** Takes in a full integrated gearbox, if stopped and without one. */
    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        int g = IntegratedGearboxItem.gear(upgrade);
        if (gear != 0 || g == 0 || !output().isZero()) {
            return false;
        }
        gear = g;
        setChanged();
        return true;
    }

    /** Uses {@code stack} on the engine; false if it does not take it. */
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        return false;
    }

    /** Shown when an engine with no screen is used with an empty hand; null for none. */
    public @Nullable Component status() {
        return null;
    }

    public Container items() {
        return new SimpleContainer(0);
    }

    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return null;
    }

    public int fuel() {
        return 0;
    }

    public int water() {
        return 0;
    }

    public int additives() {
        return 0;
    }

    /** Fuel each burn takes, in mB; 0 if it burns none of {@link #fuel()}. */
    protected int burnAmount() {
        return 0;
    }

    /** Seconds its fuel lasts at speed. */
    public int fuelSeconds() {
        int burn = burnAmount();
        return burn == 0 ? 0 : fuel() / burn * type().fuelTicks() / 20;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        if (burnAmount() > 0) {
            out.accept(PowerGaugeItem.line("fuel", fuelSeconds()));
        }
        if (type().breathesAir() && Ambient.drowned(level, worldPosition)) {
            out.accept(PowerGaugeItem.line("drowned"));
        }
        IntegratedGearboxItem.gauge(gear, out);
    }

    /** One more figure some engines show, such as damage or lubricant. */
    protected int extra() {
        return 0;
    }

    /** Afterburner for the screen: 0 for none, 1 fitted, 2 burning. */
    protected int burner() {
        return 0;
    }

    /** Whether a control unit below sets its speed and fuel use. */
    protected boolean throttled() {
        return type().throttled();
    }

    /** Comparator output. */
    public int signal() {
        return 0;
    }

    @Override
    protected void tick(ServerLevel level) {
        if (temperature == UNSET) {
            temperature = Ambient.celsius(level, worldPosition);
        }
        if (++heatTimer >= HEAT_TICKS) {
            heatTimer = 0;
            heat(level, Ambient.celsius(level, worldPosition));
            if (isRemoved()) {
                return;
            }
        }
        if (struck) {
            shutDown(level);
            if (level.getRandom().nextInt(SPARKS) == 0) {
                Vec3 c = Vec3.atCenterOf(worldPosition);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 4, 0.4, 0.4, 0.4, 0.1);
            }
            return;
        }
        running = canRun(level) && !(type().breathesAir() && Ambient.drowned(level, worldPosition));
        EngineControlUnitBlockEntity ecu = controller(level);
        if (ecu != null && ecu.setting().slowdown == 0) {
            shutDown(level);
            return;
        }
        Drive now = output();
        int omega = now.omega();
        int max = running ? IntegratedGearboxItem.speed(gear, maxSpeed(level)) : 0;
        if (ecu != null) {
            max /= ecu.setting().slowdown;
        }
        boolean starting = false;
        if (max > 0 && max >= omega) {
            starting = omega < max;
            omega = Math.min(max, omega + EngineType.spinUpStep(max));
        } else {
            omega = EngineType.spinDown(omega);
        }
        int torque = running ? IntegratedGearboxItem.torque(gear, torque(level)) : now.torque();
        int before = signal();
        setOutput(omega > 0 && torque > 0 ? new Drive(torque, omega) : Drive.NONE);
        refuel(level);
        if (isRemoved()) {
            return;
        }
        if (output().isZero()) {
            sinceSound = SILENT;
        } else {
            sound(level, ecu);
            affect(level);
            int every = type().fuelTicks();
            int economy = ecu == null ? 1 : ecu.economy(type());
            if (every > 0 && ++fuelTimer >= (starting ? Math.max(every / 4, 1) : every) * economy) {
                fuelTimer = 0;
                burn(level);
            }
        }
        if (signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        setChanged();
    }

    /* A control unit holding the engine back slows its sound and lowers it */
    private void sound(ServerLevel level, @Nullable EngineControlUnitBlockEntity ecu) {
        EngineSound sound = EngineSound.of(type());
        float shift = (ecu == null ? 1 : ecu.setting().pitch) * soundPitch();
        if (++sinceSound < sound.length(shift) || !sounds(level)) {
            return;
        }
        sinceSound = 0;
        float volume = sound.volume();
        if (EngineSound.muffled(level, worldPosition, facing())) {
            volume *= EngineSound.MUFFLED;
        }
        level.playSound(null, worldPosition, sound.event().get(), SoundSource.BLOCKS, volume,
                sound.pitch() * shift);
    }

    /** Its running sound's pitch, against the usual. */
    protected float soundPitch() {
        return 1;
    }

    /** Whether it makes its running sound. */
    protected boolean sounds(ServerLevel level) {
        return true;
    }

    /** The control unit below, if this engine takes one. */
    private @Nullable EngineControlUnitBlockEntity controller(ServerLevel level) {
        if (!throttled()) {
            return null;
        }
        return level.getBlockEntity(worldPosition.below()) instanceof EngineControlUnitBlockEntity u ? u : null;
    }

    /* Shut down from its control unit: it stops dead and burns nothing */
    private void shutDown(ServerLevel level) {
        running = false;
        int before = signal();
        setOutput(Drive.NONE);
        refuel(level);
        if (!isRemoved() && signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        setChanged();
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
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        Containers.dropContents(level, pos, items());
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
        return new EngineMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        if (temperature != UNSET) {
            out.putInt("temperature", temperature);
        }
        out.putInt("fuel_timer", fuelTimer);
        if (struck) {
            out.putBoolean("struck", true);
        }
        out.putInt("gear", gear);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        temperature = in.getIntOr("temperature", UNSET);
        fuelTimer = Math.max(0, in.getIntOr("fuel_timer", 0));
        struck = in.getBooleanOr("struck", false);
        gear = in.getIntOr("gear", 0);
    }
}
