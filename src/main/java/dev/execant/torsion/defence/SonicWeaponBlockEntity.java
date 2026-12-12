/*
 * Sonic weapon: from 256 kW, summed over every side turning at one
 * speed, sounds as loud as it is set to in decibels and its torque
 * allows. What lives within 16 blocks takes the sound falling off with
 * the square of its distance: blinded, then choking, then concussed,
 * then shaken apart. Loud enough, it also shakes silverfish out of the
 * blocks they hide in.
 *
 * Copyright (c) 2026 execant. All rights reserved.
 */
package dev.execant.torsion.defence;

import dev.execant.torsion.machine.Ranged;
import dev.execant.torsion.power.Drive;
import dev.execant.torsion.power.DriveBlockEntity;
import dev.execant.torsion.power.DriveSource;
import dev.execant.torsion.power.Floor;
import dev.execant.torsion.registry.TorsionBlockEntities;
import dev.execant.torsion.registry.TorsionDamage;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.InfestedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class SonicWeaponBlockEntity extends DriveBlockEntity implements Ranged, MenuProvider {
    public static final long MIN_POWER = 262144;
    public static final int RANGE = 16;
    public static final int MAX_DECIBELS = 999;
    /* Intensity each newton-metre allows, in millionths: 262144 N·m is lethal a block away */
    static final long PER_TORQUE = 381469726;
    static final long MICRO = 1000000;
    public static final long BLINDING = 1807500;
    public static final long CHOKING = 2971000;
    public static final long CONCUSSING = 3906200;
    public static final long LETHAL = 100000000;
    static final long SHAKES_SILVERFISH = 400000;
    static final int SILVERFISH_REACH = 20;
    static final int SILVERFISH_XP = 5;
    static final int CHOKE_CHANCE = 40;
    static final int WANDER = 8;
    static final double WANDER_SPEED = 0.2;
    static final int INFIGHTING = 10;
    static final int PERIOD = 10;

    public static final int DECIBELS = 0;
    public static final int LOUDEST = 1;
    public static final int DATA = 2;

    private int decibels;
    private int loudest;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case DECIBELS -> decibels;
                case LOUDEST -> loudest;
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

    public SonicWeaponBlockEntity(BlockPos pos, BlockState state) {
        super(TorsionBlockEntities.SONIC_WEAPON.get(), pos, state);
    }

    public void setDecibels(int db) {
        decibels = Math.clamp(db, 0, MAX_DECIBELS);
        setChanged();
    }

    /** The intensity a block away, as loud as it is set to and its torque allows. */
    public long volume(int torque) {
        long set = (long) Math.pow(10, decibels / 10.0);
        return Math.min(set, PER_TORQUE * torque) / MICRO;
    }

    @Override
    protected void tick(ServerLevel level) {
        Drive[] sides = new Drive[6];
        for (Direction d : Direction.values()) {
            sides[d.ordinal()] = DriveSource.read(level, worldPosition, d);
        }
        Drive in = Drive.sum(sides);
        setInput(in);
        loudest = in.torque() > 0 ? (int) (10 * Math.log10((double) PER_TORQUE * in.torque())) : 0;
        if (in.power() < MIN_POWER) {
            return;
        }
        long volume = volume(in.torque());
        Vec3 c = Vec3.atCenterOf(worldPosition);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(worldPosition).inflate(RANGE),
                SonicWeaponBlockEntity::exposed)) {
            shake(level, e, volume / e.position().distanceToSqr(c));
        }
        unearth(level, volume);
        if (level.getGameTime() % PERIOD == 0) {
            level.playSound(null, worldPosition, SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.BLOCKS, 1, 2);
        }
    }

    /* Players in creative or with anything on their heads are spared */
    private static boolean exposed(LivingEntity e) {
        if (e instanceof Player p) {
            return !p.isCreative() && !p.isSpectator() && p.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        }
        return true;
    }

    private static void shake(ServerLevel level, LivingEntity e, double intensity) {
        if (intensity >= BLINDING) {
            e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20));
        }
        if (intensity >= CONCUSSING) {
            concuss(level, e);
        }
        if (intensity >= CHOKING && level.getRandom().nextInt(CHOKE_CHANCE) == 0) {
            e.hurtServer(level, level.damageSources().drown(), 1);
        }
        if (intensity >= LETHAL) {
            e.hurtServer(level, level.damageSources().source(TorsionDamage.SONIC), Float.MAX_VALUE);
        }
    }

    /* Reeling: animals stagger off anywhere, monsters turn on the nearest of their own */
    private static void concuss(ServerLevel level, LivingEntity e) {
        e.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 10));
        e.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 20, 3));
        e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 20, 1));
        if (e instanceof Animal a) {
            RandomSource rand = level.getRandom();
            int x = a.getBlockX() - WANDER + rand.nextInt(2 * WANDER + 1);
            int z = a.getBlockZ() - WANDER + rand.nextInt(2 * WANDER + 1);
            a.getNavigation().stop();
            a.getNavigation().moveTo(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z, WANDER_SPEED);
        } else if (e instanceof Monster m) {
            level.getEntitiesOfClass(Monster.class, new AABB(m.position(), m.position()).inflate(INFIGHTING),
                    o -> o != m).stream().min(Comparator.comparingDouble(m::distanceToSqr)).ifPresent(o -> {
                        m.setTarget(o);
                        m.setLastHurtByMob(o);
                    });
        }
    }

    /* As many tries as blocks it reaches, each at a block within that reach */
    private void unearth(ServerLevel level, long volume) {
        if (volume < SHAKES_SILVERFISH) {
            return;
        }
        int r = (int) Math.min(SILVERFISH_REACH, 6 * volume / SHAKES_SILVERFISH);
        RandomSource rand = level.getRandom();
        for (int i = 0; i < r; i++) {
            BlockPos p = worldPosition.offset(rand.nextIntBetweenInclusive(-r, r), rand.nextIntBetweenInclusive(-r, r),
                    rand.nextIntBetweenInclusive(-r, r));
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof InfestedBlock infested) {
                level.setBlockAndUpdate(p, infested.hostStateByInfested(s));
                level.playSound(null, p, SoundEvents.SILVERFISH_DEATH, SoundSource.HOSTILE, 1, 1);
                ExperienceOrb.award(level, Vec3.atCenterOf(worldPosition), SILVERFISH_XP);
            }
        }
    }

    @Override
    public Drive driveAt(Direction face) {
        return Drive.NONE;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
        return new SonicWeaponMenu(id, inv, this, data);
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("decibels", decibels);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        decibels = Math.clamp(in.getIntOr("decibels", 0), 0, MAX_DECIBELS);
    }

    @Override
    public Floor floor() {
        return new Floor(0, 0, MIN_POWER);
    }

    @Override
    public int range() {
        return RANGE;
    }

    @Override
    public int maxRange() {
        return RANGE;
    }
}
