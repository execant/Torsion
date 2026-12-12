/*
 * Friction heater: turns shaft power into heat for the machine or furnace
 * in front of it
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.processing;

import org.jspecify.annotations.Nullable;

import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Heated;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.power.Load;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

public final class FrictionHeaterBlockEntity extends DriveBlockEntity {
    static final int MIN_TORQUE = 32;
    static final long MIN_POWER = 8192;
    public static final int MAX_TEMPERATURE = 2000;
    /* Working, it settles toward this instead of the biome's temperature */
    private static final int WORKING_AMBIENT = 30;
    private static final int UPDATE_TICKS = 20;
    /* A vanilla smelt and its furnace slots */
    private static final int SMELT_TICKS = 200;
    private static final int FURNACE_INPUT = 0;
    private static final int FURNACE_OUTPUT = 2;
    /* The furnace's own figures, as its screen reads them */
    private static final int LIT_TIME = 0;
    private static final int LIT_TOTAL = 1;
    private static final int COOKING = 2;
    private static final int COOKING_TOTAL = 3;
    /* Below this it cannot keep a furnace lit */
    private static final int LIGHTING_TEMPERATURE = 300;
    /* At its hottest it bursts the furnace it heats one time in this many seconds */
    private static final int MELT_ODDS = 600;

    private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> smelting =
            RecipeManager.createCheck(RecipeType.SMELTING);
    private final RecipeManager.CachedCheck<SingleRecipeInput, FrictionRecipe> special =
            RecipeManager.createCheck(TorsionRecipes.FRICTION.get());
    private int temperature;
    private int smelted;
    private int age;

    public FrictionHeaterBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.FRICTION_HEATER.get(), pos, state);
    }

    /** The face toward what it heats; power comes in at the other. */
    public Direction facing() {
        return getBlockState().getValue(FrictionHeaterBlock.FACING);
    }

    public int temperature() {
        return temperature;
    }

    /** How much faster than usual a furnace smelts at {@code t} °C. */
    static int speed(int t) {
        if (t < 500) {
            return 1;
        }
        if (t >= MAX_TEMPERATURE) {
            return MAX_TEMPERATURE;
        }
        return 1 + (int) Math.sqrt(Math.pow(2, (t - 500) / 100.0));
    }

    /** Heat added each second: 3 log2 of the speed times log2 of the torque. */
    static int heating(Drive in) {
        return (int) (3 * log2(in.omega()) * log2(in.torque()));
    }

    private static double log2(int x) {
        return Math.log(Math.max(x, 1)) / Math.log(2);
    }

    private boolean active() {
        return input().torque() >= MIN_TORQUE && input().power() >= MIN_POWER;
    }

    private @Nullable BlockEntity target(Level level) {
        return level.getBlockEntity(worldPosition.relative(facing()));
    }

    private boolean heatable(Level level) {
        BlockEntity t = target(level);
        return t instanceof FurnaceBlockEntity || t instanceof Heated h && h.frictionShare() > 0;
    }

    @Override
    protected void tick(ServerLevel level) {
        setInput(DriveSource.read(level, worldPosition, facing().getOpposite()));
        if (++age % UPDATE_TICKS == 0) {
            updateTemperature(level);
        }
        if (!active()) {
            return;
        }
        BlockEntity t = target(level);
        if (t instanceof Heated machine && machine.frictionShare() > 0) {
            int lead = Math.min(machine.maxTemperature(), temperature) - machine.temperature();
            if (lead > 0 || lead == 0 && temperature == machine.maxTemperature()) {
                machine.addTemperature(Math.max(1, (int) (lead * machine.frictionShare())));
            }
        } else if (t instanceof FurnaceBlockEntity furnace) {
            smelt(level, furnace);
        }
    }

    /* Toward 30 °C while working, the biome's otherwise, by a fifth of the gap a second */
    private void updateTemperature(ServerLevel level) {
        int ambient = active() ? WORKING_AMBIENT : Ambient.celsius(level, worldPosition);
        if (active() && input().omega() > 0 && heatable(level)) {
            temperature += heating(input());
        }
        if (temperature > ambient) {
            temperature -= (temperature - ambient) / 5;
            if (temperature - ambient <= 4) {
                temperature--;
            }
        }
        temperature = Math.clamp(temperature, ambient, MAX_TEMPERATURE);
        if (temperature >= MAX_TEMPERATURE && target(level) instanceof FurnaceBlockEntity
                && level.getRandom().nextInt(MELT_ODDS) == 0) {
            BlockPos f = worldPosition.relative(facing());
            level.removeBlock(f, false);
            level.explode(null, f.getX() + 0.5, f.getY() + 0.5, f.getZ() + 0.5, 1, Level.ExplosionInteraction.NONE);
        }
        setChanged();
    }

    /* Smelts in the furnace itself, faster the hotter it runs; its own recipes need their heat */
    private void smelt(ServerLevel level, FurnaceBlockEntity furnace) {
        ContainerData shown = furnace.dataAccess;
        int burn = Math.max((temperature - LIGHTING_TEMPERATURE) * 2, shown.get(LIT_TIME));
        if (burn > 0) {
            shown.set(LIT_TIME, burn);
            shown.set(LIT_TOTAL, burn);
            /* The furnace's tick only lights the block for a fire it started itself */
            BlockState state = furnace.getBlockState();
            if (!state.getValue(AbstractFurnaceBlock.LIT)) {
                level.setBlockAndUpdate(furnace.getBlockPos(), state.setValue(AbstractFurnaceBlock.LIT, true));
            }
        }
        ItemStack in = furnace.getItem(FURNACE_INPUT);
        SingleRecipeInput input = new SingleRecipeInput(in);
        FrictionRecipe own = in.isEmpty() ? null : special.getRecipeFor(input, level).map(RecipeHolder::value)
                .filter(r -> r.temperature() <= temperature).orElse(null);
        SmeltingRecipe vanilla = own != null || in.isEmpty() ? null
                : smelting.getRecipeFor(input, level).map(RecipeHolder::value).orElse(null);
        ItemStack out = own != null ? own.result().create()
                : vanilla != null ? vanilla.assemble(input) : ItemStack.EMPTY;
        ItemStack held = furnace.getItem(FURNACE_OUTPUT);
        boolean room = !out.isEmpty() && (held.isEmpty() || ItemStack.isSameItemSameComponents(held, out)
                && held.getCount() + out.getCount() <= held.getMaxStackSize());
        if (!room) {
            smelted = 0;
            shown.set(COOKING, 0);
            return;
        }
        int factor = speed(temperature);
        if (own != null) {
            double ratio = (double) temperature / own.temperature();
            factor = (int) (factor * Math.min(1, ratio * ratio - 1));
        }
        smelted += 1 + factor;
        BlockPos f = worldPosition.relative(facing());
        if (level.getRandom().nextInt(4) == 0) {
            level.sendParticles(ParticleTypes.CRIT, f.getX() + 0.5, f.getY() + 0.5, f.getZ() + 0.5, 2, 0.4, 0.3, 0.4,
                    0.05);
        }
        int max = own != null ? own.duration() : SMELT_TICKS;
        if (smelted < max) {
            /* Short of the furnace's own total, so its tick never finishes the item as well */
            int total = shown.get(COOKING_TOTAL);
            shown.set(COOKING, (int) Math.min((long) smelted * total / max, total - 2));
            return;
        }
        smelted = 0;
        shown.set(COOKING, 0);
        if (held.isEmpty()) {
            furnace.setItem(FURNACE_OUTPUT, out);
        } else {
            held.grow(out.getCount());
        }
        in.shrink(1);
        int xp = own != null ? 1 : Mth.ceil(vanilla.experience());
        if (xp > 0) {
            ExperienceOrb.award(level, Vec3.atCenterOf(f).add(0, 0.1, 0), xp);
        }
        furnace.setChanged();
    }

    @Override
    public double load(Direction face, Load walk) {
        return face == facing().getOpposite() ? MIN_TORQUE : 0;
    }

    @Override
    public Floor floor() {
        return new Floor(MIN_TORQUE, 0, MIN_POWER);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("temperature", temperature);
        out.putInt("smelted", smelted);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        temperature = in.getIntOr("temperature", 0);
        smelted = Math.max(0, in.getIntOr("smelted", 0));
    }
}
