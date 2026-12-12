/*
 * Gearbox: trades speed for torque at a fixed ratio, and wears without
 * lubricant or when it runs hot or cold
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.transmission;

import java.util.function.Consumer;

import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.piping.FluidPort;
import dev.execant.torsion.piping.IntTank;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Gauged;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.power.ShaftMaterial;
import dev.execant.torsion.power.Sources;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

public final class GearboxBlockEntity extends DriveBlockEntity implements FluidPort, Gauged {
    public static final int[] RATIOS = {2, 4, 8, 16};

    /* Not saved: a gearbox gets a grace period after every chunk load */
    private static final int RUN_IN = 100;
    private static final int UNSET = Integer.MIN_VALUE;

    private int ratio = RATIOS[0];
    private boolean torqueMode = true;
    private int damage;
    private int lubricant;
    private final IntTank lubricantTank = new IntTank(TorsionFluids.LUBRICANT.source(),
            () -> GearWear.capacity(material()), () -> lubricant, this::setLubricant, () -> { });
    private @Nullable ShaftMaterial bearing;
    private int temperature = UNSET;
    private int age;
    private int sinceDraw;

    public GearboxBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.GEARBOX.get(), pos, state);
    }

    public static boolean isValidRatio(int r) {
        for (int n : RATIOS) {
            if (n == r) {
                return true;
            }
        }
        return false;
    }

    public ShaftMaterial material() {
        return ((GearboxBlock) getBlockState().getBlock()).material();
    }

    public Direction facing() {
        return getBlockState().getValue(GearboxBlock.FACING);
    }

    public int ratio() {
        return ratio;
    }

    public boolean torqueMode() {
        return torqueMode;
    }

    void toggleMode() {
        torqueMode = !torqueMode;
        setChanged();
    }

    public int damage() {
        return damage;
    }

    public int lubricant() {
        return lubricant;
    }

    /* Hoses fill it from any side but the top */
    @Override
    public @Nullable IntTank tank(@Nullable Direction side) {
        return side != Direction.UP && GearWear.capacity(material()) > 0 ? lubricantTank : null;
    }

    public ShaftMaterial bearing() {
        return bearing != null ? bearing : material();
    }

    public int temperature() {
        return temperature != UNSET ? temperature : Ambient.celsius(level, worldPosition);
    }

    /** Removes {@code amount} damage; false when there was none to remove. */
    public boolean repair(int amount) {
        if (damage <= 0) {
            return false;
        }
        damage = Math.max(0, damage - amount);
        setChanged();
        return true;
    }

    /** Fills {@code amount} mB of lubricant if all of it fits. */
    public boolean addLubricant(int amount) {
        if (lubricant + amount > GearWear.capacity(material())) {
            return false;
        }
        setLubricant(lubricant + amount);
        return true;
    }

    public void clearLubricant() {
        setLubricant(0);
    }

    private void setLubricant(int amount) {
        int before = signal();
        lubricant = amount;
        setChanged();
        if (signal() != before) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public int signal() {
        int cap = GearWear.capacity(material());
        return cap > 0 ? 15 * lubricant / cap : 0;
    }

    /** Fits {@code m}; returns the bearing it replaced, if that was not the gearbox's own. */
    public @Nullable ShaftMaterial fitBearing(ShaftMaterial m) {
        ShaftMaterial old = bearing;
        bearing = m == material() ? null : m;
        setChanged();
        return old;
    }

    @Override
    protected void tick(ServerLevel level) {
        age++;
        sinceDraw++;
        Drive in = DriveSource.read(level, worldPosition, facing().getOpposite());
        Drive out = torqueMode ? in.reduced(ratio) : in.overdriven(ratio);
        if (in.saturates(ratio, torqueMode)) {
            Failure.grind(level, worldPosition, grindSound(material()));
        }
        if (in.omega() > 0) {
            lubricate(level, in.omega());
        }
        if (level.getGameTime() % 20 == 0) {
            heat(level, out.omega());
        }
        setInput(in);
        setOutput(worn(level, out));
        ShaftMaterial m = material();
        if (m.failsBySpeed(Math.max(in.omega(), out.omega()))
                || m.failsByTorque(Math.max(in.torque(), out.torque()))) {
            Failure.shatter(level, worldPosition, Failure.burstFragment(m), ratio);
        }
    }

    private Drive worn(ServerLevel level, Drive out) {
        int torque = (int) (out.torque() * GearWear.torqueFactor(damage));
        int omega = out.omega();
        ShaftMaterial m = material();
        int t = GearWear.effectiveTemperature(temperature(), level.getBrightness(LightLayer.BLOCK, worldPosition),
                (long) torque * omega);
        if (GearWear.needsLubricant(m)) {
            omega = (int) (omega / GearWear.coldDivisor(t));
        } else if (m == ShaftMaterial.WOOD && level.getRandom().nextDouble() < GearWear.frostChance(t)) {
            wear(level, 1.0F);
        }
        return torque > 0 ? new Drive(torque, omega) : Drive.NONE;
    }

    private void lubricate(ServerLevel level, int omega) {
        ShaftMaterial m = material();
        if (!GearWear.starves(m, bearing())) {
            return;
        }
        if (lubricant == 0) {
            starve(level);
        } else if (GearWear.consumesLubricant(m, bearing()) && sinceDraw >= GearWear.DRAW_INTERVAL) {
            setLubricant(Math.max(0, lubricant - GearWear.draw(m, bearing(), omega)));
            sinceDraw = 0;
        }
    }

    private void starve(ServerLevel level) {
        RandomSource rand = level.getRandom();
        if (damage < GearWear.MAX_DAMAGE && age >= RUN_IN && rand.nextInt(40) == 0) {
            damage++;
            setChanged();
        }
        if (rand.nextDouble() * rand.nextDouble() > GearWear.torqueFactor(damage)) {
            level.sendParticles(ParticleTypes.CRIT, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5,
                    worldPosition.getZ() + 0.5, 1, 0.5, 0.5, 0.5, 0.1);
            if (rand.nextInt(5) == 0) {
                level.playSound(null, worldPosition, grindSound(material()), SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
    }

    /* Once a second */
    private void heat(ServerLevel level, int omega) {
        ShaftMaterial m = material();
        int ambient = Ambient.celsius(level, worldPosition);
        int t = temperature != UNSET ? temperature : ambient;
        if (omega > 0 && GearWear.heats(m, omega)) {
            t++;
            level.playSound(null, worldPosition, grindSound(m), SoundSource.BLOCKS, 0.67F, 1.0F);
        }
        if (t > 90 && GearWear.softensWhenHot(m) && level.getRandom().nextBoolean()) {
            wear(level, 1.0F);
        }
        if (t > ambient) {
            t = Math.max(ambient, t - (omega == 0 ? 2 : 1));
        } else if (t < ambient) {
            t = Math.min(ambient, t + 3);
        }
        temperature = t;
        setChanged();
        if (t > 120 && m == ShaftMaterial.WOOD) {
            ignite(level);
        }
    }

    private void wear(ServerLevel level, float volume) {
        damage++;
        setChanged();
        level.playSound(null, worldPosition, grindSound(material()), SoundSource.BLOCKS, volume, 1.0F);
    }

    private void ignite(ServerLevel level) {
        for (Direction d : Direction.values()) {
            BlockPos p = worldPosition.relative(d);
            if (level.isEmptyBlock(p) && BaseFireBlock.canBePlacedAt(level, p, d)) {
                level.setBlockAndUpdate(p, BaseFireBlock.getState(level, p));
            }
        }
    }

    private static SoundEvent grindSound(ShaftMaterial m) {
        return switch (m) {
            case WOOD -> SoundEvents.WOOD_BREAK;
            case STONE -> SoundEvents.STONE_BREAK;
            default -> SoundEvents.BLAZE_HURT;
        };
    }

    @Override
    public double load(Direction face, Load walk) {
        if (face != facing().getOpposite()) {
            return 0;
        }
        double after = walk.next(level, worldPosition, facing());
        return torqueMode ? after / ratio : after * ratio;
    }

    @Override
    public void sources(Direction face, Sources walk) {
        if (face == facing()) {
            walk.next(level, worldPosition, facing().getOpposite());
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return face == facing() ? output() : Drive.NONE;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        /* The network codec does not validate, so a creative client can send anything */
        int r = components.getOrDefault(TorsionComponents.RATIO, RATIOS[0]);
        ratio = isValidRatio(r) ? r : RATIOS[0];
        damage = Math.max(0, components.getOrDefault(TorsionComponents.WEAR, 0));
        lubricant = Math.clamp(components.getOrDefault(TorsionComponents.LUBRICANT, 0), 0,
                GearWear.capacity(material()));
        ShaftMaterial b = components.get(TorsionComponents.BEARING);
        bearing = b != null && GearWear.acceptsBearing(material(), b) ? b : null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        components.set(TorsionComponents.RATIO, ratio);
        if (damage > 0) {
            components.set(TorsionComponents.WEAR, damage);
        }
        if (lubricant > 0) {
            components.set(TorsionComponents.LUBRICANT, lubricant);
        }
        if (bearing != null) {
            components.set(TorsionComponents.BEARING, bearing);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps the ratio out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("ratio");
        out.discard("damage");
        out.discard("lubricant");
        out.discard("bearing");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("ratio", ratio);
        out.putBoolean("torque_mode", torqueMode);
        out.putInt("damage", damage);
        out.putInt("lubricant", lubricant);
        out.storeNullable("bearing", ShaftMaterial.CODEC, bearing);
        if (temperature != UNSET) {
            out.putInt("temperature", temperature);
        }
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        int r = in.getIntOr("ratio", RATIOS[0]);
        ratio = isValidRatio(r) ? r : RATIOS[0];
        torqueMode = in.getBooleanOr("torque_mode", true);
        damage = Math.max(0, in.getIntOr("damage", 0));
        lubricant = Math.max(0, in.getIntOr("lubricant", 0));
        bearing = in.read("bearing", ShaftMaterial.CODEC).orElse(null);
        temperature = in.getIntOr("temperature", UNSET);
    }

    @Override
    public void gauge(Consumer<Component> out) {
        out.accept(PowerGaugeItem.line("gearbox", GearWear.damagePercent(damage()), lubricant(), temperature()));
    }
}
