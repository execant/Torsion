/*
 * Gas turbine: the strongest engine, which swallows whatever its intake
 * pulls in, chokes on blocks in front of the intake, and scorches what
 * stands in its exhaust; an afterburner doubles its torque for two and a
 * half times the fuel, and runs it ever hotter until it fails
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.engine;

import java.util.List;
import java.util.function.Consumer;

import dev.execant.torsion.defence.TurretShot;
import dev.execant.torsion.item.PowerGaugeItem;
import dev.execant.torsion.machine.Ambient;
import dev.execant.torsion.machine.Scorch;
import dev.execant.torsion.power.EngineType;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionComponents;
import dev.execant.torsion.registry.TorsionDamage;
import dev.execant.torsion.registry.TorsionFluids;
import dev.execant.torsion.registry.TorsionItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.Tags;

public final class GasTurbineBlockEntity extends TurbineBlockEntity {
    /* Foreign object damage that stops it for good until repaired */
    public static final int WRECKED = 8;
    public static final int MAX_TEMPERATURE = 1500;
    private static final int EXHAUST = 1200;
    public static final int BURNING_MAX_TEMPERATURE = 2000;
    private static final int BURNING_EXHAUST = 1750;
    private static final int BURNING_FUEL = 25;
    private static final int BURNING_REACH = 6;
    /* Hottest the afterburner's plume makes the blocks it passes through */
    private static final int BURNING_SCORCH = 1400;
    /* A failing turbine blows apart past this */
    private static final int BURST = 1000;
    /* One in this many ticks, times (9 - damage), a damaged turbine starts to fail */
    private static final int FAILURE_ODDS = 1800;
    private static final float INGESTION_FAILURE = 0.2F;
    private static final int SUCTION_STEPS = 8;
    private static final double SWALLOW_REACH = 1.2;
    private static final int EXHAUST_REACH = 4;
    private static final int FLAME_REACH = 6;
    private static final int SCORCH_REACH = 16;

    private int damage;
    private boolean failing;
    private boolean afterburner;
    private boolean burning;
    private int heatTimer;

    public GasTurbineBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.GAS_TURBINE.get(), pos, state);
    }

    public int damage() {
        return damage;
    }

    public boolean failing() {
        return failing;
    }

    @Override
    protected int extra() {
        return damage;
    }

    public boolean afterburning() {
        return afterburner && burning;
    }

    public void switchBurner() {
        burning = afterburner && !burning;
        setChanged();
    }

    @Override
    protected int burner() {
        return afterburner ? burning ? 2 : 1 : 0;
    }

    @Override
    public boolean upgrade(ServerLevel level, ItemStack upgrade) {
        if (!upgrade.is(TorsionItems.AFTERBURNER_UPGRADE)) {
            return super.upgrade(level, upgrade);
        }
        if (afterburner) {
            return false;
        }
        afterburner = true;
        setChanged();
        return true;
    }

    /* The afterburner takes it out of a control unit's hands */
    @Override
    protected boolean throttled() {
        return !afterburning() && super.throttled();
    }

    private Direction intake() {
        return facing().getOpposite();
    }

    /** Share of the intake left open by {@code s}: 1 for air, 0 for a full block. */
    static double open(BlockState s, VoxelShape shape) {
        if (shape.isEmpty() || s.is(Blocks.IRON_BARS)) {
            return 1;
        }
        if (s.is(Tags.Blocks.GLASS_PANES)) {
            return 0.5;
        }
        if (s.is(BlockTags.FENCES)) {
            return 0.75;
        }
        if (s.is(BlockTags.WALLS)) {
            return 0.25;
        }
        AABB b = shape.bounds();
        if (b.maxX > 0.875 && b.maxY > 0.875 && b.maxZ > 0.875 && b.minX < 0.125 && b.minY < 0.125
                && b.minZ < 0.125) {
            return 0;
        }
        double dy = span(b.minY, b.maxY) + (b.maxY >= 0.75 ? 0.125 : 0);
        return 1 - span(b.minX, b.maxX) * dy * span(b.minZ, b.maxZ);
    }

    /* Extent of a box along one axis, none if it hugs one edge */
    private static double span(double min, double max) {
        return max <= 0.125 || min >= 0.875 ? 0 : max - min;
    }

    @Override
    public void gauge(Consumer<Component> out) {
        super.gauge(out);
        BlockPos in = worldPosition.relative(intake());
        BlockState s = level.getBlockState(in);
        if (open(s, s.getCollisionShape(level, in)) < 1) {
            out.accept(PowerGaugeItem.line("choked"));
        }
        if (damage > 0) {
            out.accept(PowerGaugeItem.line("swallowed", damage, WRECKED));
        }
    }

    @Override
    protected boolean canRun(ServerLevel level) {
        return damage < WRECKED && super.canRun(level);
    }

    @Override
    protected int maxSpeed(ServerLevel level) {
        BlockPos in = worldPosition.relative(intake());
        BlockState s = level.getBlockState(in);
        return (int) (type().omega() * open(s, s.getCollisionShape(level, in)));
    }

    @Override
    protected int torque(ServerLevel level) {
        return (type().torque() << (afterburning() ? 1 : 0)) >> damage;
    }

    @Override
    protected void burn(ServerLevel level) {
        if (afterburning()) {
            fuel = Math.max(0, fuel - BURNING_FUEL);
        } else {
            super.burn(level);
        }
    }

    /* The original kept its temperature through any time off */
    @Override
    protected void heat(ServerLevel level, int ambient) {
    }

    @Override
    protected void affect(ServerLevel level) {
        if (failing) {
            detonate(level);
            if (isRemoved()) {
                return;
            }
        } else if (damage > 0 && level.getRandom().nextInt(FAILURE_ODDS * (WRECKED + 1 - damage)) == 0) {
            fail(level);
        }
        suck(level);
        swallowFluid(level);
        exhaust(level);
    }

    private void suck(ServerLevel level) {
        if (damage >= WRECKED) {
            return;
        }
        Direction in = intake();
        Vec3 mouth = Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(in.getUnitVec3i()).scale(0.49));
        Vec3 centre = Vec3.atCenterOf(worldPosition);
        for (int step = 0; step < SUCTION_STEPS; step++) {
            for (Entity e : level.getEntities((Entity) null, zone(step), EntitySelector.NO_SPECTATORS)) {
                if (!inSight(level, mouth, e)) {
                    continue;
                }
                double pull = suction(e);
                if (pull > 0) {
                    e.setDeltaMovement(e.getDeltaMovement().add(centre.subtract(e.position()).scale(pull / 20)));
                    e.hurtMarked = true;
                }
                if (e.position().distanceTo(new Vec3(mouth.x, centre.y, mouth.z)) < SWALLOW_REACH) {
                    swallow(level, e, pull <= 0);
                    if (isRemoved()) {
                        return;
                    }
                }
            }
        }
    }

    /* A square slab behind the intake, wider the farther it is */
    private AABB zone(int step) {
        Direction in = intake();
        BlockPos c = worldPosition.relative(in, 1 + step);
        Direction side = in.getClockWise();
        BlockPos a = c.relative(side, -step).below(step);
        BlockPos b = c.relative(side, step).above(step);
        return AABB.encapsulatingFullBlocks(a, b).inflate(0.25);
    }

    private boolean inSight(Level level, Vec3 mouth, Entity e) {
        Vec3 from = mouth.add(Vec3.atLowerCornerOf(intake().getUnitVec3i()).scale(0.02));
        for (int i = 0; i <= 2; i++) {
            Vec3 to = e.position().add(0, e.getBbHeight() * i / 2, 0);
            if (level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    CollisionContext.empty())).getType() == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    /* Damage drags its note down */
    @Override
    protected float soundPitch() {
        return 1 / (0.125F * damage + 1);
    }

    /** Share of the intake's pull {@code e} feels; bedrock boots hold a player all but fast. */
    public static double suction(Entity e) {
        if (e instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return 0;
        }
        if (e instanceof Player p && (p.getItemBySlot(EquipmentSlot.FEET).is(TorsionItems.BEDROCK_BOOTS)
                || p.getItemBySlot(EquipmentSlot.FEET).is(TorsionItems.BEDROCK_SPRING_BOOTS))) {
            return 0.1;
        }
        return e instanceof EnderDragon || e instanceof TurretShot ? 0 : 1;
    }

    private void swallow(ServerLevel level, Entity e, boolean immune) {
        if (e instanceof ItemEntity item) {
            ItemStack stack = item.getItem();
            boolean wreck = stack.is(TorsionItems.SCREWDRIVER.get());
            ItemStack left = grind(level, stack);
            damage = Math.min(damage, WRECKED);
            spit(level, item);
            if (left.isEmpty()) {
                item.discard();
            } else {
                item.setItem(left);
            }
            if (wreck) {
                item.discard();
                damage = 2;
                fail(level);
            }
        } else if (e instanceof ExperienceOrb) {
            spit(level, e);
        } else if (e instanceof LivingEntity living && !(e instanceof Player && immune)) {
            living.igniteForSeconds(2);
            if (living.getHealth() > 0 && harms(living)) {
                hurt(level);
            }
            damage = Math.min(damage, WRECKED);
            living.hurtServer(level, level.damageSources().source(TorsionDamage.TURBINE_INTAKE), 10000);
        }
    }

    /* Small, soft things pass through without harm */
    private static boolean harms(LivingEntity e) {
        return !e.noPhysics && !(e instanceof Chicken || e instanceof Bat || e instanceof Silverfish
                || e instanceof Parrot);
    }

    /* Throws what went in out of the exhaust */
    private void spit(ServerLevel level, Entity e) {
        Direction out = facing();
        BlockPos dump = worldPosition.relative(out);
        if (!level.getBlockState(dump).getCollisionShape(level, dump).isEmpty()) {
            dump = dump.relative(out);
        }
        e.teleportTo(dump.getX() + 0.5, dump.getY() + 0.375, dump.getZ() + 0.5);
        e.setDeltaMovement(out.getStepX() * 1.5, 0.15, out.getStepZ() * 1.5);
        e.hurtMarked = true;
    }

    /* What the blades leave of an item, and the damage stone does to them */
    private ItemStack grind(ServerLevel level, ItemStack stack) {
        if (stack.isDamageableItem()) {
            int wear = stack.has(DataComponents.TOOL) ? 40
                    : stack.has(DataComponents.EQUIPPABLE) ? 200 : 0;
            if (wear > 0) {
                int after = stack.getDamageValue() + level.getRandom().nextInt(wear);
                if (after >= stack.getMaxDamage()) {
                    return ItemStack.EMPTY;
                }
                stack.setDamageValue(after);
            }
        }
        if (stack.is(Items.STONE)) {
            damage += 4;
            return stack.transmuteCopy(Items.COBBLESTONE);
        }
        if (stack.is(Items.COBBLESTONE)) {
            damage += 2;
            return stack.transmuteCopy(Items.GRAVEL);
        }
        if (stack.is(Items.GRAVEL)) {
            damage += 1;
            return stack.transmuteCopy(Items.SAND);
        }
        return stack;
    }

    private void hurt(ServerLevel level) {
        damage++;
        if (level.getRandom().nextFloat() < INGESTION_FAILURE) {
            failing = true;
            temperature = Math.max(temperature, 800);
        }
    }

    private void swallowFluid(ServerLevel level) {
        FluidState f = level.getFluidState(worldPosition.relative(intake()));
        if (f.isEmpty()) {
            return;
        }
        if (f.getType().isSame(TorsionFluids.JET_FUEL.source().get())) {
            if (!failing && level.getRandom().nextInt(200) == 0) {
                temperature = 900;
                failing = true;
                detonate(level);
            }
            return;
        }
        int kelvin = f.getFluidType().getTemperature();
        if (kelvin >= 500 && (kelvin >= 2000 || level.getRandom().nextInt(1 + (2000 - kelvin) / 500) == 0)
                && damage < WRECKED && level.getGameTime() % 20 == 0
                && level.getRandom().nextInt(1 + 2 * damage) == 0) {
            hurt(level);
        }
    }

    private void exhaust(ServerLevel level) {
        boolean burner = afterburning();
        if (running() && ++heatTimer >= 10) {
            heatTimer = 0;
            int max = (int) ((long) (burner ? BURNING_EXHAUST : EXHAUST) * output().omega() / type().omega());
            if (max > temperature) {
                temperature = Math.min(temperature + Math.max(1, (max - temperature) / 16), max);
            } else if (!burner) {
                temperature = Math.max(temperature - Math.max(1, (temperature - max) / 32), max);
            }
        }
        if (level.getGameTime() % 4 == 0) {
            smoke(level);
        }
        for (int i = 1; i < (burner ? BURNING_REACH : EXHAUST_REACH); i++) {
            BlockPos p = worldPosition.relative(facing(), i);
            if (level.getBlockEntity(p) instanceof SteamEngineBlockEntity e) {
                e.addTemperature(temperature - e.temperature());
            }
            if (burner) {
                Scorch.heat(level, p, Math.min(BURNING_SCORCH, temperature));
            }
        }
        AABB plume = new AABB(worldPosition).expandTowards(Vec3.atLowerCornerOf(facing().getUnitVec3i())
                .scale(EXHAUST_REACH));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, plume)) {
            e.hurtServer(level, level.damageSources().source(TorsionDamage.TURBINE_EXHAUST), burner ? 4 : 1);
        }
        if (burner) {
            afterburn(level);
        }
    }

    /* Flame and a roar out of the exhaust, and a degree more every ten seconds until it fails */
    private void afterburn(ServerLevel level) {
        Vec3 out = Vec3.atLowerCornerOf(facing().getUnitVec3i());
        Vec3 jet = Vec3.atCenterOf(worldPosition).add(out.scale(0.6));
        level.sendParticles(ParticleTypes.FLAME, jet.x, jet.y, jet.z, 0, out.x, 0, out.z, 0.5);
        long t = level.getGameTime();
        if (t % 50 == 0) {
            float volume = 0.9F * (float) Math.pow(0.75, (double) type().omega() / output().omega());
            level.playSound(null, worldPosition, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, volume, 0.6F);
        }
        if (t % 200 != 0) {
            return;
        }
        temperature++;
        if (temperature > BURNING_MAX_TEMPERATURE) {
            temperature = BURNING_MAX_TEMPERATURE;
            if (!failing) {
                fail(level);
            }
        } else if (temperature >= 600) {
            level.playSound(null, worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1);
            Vec3 c = Vec3.atCenterOf(worldPosition);
            level.sendParticles(ParticleTypes.SMOKE, c.x, c.y, c.z, 8, 0.5, 0.5, 0.5, 0.02);
        }
    }

    /* A puff out of the exhaust and a wisp drawn into the intake */
    private void smoke(ServerLevel level) {
        Vec3 out = Vec3.atLowerCornerOf(facing().getUnitVec3i());
        Vec3 c = Vec3.atCenterOf(worldPosition);
        Vec3 puff = c.add(out.scale(0.6));
        level.sendParticles(ParticleTypes.SMOKE, puff.x, puff.y, puff.z, 0, out.x, 0.02, out.z, 0.3);
        Vec3 wisp = c.subtract(out.scale(2.5));
        level.sendParticles(ParticleTypes.CLOUD, wisp.x, wisp.y, wisp.z, 0, out.x, 0, out.z, 0.15);
    }

    /* Starts to fail: a bang, shrapnel, and a fire inside that only gets worse */
    private void fail(ServerLevel level) {
        failing = true;
        level.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 2, 0.75F);
        Vec3 out = Vec3.atLowerCornerOf(facing().getUnitVec3i());
        AABB near = new AABB(worldPosition).expandTowards(out.scale(8)).inflate(3);
        List<LivingEntity> hit = level.getEntitiesOfClass(LivingEntity.class, near);
        for (LivingEntity e : hit) {
            e.hurtServer(level, level.damageSources().generic(), 8);
        }
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(4))) {
            if (!hit.contains(e)) {
                e.hurtServer(level, level.damageSources().generic(), 4);
            }
        }
        Vec3 c = Vec3.atCenterOf(worldPosition).add(out);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM,
                TorsionItems.SCRAP.get()), c.x, c.y, c.z, 24, 0.25, 0.25, 0.25, 0.8);
    }

    /* One tick of a failing turbine: flames out the back, backfires, and heat until it bursts */
    private void detonate(ServerLevel level) {
        Direction out = facing();
        AABB flames = new AABB(worldPosition).expandTowards(Vec3.atLowerCornerOf(out.getUnitVec3i())
                .scale(FLAME_REACH));
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, flames)) {
            e.igniteForSeconds(2);
        }
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 8, 0.25, 0.25, 0.25, 0.1);
        level.sendParticles(ParticleTypes.SMOKE, c.x, c.y, c.z, 8, 0.25, 0.25, 0.25, 0.1);
        for (int i = 0; i < SCORCH_REACH; i++) {
            Scorch.heat(level, worldPosition.relative(out, i), 800);
        }
        level.playSound(null, worldPosition, SoundEvents.BLAZE_HURT, SoundSource.BLOCKS, 1, 1);
        var r = level.getRandom();
        if (fuel < FUEL_CAPACITY / 12 && r.nextInt(10) == 0) {
            backfire(level);
        }
        if (fuel < FUEL_CAPACITY / 4 && r.nextInt(20) == 0 || r.nextInt(40) == 0) {
            backfire(level);
        }
        if (r.nextInt(2) == 0) {
            temperature++;
        }
        if (temperature > BURST) {
            burst(level);
        }
    }

    private void backfire(ServerLevel level) {
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.explode(null, c.x, c.y, c.z, 2 * level.getRandom().nextFloat(), false, Level.ExplosionInteraction.NONE);
        level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 16, 0.25, 0.25, 0.25, 0.2);
    }

    private void burst(ServerLevel level) {
        BlockPos p = worldPosition;
        for (BlockPos b : BlockPos.betweenClosed(p.offset(-6, -6, -6), p.offset(6, 6, 6))) {
            Scorch.heat(level, b, 1000);
        }
        level.removeBlock(p, false);
        level.explode(null, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 12, true,
                Level.ExplosionInteraction.BLOCK);
        var r = level.getRandom();
        for (int i = 0; i < 6; i++) {
            BlockPos b = p.offset(r.nextInt(11) - 4, r.nextInt(11) - 4, r.nextInt(11) - 4);
            level.explode(null, b.getX(), b.getY(), b.getZ(), 4 + 2 * r.nextFloat(), true,
                    Level.ExplosionInteraction.BLOCK);
        }
    }

    @Override
    public boolean use(ItemStack stack, Player player, InteractionHand hand) {
        if (damage > 0 && stack.is(TorsionItems.TURBINE.get())) {
            damage = 0;
            failing = false;
            temperature = Math.max(Ambient.celsius(level, worldPosition), temperature / 2);
        } else if (damage > 0 && stack.is(TorsionItems.COMPRESSOR.get())) {
            damage--;
        } else {
            return super.use(stack, player, hand);
        }
        stack.consume(1, player);
        setChanged();
        return true;
    }

    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        damage = Math.min(WRECKED, components.getOrDefault(TorsionComponents.TURBINE_DAMAGE, 0));
        afterburner = components.get(TorsionComponents.AFTERBURNER) != null;
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (damage > 0) {
            components.set(TorsionComponents.TURBINE_DAMAGE, damage);
        }
        if (afterburner) {
            components.set(TorsionComponents.AFTERBURNER, Unit.INSTANCE);
        }
    }

    /* Deprecated upstream, but still how pick-block keeps components out of custom data */
    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(ValueOutput out) {
        super.removeComponentsFromTag(out);
        out.discard("damage");
        out.discard("afterburner");
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("damage", damage);
        out.putBoolean("failing", failing);
        out.putBoolean("afterburner", afterburner);
        out.putBoolean("burning", burning);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        damage = Math.clamp(in.getIntOr("damage", 0), 0, WRECKED);
        failing = in.getBooleanOr("failing", false);
        afterburner = in.getBooleanOr("afterburner", false);
        burning = afterburner && in.getBooleanOr("burning", false);
    }
}
