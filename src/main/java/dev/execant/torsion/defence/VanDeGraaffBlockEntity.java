/*
 * Van de Graaff generator: driven from below, it gathers four times the
 * square root of its power in charge each tick, and reaches a block for
 * every 1024 of it, up to 16. While it reaches anything, it may spend
 * it all into a metal block, water or TNT beside it, the likelier the
 * more of them there are; else into the nearest living thing in reach
 * that it can see, players aside. Rain on it halves its charge each
 * tick; with nowhere to spend it, past 2097152 it blows up.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.Torsion;
import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionBlocks;
import dev.execant.torsion.registry.TorsionDamage;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public final class VanDeGraaffBlockEntity extends DriveBlockEntity implements Ranged {
    public static final TagKey<Block> CONDUCTORS = TagKey.create(Registries.BLOCK, Torsion.id("conducts_discharges"));
    public static final int PER_BLOCK = 1024;
    public static final int MAX_RANGE = 16;
    public static final int BURSTS = 2097152;
    static final int METAL_WEIGHT = 50;
    static final int WATER_WEIGHT = 20;
    static final int TNT_WEIGHT = 100;
    static final int NOWHERE_WEIGHT = 1;
    static final long DAMAGE_SCALE = 33554432;
    static final float BLAST = 4;
    static final float CREEPER_BLAST = 3;
    /* The middle of its dome */
    static final double DOME = 0.75;
    static final double JAG = 0.15;
    /* Past the farthest corner of its block from the dome */
    static final double OWN_BLOCK = 1.05;
    static final List<Item> CHAINMAIL = List.of(Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE,
            Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);
    static final List<Item> LEATHER = List.of(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE,
            Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
    static final List<EquipmentSlot> SUIT = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET);

    private int charge;

    public VanDeGraaffBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.VAN_DE_GRAAFF.get(), pos, state);
    }

    public int charge() {
        return charge;
    }

    @Override
    public int range() {
        return Math.min(charge / PER_BLOCK, MAX_RANGE);
    }

    /** Damage a shock deals at {@code charge}, before any armour. */
    public static int damage(int charge) {
        return 1 + (int) ((double) charge * charge / DAMAGE_SCALE);
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive in = DriveSource.read(level, worldPosition, Direction.DOWN);
        setInput(in);
        charge = (int) (charge + 4 * Math.sqrt(in.power()));
        setChanged();
        int r = range();
        if (r > 0) {
            Direction side = side(level);
            if (side != null) {
                strike(level, side);
                return;
            }
        }
        if (charge <= 0) {
            return;
        }
        LivingEntity e = nearest(level, r);
        if (e != null) {
            shock(level, e);
        }
        if (charge > BURSTS) {
            burst(level);
        } else if (level.isRainingAt(worldPosition.above())) {
            charge /= 2;
        }
    }

    /* A side to discharge into, by weight against a weight of 1 for none; never the driven side */
    private @Nullable Direction side(ServerLevel level) {
        int[] weights = new int[6];
        int total = NOWHERE_WEIGHT;
        for (Direction d : Direction.values()) {
            if (d != Direction.DOWN) {
                weights[d.ordinal()] = weight(level.getBlockState(worldPosition.relative(d)));
                total += weights[d.ordinal()];
            }
        }
        int roll = level.getRandom().nextInt(total);
        for (Direction d : Direction.values()) {
            roll -= weights[d.ordinal()];
            if (roll < 0) {
                return d;
            }
        }
        return null;
    }

    private static int weight(BlockState s) {
        if (s.is(TorsionBlocks.VAN_DE_GRAAFF)) {
            return 0;
        }
        if (s.is(CONDUCTORS)) {
            return METAL_WEIGHT;
        }
        if (s.is(Blocks.WATER)) {
            return WATER_WEIGHT;
        }
        return s.is(Blocks.TNT) ? TNT_WEIGHT : 0;
    }

    private void strike(ServerLevel level, Direction side) {
        BlockPos p = worldPosition.relative(side);
        BlockState s = level.getBlockState(p);
        discharge(level, Vec3.atCenterOf(p), 0.25F);
        if (s.is(Blocks.TNT) && s.onCaughtFire(level, p, side.getOpposite(), null)) {
            level.removeBlock(p, false);
        }
    }

    private Vec3 dome() {
        return Vec3.atBottomCenterOf(worldPosition).add(0, DOME, 0);
    }

    private static Vec3 aim(LivingEntity e) {
        return new Vec3(e.getX(), e.getY() + e.getEyeHeight() * 0.8, e.getZ());
    }

    private @Nullable LivingEntity nearest(ServerLevel level, int r) {
        Vec3 from = dome();
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(r),
                        e -> !(e instanceof Player) && e.isAlive() && seen(level, e))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }

    /* Looked for from where the line leaves the generator's own block */
    private boolean seen(ServerLevel level, LivingEntity e) {
        Vec3 from = dome();
        Vec3 d = aim(e).subtract(from);
        double len = d.length();
        if (len <= OWN_BLOCK) {
            return true;
        }
        return level.clip(new ClipContext(from.add(d.scale(OWN_BLOCK / len)), aim(e), ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, e)).getType() == HitResult.Type.MISS;
    }

    /* A full suit of chainmail carries the shock off, one of leather halves it */
    private void shock(ServerLevel level, LivingEntity e) {
        int dmg = damage(charge);
        if (wears(e, CHAINMAIL)) {
            dmg = 0;
        } else if (wears(e, LEATHER)) {
            dmg /= 2;
        }
        if (dmg > 0) {
            e.hurtServer(level, level.damageSources().source(TorsionDamage.SHOCK), dmg);
            if (e instanceof Creeper c) {
                level.explode(c, c.getX(), c.getY(), c.getZ(), CREEPER_BLAST, Level.ExplosionInteraction.MOB);
                c.hurtServer(level, level.damageSources().magic(), Float.MAX_VALUE);
            }
        }
        discharge(level, aim(e), 1.25F);
    }

    private static boolean wears(LivingEntity e, List<Item> suit) {
        for (int i = 0; i < SUIT.size(); i++) {
            if (!e.getItemBySlot(SUIT.get(i)).is(suit.get(i))) {
                return false;
            }
        }
        return true;
    }

    /* A jagged trail of sparks from the dome, coloured by the current it carries in a tick */
    private void discharge(ServerLevel level, Vec3 to, float volume) {
        Vec3 from = dome();
        DustParticleOptions dust = new DustParticleOptions(colour(charge * 20 / 1000), 1);
        RandomSource rand = level.getRandom();
        int steps = Math.max(2, (int) (from.distanceTo(to) * 4));
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, (double) i / steps);
            level.sendParticles(dust, p.x + (rand.nextDouble() - 0.5) * JAG, p.y + (rand.nextDouble() - 0.5) * JAG,
                    p.z + (rand.nextDouble() - 0.5) * JAG, 1, 0, 0, 0, 0);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 6, 0.1, 0.1, 0.1, 0.4);
        level.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, volume, 2);
        charge = 0;
    }

    static int colour(int amps) {
        if (amps > 120) {
            return 0x7F00FF;
        }
        if (amps > 90) {
            return 0x00C0FF;
        }
        if (amps > 70) {
            return 0xFFFFFF;
        }
        return amps > 50 ? 0xFFFF00 : 0x000000;
    }

    private void burst(ServerLevel level) {
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.snapTo(Vec3.atBottomCenterOf(worldPosition));
            level.addFreshEntity(bolt);
        }
        charge = 0;
        Vec3 c = Vec3.atCenterOf(worldPosition);
        level.removeBlock(worldPosition, false);
        level.explode(null, c.x, c.y, c.z, BLAST, true, Level.ExplosionInteraction.BLOCK);
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("charge", charge);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        charge = in.getIntOr("charge", 0);
    }

    @Override
    public int maxRange() {
        return MAX_RANGE;
    }
}
